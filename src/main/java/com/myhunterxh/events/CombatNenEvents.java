package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.NenTier;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenCombat;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.technique.ZetsuHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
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
        if (target.level().isClientSide()) return;

        float amount = event.getAmount();
        boolean nenHit = false;

        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            INenCapability attackerCap = NenCapabilityProvider.getOrNull(attacker);
            ItemStack weapon = attacker.getMainHandItem();
            long gameTime = attacker.level().getGameTime();

            // Ko: concentra el aura en el golpe.
            // El puño (mano vacía) canaliza a pleno; armas vanilla apenas canalizan.
            // Resultado: max(dañoKo·canalización, dañoArma) → el puño supera armas vanilla
            // a partir del tier Avanzado.
            if (attackerCap != null && attackerCap.isKoArmed()) {
                NenTier tier = NenTier.fromLevel(attackerCap.getHunterLevel());
                float channeling = NenImbuedItem.channelingFactor(weapon, gameTime);
                float koDmg = tier.koMultiplier() * channeling;
                amount = Math.max(koDmg, amount);
                attackerCap.setKoArmed(false);
                nenHit = true;
                if (attacker instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.literal("§6¡Ko!"), true);
                    NenCapabilityProvider.sync(sp);
                }
            }

            // Ren: el aura desbordada potencia el cuerpo físico.
            if (attackerCap != null && attackerCap.getActiveTechnique() == NenTechnique.REN) {
                amount *= NenConfig.COMMON.renBoostMultiplier.get().floatValue();
                nenHit = true;
            }

            // Imbue: bonus de tipo en el siguiente golpe (consumible, dura 10s).
            // Imbuir transforma un arma vanilla en conductora parcial de Nen.
            if (NenImbuedItem.isImbued(weapon, gameTime)) {
                NenType imbueType = NenImbuedItem.imbuedType(weapon);
                amount *= NenImbuedItem.damageMultiplier(imbueType);
                NenImbuedItem.clearImbue(weapon);
                nenHit = true;
                attacker.level().playSound(null, attacker.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("block.enchantment_table.use"),
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.8F);
            }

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
        }

        // Defensa del objetivo: Ten y Ken/Ren escalan con el tier del portador del aura.
        // Reemplaza los valores planos anteriores con progresión real (×0.30→0.90 para Ten,
        // ×0.50→0.97 para Ken/Ren según hunterLevel).
        INenCapability targetCap = NenCapabilityProvider.getOrNull(target);
        if (targetCap != null && targetCap.isNenActivated()) {
            NenTier targetTier = NenTier.fromLevel(targetCap.getHunterLevel());
            float resist = switch (targetCap.getActiveTechnique()) {
                case TEN      -> targetTier.tenResistance();
                case KEN, REN -> targetTier.kenResistance();
                default       -> 0.0f;
            };
            if (resist > 0.0f) amount *= (1.0f - resist);
        }

        if (amount != event.getAmount()) {
            event.setAmount(Math.max(0.0f, amount));
        }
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

        // Duelo de Meruem: derrotarlo desbloquea el aprendizaje de sus tecnicas.
        if (event.getEntity() instanceof com.myhunterxh.entity.MentorEntity mentor
                && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getKey(mentor.getType()).getPath().equals("meruem")) {
            cap.setDefeatedMeruem(true);
            killer.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Has derrotado a Meruem. Ahora puede ensenarte."), false);
        }

        if (!cap.isNenUnlocked()) return;

        boolean ren = cap.getActiveTechnique() == com.myhunterxh.nen.NenTechnique.REN;
        boolean nenActive = cap.isNenActivated();
        int xp = NenProgression.xpForKill(nenActive, ren);

        // Derrotar a un mentor otorga MUCHA mas XP de cazador (escala con su rango).
        if (event.getEntity() instanceof com.myhunterxh.entity.MentorEntity slainMentor) {
            double mult = com.myhunterxh.common.config.NenConfig.COMMON.xpMentorMultiplier.get()
                    * (1 + slainMentor.getMentorRank().ordinal());
            xp = (int) Math.round(xp * mult);
            killer.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "§6+§e" + xp + " §6XP de Cazador por derrotar a "
                            + slainMentor.getDisplayName().getString()), true);
        }

        cap.addHunterXP(xp);
        NenProgression.recalculate(cap);

        // Prestigio de rol por combate: el Forajido (Outlaw) gana calaveras al matar
        // jugadores u hostiles; recalcula sus modificadores de atributo.
        if (cap.getHunterRole() == com.myhunterxh.nen.HunterRole.OUTLAW
                && (event.getEntity() instanceof Player
                    || event.getEntity() instanceof Enemy)) {
            cap.addRolePrestige(com.myhunterxh.nen.HunterRole.OUTLAW,
                    com.myhunterxh.common.config.NenConfig.COMMON.rolePrestigePerKill.get());
            com.myhunterxh.nen.system.RoleAttributes.apply(killer, cap);
        }

        // Progreso de misiones de caza.
        com.myhunterxh.mission.Missions.onKill(killer,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getKey(event.getEntity().getType()).getPath());

        NenCapabilityProvider.sync(killer);
    }

    /** Shift + clic derecho con un arma: impregna el item con el aura del jugador. */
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
            event.setCanceled(true);
        }
    }
}
