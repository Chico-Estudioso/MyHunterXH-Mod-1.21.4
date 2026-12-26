package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.NenTier;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenCombat;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.technique.ZetsuHandler;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.NenControl;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Eventos de combate con Nen: aplica los multiplicadores ofensivos del aura, la
 * resistencia de Ten y el reparto de XP de Cazador al matar. Logica de servidor.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class CombatNenEvents {

    private CombatNenEvents() {}

    @SubscribeEvent
    public static void onIncomingDamage(final LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || com.myhunterxh.fusion.Blow.isExact()) return;

        // Fuerza 90 necesita saber si la pelea empieza con este golpe: se mira antes de marcarla.
        INenCapability openerCap = event.getSource().getEntity() instanceof ServerPlayer opener
                ? NenCapabilityProvider.getOrNull(opener) : null;
        boolean freshCombat = openerCap != null
                && !com.myhunterxh.hatsu.custom.CustomHatsuCast.isInCombat(openerCap);

        // Marca de combate para los juramentos "una vez por combate" (atacante y víctima).
        if (event.getSource().getEntity() instanceof ServerPlayer atk) {
            INenCapability ac = NenCapabilityProvider.getOrNull(atk);
            if (ac != null) com.myhunterxh.hatsu.custom.CustomHatsuCast.markCombat(ac);
        }
        if (target instanceof ServerPlayer tgt) {
            INenCapability tc = NenCapabilityProvider.getOrNull(tgt);
            if (tc != null) com.myhunterxh.hatsu.custom.CustomHatsuCast.markCombat(tc);
        }

        // Intel: cruzarse en combate con una entidad del mod revela su ficha de bestiario.
        if (event.getSource().getEntity() instanceof ServerPlayer disc) {
            com.myhunterxh.phone.Bestiary.discover(disc, target);
        }

        // Mau "Manto elemental" (Transmuter): si te golpean con el manto activo, contragolpe elemental
        // al atacante (daño de represalia + efecto según tu elemento). Se ignora el propio contragolpe
        // (fuente "thorns") para no encadenar represalias infinitas en PvP manto-vs-manto.
        if (target instanceof ServerPlayer mantoP
                && !event.getSource().is(net.minecraft.world.damagesource.DamageTypes.THORNS)
                && event.getSource().getEntity() instanceof LivingEntity mantoAtk && mantoAtk != mantoP) {
            INenCapability mCap = NenCapabilityProvider.getOrNull(mantoP);
            if (mCap != null && mCap.getMantoUntilTick() > mantoP.tickCount) {
                float rdmg = NenConfig.COMMON.mauMantoDamage.get().floatValue();
                if (rdmg > 0) mantoAtk.hurt(mantoP.damageSources().thorns(mantoP), rdmg);
                applyMantoRetaliation(mantoAtk, mCap.getElementAffinity(), mantoP.serverLevel());
            }
        }

        float amount = event.getAmount();
        boolean nenHit = false;
        boolean paysXp = false;

        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            INenCapability attackerCap = NenCapabilityProvider.getOrNull(attacker);
            ItemStack weapon = attacker.getMainHandItem();
            long gameTime = attacker.level().getGameTime();
            boolean melee = com.myhunterxh.nen.system.AttributeBonuses.isMelee(attacker, target, event.getSource());
            boolean koHit = false;

            // Ko: concentra el aura en el golpe. Solo cuerpo a cuerpo: ni una flecha ni un proyectil lo gastan.
            // El puño (mano vacía) canaliza a pleno; armas vanilla apenas canalizan.
            // Resultado: max(dañoKo·canalización, dañoArma) → el puño supera armas vanilla
            // a partir del tier Avanzado.
            if (attackerCap != null && attackerCap.isKoArmed() && !HatsuTechnique.isCasting()
                    && event.getSource().getDirectEntity() == attacker) {
                NenTier tier = NenTier.fromLevel(attackerCap.getHunterLevel());
                float channeling = NenImbuedItem.channelingFactor(weapon, gameTime);
                float koDmg = tier.koMultiplier() * channeling;
                amount = Math.max(koDmg, amount);
                com.myhunterxh.nen.technique.KoHandler.strike(attacker, attackerCap);
                nenHit = true;
                koHit = true;
                if (attacker instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("combat.myhunterxh.ko"), true);
                    NenCapabilityProvider.sync(sp);
                }
            }

            // Atributo Fuerza y crítico tras esquivar: solo en golpes de verdad, no en Hatsus.
            if (attackerCap != null && attacker instanceof ServerPlayer striker && (melee || koHit)) {
                if (melee && !koHit && freshCombat && attackerCap.isNenActivated()
                        && com.myhunterxh.nen.system.HunterAttributes.has(attackerCap,
                                com.myhunterxh.nen.HunterAttribute.FUERZA, 3)) {
                    float half = NenTier.fromLevel(attackerCap.getHunterLevel()).koMultiplier()
                            * NenImbuedItem.channelingFactor(weapon, gameTime)
                            * NenConfig.COMMON.attrFirstStrike.get().floatValue();
                    if (half > amount) {
                        amount = half;
                        nenHit = true;
                    }
                }
                amount *= com.myhunterxh.nen.system.HunterAttributes.meleeMult(attackerCap);
                if (melee) amount *= com.myhunterxh.nen.system.AttributeBonuses.consumeDodgeCrit(striker);
            }

            // La postura: Ren es la que más pega, luego Ryu y Ten. En Ken los golpes no llevan aura.
            float stance = attackerCap != null && attackerCap.isNenActivated()
                    ? com.myhunterxh.nen.technique.Stances.offense(attackerCap) : 0.0F;
            if (stance > 0.0F) {
                amount *= stance;
                nenHit = true;
            }

            // Mau "Puño certero" (Enhancer): durante su ventana, tus golpes A PUÑO (mano vacía y cuerpo a
            // cuerpo) son SIEMPRE críticos y empujan más.
            if (attackerCap != null && attacker instanceof ServerPlayer pcp
                    && event.getSource().getDirectEntity() == attacker && weapon.isEmpty()
                    && attackerCap.getPunoCerteroUntilTick() > pcp.tickCount) {
                amount *= NenConfig.COMMON.mauPunoCritMult.get().floatValue();
                nenHit = true;
                net.minecraft.world.phys.Vec3 dir = target.position().subtract(attacker.position());
                if (dir.lengthSqr() > 1.0E-4) {
                    dir = dir.normalize();
                    double kb = NenConfig.COMMON.mauPunoKnockback.get();
                    target.push(dir.x * kb, 0.32, dir.z * kb);
                    target.hurtMarked = true;
                }
                pcp.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                        target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 8, 0.2, 0.2, 0.2, 0.1);
            }

            // Shu (周): el aura recubre el arma pero NO aumenta su daño. Así un golpe de puño con
            // Ko/Ren/Ryu sigue siendo más rentable que cualquier arma. El Shu aporta UTILIDAD, no
            // pegada: las herramientas ganan eficiencia de minado (ver onShuBreakSpeed) y las armas
            // del mod su utilidad propia. Dura hasta expirar (no se consume en el golpe).

            // Aplicaciones de Shu para la espada (sangrado, robo de aura, perforante, estocada).
            if (attacker instanceof ServerPlayer swordUser && !weapon.isEmpty()) {
                com.myhunterxh.shu.ShuApp swordApp = com.myhunterxh.shu.ShuEffects.active(swordUser, weapon);
                if (swordApp != null && swordApp.category() == com.myhunterxh.shu.ShuCategory.SWORD) {
                    amount = com.myhunterxh.shu.ShuSword.onHit(swordUser, target, weapon, swordApp, amount);
                    com.myhunterxh.shu.ShuMastery.record(swordUser, swordApp.category());
                }
                // Aplicaciones de Shu para el mazo (onda sísmica, aturdir en área, atracción).
                if (swordApp != null && swordApp.category() == com.myhunterxh.shu.ShuCategory.MACE) {
                    com.myhunterxh.shu.ShuMace.onHit(swordUser, target, weapon, swordApp, amount);
                    com.myhunterxh.shu.ShuMastery.record(swordUser, swordApp.category());
                }
            }

            if (attackerCap != null && attacker instanceof ServerPlayer caster) amount = com.myhunterxh.hatsu.custom.Marks.strike(caster, attackerCap, target, amount);

            // Los golpes de Nen penetran más a objetivos sin aura o con aura baja.
            if (nenHit) {
                amount = NenCombat.modifyOutgoingDamage(target, amount, true);
                // Progresion: a mayor nivel de Cazador, mas dano de Nen (encima de lo anterior).
                if (attackerCap != null) {
                    amount *= NenProgression.nenDamageScale(attackerCap.getHunterLevel());
                    // Rol Cazador: prestigio en estrellas anade dano de Nen adicional.
                    amount *= com.myhunterxh.nen.system.RoleAttributes.nenDamageBonus(attackerCap);
                }
            }

            // Clan Krueger (furia escarlata): mas dano cuerpo a cuerpo al estar al limite.
            if (attackerCap != null && event.getSource().getDirectEntity() == attacker) {
                amount *= com.myhunterxh.nen.system.ClanPassives.meleeRageMultiplier(attacker, attackerCap);
            }

            // Clan Lucilfer (ladron de aura): absorbe aura proporcional al dano de Nen.
            if (nenHit && attackerCap != null) {
                com.myhunterxh.nen.system.ClanPassives.onNenHit(attackerCap, target, amount);
            }

            // Atributo Fuerza: entrenar y mini bonificaciones. Ko cuenta aunque el arma sea otra.
            if (attackerCap != null && attacker instanceof ServerPlayer trainee && attackerCap.isNenActivated()
                    && target.invulnerableTime <= 10) {
                var fuerza = com.myhunterxh.nen.HunterAttribute.FUERZA;
                if (koHit) {
                    com.myhunterxh.nen.system.HunterAttributes.train(trainee, attackerCap, fuerza,
                            NenConfig.COMMON.attrEffortKo.get());
                    if (com.myhunterxh.nen.system.HunterAttributes.has(attackerCap, fuerza, 2)) {
                        com.myhunterxh.nen.system.AttributeBonuses.crackGround(trainee, target);
                    }
                } else if (melee && weapon.isEmpty() && com.myhunterxh.nen.system.AttributeBonuses.isCharged(trainee)) {
                    com.myhunterxh.nen.system.HunterAttributes.train(trainee, attackerCap, fuerza,
                            NenConfig.COMMON.attrEffortHit.get());
                }
                if (melee && weapon.isEmpty()
                        && com.myhunterxh.nen.system.HunterAttributes.has(attackerCap, fuerza, 1)) {
                    com.myhunterxh.nen.system.AttributeBonuses.pushTarget(trainee, target);
                }
            }

            paysXp = nenHit && attacker instanceof ServerPlayer && attacker != target && target.invulnerableTime <= 10
                    && !com.myhunterxh.nameless.Echoes.isEcho(target); // un eco solo deja ceniza
        }

        if (event.getSource().getEntity() instanceof ServerPlayer striker && striker != target) {
            // Lectura de Aura: a quien le has leído el aura le entra todo mejor.
            if (target.hasEffect(ModEffects.ANALYZED)) amount *= 1.0F + NenConfig.COMMON.hatsuAnalyzedBonus.get().floatValue();
            // Sangre de asesino: el golpe que nadie ve venir. Antes de que golpear rompa la invisibilidad.
            if (openerCap != null && amount > 0.0F) amount *= com.myhunterxh.nen.innate.Innate.opening(striker, openerCap, target);
            // Golpear rompe la invisibilidad: es para llegar, no para pelear sin que te vean.
            if (amount > 0.0F && striker.removeEffect(ModEffects.TRUE_INVISIBILITY)) striker.removeEffect(MobEffects.INVISIBILITY);
        }

        // Señor del elemento: un Hatsu que acierta deja su huella.
        if (event.getSource().getEntity() instanceof ServerPlayer caster && openerCap != null) {
            com.myhunterxh.nen.innate.Innate.onHit(caster, openerCap, target, event.getSource());
        }

        // Defensa del objetivo: Ken es la que más aguanta, luego Ryu, y al final Ten y Ren. Crece con el tier del
        // portador y con su Resistencia (ver Stances.defense).
        INenCapability targetCap = NenCapabilityProvider.getOrNull(target);
        if (targetCap != null) {
            float resist = com.myhunterxh.nen.technique.Stances.defense(target, targetCap);
            if (NenControl.isSilenced(target)) resist *= NenConfig.COMMON.hatsuSilencedGuard.get().floatValue();
            if (resist > 0.0f) {
                if (target instanceof ServerPlayer guard && amount >= 1.0F && target.invulnerableTime <= 10
                        && event.getSource().getEntity() instanceof LivingEntity foe && foe != target) {
                    com.myhunterxh.nen.system.HunterAttributes.train(guard, targetCap,
                            com.myhunterxh.nen.HunterAttribute.RESISTENCIA, NenConfig.COMMON.attrEffortGuard.get());
                }
                amount *= (1.0f - resist);
            }
        }

        // Pasiva defensiva del clan de la victima (Zoldyck mitiga veneno, Freecs caidas).
        if (targetCap != null) {
            amount = com.myhunterxh.nen.system.ClanPassives.modifyIncomingDamage(
                    targetCap, event.getSource(), amount);
        }

        // Un instructor no se muere (hinca la rodilla), y en un duelo tampoco quien juega: queda siempre 1 de vida.
        if ((target instanceof com.myhunterxh.entity.NenMentor sm && !sm.isBoss()
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
                || (target instanceof Player sp && com.myhunterxh.nen.system.Sparring.isSparring(sp))) {
            amount = com.myhunterxh.nen.system.Sparring.clampNonLethal(target, amount);
        }

        // XP de Cazador por el daño de Nen que de verdad entra: ni lo que sobra al rematar ni los golpes que no cuentan.
        if (paysXp && openerCap != null && event.getSource().getEntity() instanceof ServerPlayer xpPlayer
                && com.myhunterxh.nen.system.NenXp.grantFromDamage(openerCap, Math.min(amount, target.getHealth())) > 0) {
            NenCapabilityProvider.sync(xpPlayer);
        }

        if (amount != event.getAmount()) {
            event.setAmount(Math.max(0.0f, amount));
        }
    }

    /** Efecto elemental de represalia del Mau "Manto elemental" según la afinidad del portador. */
    private static void applyMantoRetaliation(LivingEntity target, com.myhunterxh.nen.ElementAffinity ea,
                                              net.minecraft.server.level.ServerLevel level) {
        if (ea == null) ea = com.myhunterxh.nen.ElementAffinity.NONE;
        switch (ea) {
            case FUEGO -> target.setRemainingFireTicks(80);
            case HIELO, AGUA -> target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            case VENENO -> target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.POISON, 60, 0));
            case RAYO -> target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            default -> { }
        }
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 6, 0.3, 0.3, 0.3, 0.05);
    }

    /** Zetsu: los mobs hostiles no pueden fijar como objetivo a un jugador con el aura suprimida. */
    @SubscribeEvent
    public static void onChangeTarget(final LivingChangeTargetEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof Enemy)) return;
        if (!(event.getNewAboutToBeSetTarget() instanceof Player player)) return;

        INenCapability cap = NenCapabilityProvider.getOrNull(player);
        if (cap != null && ZetsuHandler.isSuppressed(cap)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(final LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;

        INenCapability cap = NenCapabilityProvider.get(killer);

        // Intel: abatir una entidad del mod revela (o confirma) su ficha de bestiario.
        com.myhunterxh.phone.Bestiary.discover(killer, event.getEntity());

        // Reclamo de recompensa: si la victima es un Forajido buscado, el matador cobra su
        // recompensa como Jenny y la del Forajido se reinicia.
        if (event.getEntity() instanceof ServerPlayer victim && victim != killer) {
            INenCapability victimCap = NenCapabilityProvider.get(victim);
            int claimed = com.myhunterxh.nen.system.OutlawBounty.claim(victimCap, cap);
            if (claimed > 0) {
                com.myhunterxh.nen.system.OutlawBounty.apply(victim, victimCap);
                NenCapabilityProvider.sync(victim);
                killer.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "combat.myhunterxh.bounty_claimed", claimed, victim.getDisplayName()), false);
                victim.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "combat.myhunterxh.bounty_lost", claimed), false);
            }
        }

        // Los instructores solo mueren siendo jefes, en su arena.
        com.myhunterxh.entity.MentorEntity boss = event.getEntity() instanceof com.myhunterxh.entity.MentorEntity m && m.isBoss() ? m : null;
        if (boss != null && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getKey(boss.getType()).getPath().equals("meruem")) {
            cap.setDefeatedMeruem(true);
            killer.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "combat.myhunterxh.meruem_defeated"), false);
        }

        if (!cap.isNenUnlocked() || com.myhunterxh.nameless.Echoes.isEcho(event.getEntity())) return; // un eco solo deja ceniza

        boolean ren = cap.getActiveTechnique() == com.myhunterxh.nen.NenTechnique.REN;
        boolean nenActive = cap.isNenActivated();
        int xp = NenProgression.xpForKill(nenActive, ren)
                + (int) Math.round(com.myhunterxh.nen.system.FoeGrowth.level(event.getEntity()) * NenConfig.COMMON.foeXpPerLevel.get());

        // Un jefe da MUCHA mas XP de cazador (escala con su rango).
        if (boss != null) {
            double mult = com.myhunterxh.common.config.NenConfig.COMMON.xpMentorMultiplier.get()
                    * (1 + boss.getMentorRank().ordinal());
            xp = (int) Math.round(xp * mult);
            killer.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "combat.myhunterxh.mentor_xp", xp, boss.getDisplayName()), true);
            // Gacha: soltar una Ficha de Gacha (fuente de los Maus extra).
            net.minecraft.world.item.ItemStack token =
                    new net.minecraft.world.item.ItemStack(com.myhunterxh.common.registry.ModItems.GACHA_TOKEN.get());
            if (!killer.getInventory().add(token)) killer.drop(token, false);
            killer.displayClientMessage(net.minecraft.network.chat.Component.translatable("notice.myhunterxh.token"), true);
        }

        // A los del grupo que esten cerca les toca una parte. Un jefe es cosa de quien lo reta.
        if (boss == null && !(event.getEntity() instanceof Player)) com.myhunterxh.party.Parties.share(killer, xp);

        // Clan Pariston (mente astuta): aprende mas rapido, XP de Cazador extra al matar.
        xp = Math.round(xp * com.myhunterxh.nen.system.ClanPassives.killXpMultiplier(cap));
        cap.addHunterXP(com.myhunterxh.card.CardEvents.lesson(killer, xp));
        NenProgression.recalculate(cap);

        // Clan Hui Guo Rou (fortuna real): Jenny extra al matar.
        com.myhunterxh.nen.system.ClanPassives.onKillJenny(cap);

        // Prestigio de rol por combate: el Forajido (Outlaw) gana calaveras al matar
        // jugadores u hostiles; recalcula sus modificadores de atributo.
        if (cap.getHunterRole() == com.myhunterxh.nen.HunterRole.OUTLAW
                && (event.getEntity() instanceof Player
                    || event.getEntity() instanceof Enemy)) {
            cap.addRolePrestige(com.myhunterxh.nen.HunterRole.OUTLAW,
                    com.myhunterxh.common.config.NenConfig.COMMON.rolePrestigePerKill.get());
            com.myhunterxh.nen.system.RoleAttributes.apply(killer, cap);
        }

        // Forajido: la recompensa por su cabeza sube al matar (jugadores valen mas).
        int bountyGain = com.myhunterxh.nen.system.OutlawBounty.addForKill(cap, event.getEntity());
        if (bountyGain > 0) {
            com.myhunterxh.nen.system.OutlawBounty.apply(killer, cap);
            killer.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "combat.myhunterxh.bounty", cap.getOutlawBounty()), true);
        }

        // Progreso de misiones de caza.
        com.myhunterxh.party.Parties.countKill(killer,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getKey(event.getEntity().getType()).getPath());
        // Devorador: absorbe a quien vence.
        com.myhunterxh.nen.innate.Innate.onKill(killer, cap, event.getEntity());

        NenCapabilityProvider.sync(killer);
    }

    /** Shu (周): Shift + clic derecho con un item recubre su superficie de aura. */
    @SubscribeEvent
    public static void onImbue(final PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;
        if (!player.isShiftKeyDown()) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        if (!(player instanceof ServerPlayer serverPlayer)) return;
        INenCapability cap = NenCapabilityProvider.get(serverPlayer);
        if (NenImbuedItem.imbue(stack, cap, player.level().getGameTime())) {
            NenCapabilityProvider.sync(serverPlayer);
            player.level().playSound(null, player.blockPosition(),
                    com.myhunterxh.common.registry.ModSounds.vanilla("block.enchantment_table.use"),
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 1.4F);
            serverPlayer.displayClientMessage(
                    Component.translatable("combat.myhunterxh.shu", stack.getHoverName()), true);
            event.setCanceled(true);
        }
    }

    /**
     * Shu en herramientas: recubrir de aura un pico/hacha/pala/azada mejora su eficiencia de
     * minado mientras dura. Es la utilidad de las herramientas vanilla (no altera el daño en
     * combate). Las espadas y demás armas no reciben este bono.
     */
    @SubscribeEvent
    public static void onShuBreakSpeed(final net.neoforged.neoforge.event.entity.player.PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        ItemStack tool = player.getMainHandItem();
        boolean isTool = tool.is(net.minecraft.tags.ItemTags.PICKAXES)
                || tool.is(net.minecraft.tags.ItemTags.AXES)
                || tool.is(net.minecraft.tags.ItemTags.SHOVELS)
                || tool.is(net.minecraft.tags.ItemTags.HOES);
        if (isTool && NenImbuedItem.isImbued(tool, player.level().getGameTime())) {
            // Eficiencia base de Shu; la app "Eficiencia máxima" la amplía aún más.
            float mult = 1.5F;
            if (com.myhunterxh.shu.ShuEffects.has(player, tool, com.myhunterxh.shu.ShuApp.EFFICIENCY_MAX)) {
                mult = 2.5F;
            }
            event.setNewSpeed(event.getNewSpeed() * mult);
        }
    }
}
