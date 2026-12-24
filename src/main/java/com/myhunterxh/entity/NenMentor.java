package com.myhunterxh.entity;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.hatsu.HatsuImpact;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.OpenTrainingPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Mentor de Nen: NPC que enseña técnicas Hatsu. Al interactuar, abre el menú de
 * entrenamiento. Si el jugador le ataca, entra en modo hostil y usa técnicas de Nen
 * para defenderse (golpe melee + ráfaga de aura periódica).
 */
public abstract class NenMentor extends AbstractNenNpc {

    private static final EntityDataAccessor<Boolean> HOSTILE =
            SynchedEntityData.defineId(NenMentor.class, EntityDataSerializers.BOOLEAN);

    private int auraBlastTimer = 0;
    /** Los atributos por rango (vida/daño) se aplican una vez al entrar en el mundo. */
    private boolean rankStatsApplied = false;

    // Sparring no letal en curso (server-only).
    private boolean sparring = false;
    private int sparPlayerId = -1;
    private java.util.UUID sparPlayerUuid = null;
    private int sparStartTick = 0;
    /** True si el duelo actual es un combate del Coliseo (este NPC es un retador desechable). */
    private boolean arenaBout = false;
    /** True si este retador del Coliseo usa Nen (Hatsu) durante el combate (pisos 200+). */
    private boolean arenaUsesNen = false;
    /** Factor del intervalo entre Hatsus aplicado por el perfil de combate hostil (1 = normal). */
    private double hatsuIntervalMult = 1.0;

    private enum SparEnd { WIN, LOSE, DRAW, CANCELLED }

    protected NenMentor(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    // ── Datos sincronizados ────────────────────────────────────────────────────

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HOSTILE, false);
    }

    public boolean isMentorHostile() {
        return this.entityData.get(HOSTILE);
    }

    /** True si el mentor esta en un duelo de sparring no letal. */
    public boolean isSparring() {
        return sparring;
    }

    private void setHostile(boolean hostile) {
        this.entityData.set(HOSTILE, hostile);
    }

    // ── IA ────────────────────────────────────────────────────────────────────

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // El re-targeting hostil se gestiona manualmente en hurtServer (setTarget).
        // Comportamiento pacífico (stroll, look) heredado de AbstractNenNpc
        super.registerGoals();
    }

    // ── Combate ───────────────────────────────────────────────────────────────

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean result = super.hurtServer(level, source, amount);
        if (result && source.getEntity() instanceof Player attacker) {
            // En sparring el mentor NO se vuelve hostil: mantiene el duelo no letal.
            if (sparring) {
                return result;
            }
            if (!isMentorHostile()) {
                setHostile(true);
                attacker.displayClientMessage(
                        Component.translatable("mentor.myhunterxh.regret", getDisplayName()), true);
                level.playSound(null, blockPosition(),
                        ModSounds.vanilla("entity.lightning_bolt.thunder"), SoundSource.HOSTILE, 0.5F, 1.4F);
                // Al entrar en combate escala su poder con la fuerza del jugador que lo reta y
                // despliega su perfil canon (letal y destructivo, propio del personaje).
                if (attacker instanceof ServerPlayer sp) applyStats(sp, true);
            }
            this.setTarget(attacker);
        }
        return result;
    }

    @Override
    public void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!rankStatsApplied) applyStats(null, false);
        if (isBoss()) return;
        if (sparring) {
            tickSpar(level);
            // Los retadores de Nen (Coliseo 200+) lanzan Hatsu durante el duelo (no letal).
            if (sparring && arenaUsesNen) castPeriodicHatsu(level);
            return;
        }
        if (!isMentorHostile()) return;
        castPeriodicHatsu(level);
    }

    /** Desata una Hatsu periodica contra el objetivo respetando la cadencia del perfil. */
    private void castPeriodicHatsu(ServerLevel level) {
        if (auraBlastTimer-- > 0) return;
        LivingEntity target = getTarget();
        if (target == null || com.myhunterxh.hatsu.NenControl.isSilenced(this)) return;
        // Margen extra sobre el radio para que los Emisores ataquen también a media distancia.
        if (distanceTo(target) > NenConfig.COMMON.mentorHatsuRadius.get() + 6) return;

        auraBlastTimer = Math.max(1, (int) (NenConfig.COMMON.mentorHatsuIntervalTicks.get() * hatsuIntervalMult));
        castHatsu(level, target);
    }

    /** Perfil de combate canon de este NPC; identidad por defecto (lo refina {@code MentorEntity}). */
    protected ModEntities.CombatProfile getCombatProfile() {
        return ModEntities.CombatProfile.DEFAULT;
    }

    /** Ticks entre dos Hatsus suyos, con la cadencia de su perfil actual. */
    public int hatsuIntervalTicks() {
        return Math.max(1, (int) (NenConfig.COMMON.mentorHatsuIntervalTicks.get() * hatsuIntervalMult));
    }

    /** Vida, daño por golpe y velocidad con los que pelea un mentor. */
    public record BaseStats(double health, double attack, double speed) {}

    /** Única fórmula de sus estadísticas: la usan el combate y la comparación de la Tarjeta. */
    public static BaseStats baseStats(com.myhunterxh.hatsu.MentorRank rank, int playerLevel,
                                      ModEntities.CombatProfile prof) {
        NenConfig cfg = NenConfig.COMMON;
        int rankBonus = rank.ordinal();
        return new BaseStats(
                (cfg.mentorBaseMaxHealth.get()
                        + rankBonus * cfg.mentorMaxHealthPerRank.get()
                        + playerLevel * cfg.mentorHealthPerPlayerLevel.get()) * prof.hpMult(),
                (cfg.mentorBaseAttackDamage.get()
                        + rankBonus * cfg.mentorAttackPerRank.get()
                        + playerLevel * cfg.mentorAttackPerPlayerLevel.get()) * prof.dmgMult(),
                (cfg.mentorBaseMovementSpeed.get()
                        + rankBonus * cfg.mentorSpeedPerRank.get()
                        + playerLevel * cfg.mentorSpeedPerPlayerLevel.get()) * prof.speedMult());
    }

    /**
     * Ajusta vida, daño y velocidad del mentor. Escala con su rango y, si se le pasa el
     * jugador que lo enfrenta, también con su nivel de Cazador (cuanto más fuerte el
     * jugador, más fuerte el mentor). Valores de {@link NenConfig}. Cura a vida máxima.
     *
     * <p>Si {@code hostile} es true (combate real, no sparring/arena) aplica además el perfil
     * de combate canon del personaje: vida/daño/velocidad/resistencia y cadencia de Hatsu, para
     * que sea tan letal y destructivo como en la serie.
     */
    private void applyStats(ServerPlayer scaleWith, boolean hostile) {
        rankStatsApplied = true;
        int playerLevel = scaleWith == null ? 0
                : NenCapabilityProvider.get(scaleWith).getHunterLevel();

        ModEntities.CombatProfile prof = hostile ? getCombatProfile() : ModEntities.CombatProfile.DEFAULT;
        hatsuIntervalMult = prof.hatsuIntervalMult();

        BaseStats stats = baseStats(getMentorRank(), playerLevel, prof);
        double hp = stats.health(), atk = stats.attack(), speed = stats.speed();

        var hpAttr = getAttribute(Attributes.MAX_HEALTH);
        if (hpAttr != null) hpAttr.setBaseValue(hp);
        var atkAttr = getAttribute(Attributes.ATTACK_DAMAGE);
        if (atkAttr != null) atkAttr.setBaseValue(atk);
        var spdAttr = getAttribute(Attributes.MOVEMENT_SPEED);
        if (spdAttr != null) spdAttr.setBaseValue(speed);
        var kbAttr = getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbAttr != null) kbAttr.setBaseValue(prof.knockbackResist());
        setHealth((float) hp);
    }

    // ── Jefe ──────────────────────────────────────────────────────────────────

    /** Vida máxima que admite Minecraft para un ser vivo. */
    private static final double HEALTH_CAP = 1024.0;
    /** Parte del daño que para su aura ahora mismo. Negativo = no es un jefe. */
    private float auraGuard = -1.0F;
    /** Cuántas veces más vida tiene de la que cabe en su barra: el resto se resta de los golpes. */
    private float toughness = 1.0F;

    public boolean isBoss() { return auraGuard >= 0.0F; }
    public float getAuraGuard() { return auraGuard; }
    public void setAuraGuard(float guard) { this.auraGuard = guard; }
    public float toughness() { return toughness; }

    /**
     * Convierte a este mentor en un <b>jefe</b>: perfil canon escalado al jugador, vida y daño propios y <b>aura de verdad</b>
     * (nivel, Ten y las mismas reglas de golpes que un jugador). Lo que hace en el combate lo decide su
     * {@link com.myhunterxh.boss.fight.BossBrain}, así que se le quitan las metas de Minecraft.
     */
    public void startBossFight(ServerPlayer challenger, double hpMult, double attack, double speed, double scale) {
        this.sparring = false;
        setHostile(true);
        applyStats(challenger, true);
        double health = getAttributeValue(Attributes.MAX_HEALTH);
        var hpAttr = getAttribute(Attributes.MAX_HEALTH);
        // El valor base no está recortado; el que devuelve el atributo, sí.
        if (hpAttr != null) health = hpAttr.getBaseValue() * hpMult;
        toughness = (float) Math.max(1.0, health / HEALTH_CAP);
        base(Attributes.MAX_HEALTH, Math.min(health, HEALTH_CAP));
        base(Attributes.ATTACK_DAMAGE, attack);
        base(Attributes.MOVEMENT_SPEED, speed);
        base(Attributes.KNOCKBACK_RESISTANCE, 1.0);
        base(Attributes.FOLLOW_RANGE, 64.0);
        base(Attributes.SCALE, scale);
        setHealth(getMaxHealth());
        setPersistenceRequired();

        INenCapability cap = NenCapabilityProvider.get(this);
        cap.setNenUnlocked(true);
        cap.setNenType(getMentorType());
        cap.setHunterXP(com.myhunterxh.nen.system.NenProgression.xpForLevel(
                Math.max(NenConfig.COMMON.bossMinLevel.get(), NenCapabilityProvider.get(challenger).getHunterLevel())));
        com.myhunterxh.nen.system.NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        com.myhunterxh.nen.technique.Stances.enter(this, cap, com.myhunterxh.nen.NenTechnique.TEN);
        auraGuard = NenConfig.COMMON.bossGuard.get().floatValue();

        goalSelector.removeAllGoals(goal -> true);
        targetSelector.removeAllGoals(goal -> true);
        setTarget(challenger);
    }

    private void base(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        var instance = getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    /**
     * Desata una técnica Hatsu tematizada por el tipo de Nen del mentor sobre su objetivo
     * y los enemigos cercanos: daño en área + efecto característico + impacto ambiental.
     */
    private void castHatsu(ServerLevel level, LivingEntity target) {
        NenType type = getMentorType();
        int radius = NenConfig.COMMON.mentorHatsuRadius.get();
        float dmg = (float) (getAttributeValue(Attributes.ATTACK_DAMAGE)
                * NenConfig.COMMON.mentorHatsuDamageFactor.get());

        AABB area = new AABB(getX() - radius, getY() - 3, getZ() - radius,
                getX() + radius, getY() + 3, getZ() + radius);
        List<LivingEntity> affected = level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != this && (e == target || e instanceof Player));
        DamageSource src = damageSources().magic();
        for (LivingEntity e : affected) {
            e.hurtServer(level, src, dmg);
            applyTypeEffect(type, e);
        }

        switch (type) {
            case ENHANCER, EMITTER -> HatsuImpact.shockwave(level, position());
            case TRANSMUTER -> HatsuImpact.shockwave(level, target.position());
            case CONJURER, SPECIALIST -> heal(dmg * 0.5F); // se recupera al castear
            default -> { }
        }

        level.playSound(null, blockPosition(),
                ModSounds.vanilla("entity.ender_dragon.flap"), SoundSource.HOSTILE, 0.7F, 1.4F);
        // Animacion de activacion de Hatsu (GeckoLib): gesto de concentracion y empuje de aura.
        triggerAnim("cast");
    }

    /** Efecto de estado característico del tipo de Nen del mentor. */
    private static void applyTypeEffect(NenType type, LivingEntity e) {
        switch (type) {
            case ENHANCER    -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            case TRANSMUTER  -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
            case EMITTER     -> e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
            case CONJURER    -> {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
            }
            case MANIPULATOR -> e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 0));
            case SPECIALIST  -> e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
            default -> { }
        }
    }

    // ── Interacción ───────────────────────────────────────────────────────────

    /** Rango de mentor (define el rango de Cazador mínimo del alumno). */
    public abstract MentorRank getMentorRank();

    /** Tipo de Nen del mentor (afecta al coste por hexágono de adyacencia). */
    public abstract NenType getMentorType();

    /** Ids de las técnicas Hatsu que este mentor puede enseñar (orden de menú). */
    public abstract List<String> getTaughtTechniqueIds();

    /** Rango mínimo de Cazador para que el mentor hable contigo. */
    public HunterRank getMinInteractRank() {
        return HunterRank.HUNTER;
    }

    /** True si el mentor exige la carta de acceso (Silva). */
    public boolean requiresAccessCard() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isMentorHostile()) {
            player.displayClientMessage(
                    Component.translatable("mentor.myhunterxh.busy", getDisplayName()), true);
            return InteractionResult.SUCCESS;
        }
        if (!level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            INenCapability cap = NenCapabilityProvider.get(serverPlayer);
            if (!cap.isNenUnlocked() || cap.getHunterRank().ordinal() < getMinInteractRank().ordinal()) {
                serverPlayer.displayClientMessage(
                        Component.translatable("mentor.myhunterxh.not_worthy"), true);
                return InteractionResult.SUCCESS;
            }
            if (requiresAccessCard() && !serverPlayer.getInventory()
                    .contains(com.myhunterxh.common.registry.ModItems.SILVA_CARD.get().getDefaultInstance())) {
                serverPlayer.displayClientMessage(
                        Component.translatable("mentor.myhunterxh.need_card"), true);
                return InteractionResult.SUCCESS;
            }
            // Entrega de misión de confianza: clic derecho con el item pedido por el mentor.
            if (hand == InteractionHand.MAIN_HAND) {
                String dmid = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getKey(getType()).getPath();
                if (com.myhunterxh.hatsu.umbrella.MentorTrust.onDeliver(
                        serverPlayer, cap, dmid, serverPlayer.getMainHandItem())) {
                    triggerAnim("greet");
                    return InteractionResult.SUCCESS;
                }
            }
            // Regalo: clic derecho con un objeto valioso sobre un mentor invocado sube su lealtad
            // (los mentores son muy fuertes, así que la lealtad no depende solo de vencerlos).
            if (hand == InteractionHand.MAIN_HAND
                    && this.getPersistentData().getBoolean("PhoneSummon")) {
                net.minecraft.world.item.ItemStack held = serverPlayer.getMainHandItem();
                if (isGift(held)) {
                    held.shrink(1);
                    String mid = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                            .getKey(getType()).getPath();
                    cap.addMentorLoyalty(mid, NenConfig.COMMON.mentorLoyaltyPerGift.get());
                    NenCapabilityProvider.sync(serverPlayer);
                    serverPlayer.sendSystemMessage(Component.literal("§d♥ Lealtad con "
                            + getDisplayName().getString() + ": " + cap.getMentorLoyalty(mid)));
                    triggerAnim("greet");
                    return InteractionResult.SUCCESS;
                }
            }
            // Shift + interactuar: reta al mentor a un sparring no letal en vez de entrenar.
            if (serverPlayer.isShiftKeyDown()) {
                startSpar(serverPlayer, false);
                return InteractionResult.SUCCESS;
            }
            triggerAnim("greet");
            String mid = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                    .getKey(getType()).getPath();
            com.myhunterxh.hatsu.umbrella.HatsuUmbrellas.Umbrella umb =
                    com.myhunterxh.hatsu.umbrella.HatsuUmbrellas.forMentor(mid);
            boolean umbrellaUnlocked = umb != null && cap.hasUnlockedUmbrella(umb.id());
            // Si el paraguas no está desbloqueado, activa (acepta) su misión de confianza de caza/entrega.
            if (umb != null && !umbrellaUnlocked) {
                com.myhunterxh.hatsu.umbrella.MentorTrust.accept(serverPlayer, cap, mid);
            }
            PacketDistributor.sendToPlayer(serverPlayer, new OpenTrainingPacket(this.getId(), umbrellaUnlocked));
        }
        return InteractionResult.SUCCESS;
    }

    /** Objetos válidos como regalo para subir lealtad (materiales valiosos). */
    private static boolean isGift(net.minecraft.world.item.ItemStack s) {
        if (s.isEmpty()) return false;
        var i = s.getItem();
        return i == net.minecraft.world.item.Items.GOLD_INGOT
                || i == net.minecraft.world.item.Items.GOLD_BLOCK
                || i == net.minecraft.world.item.Items.EMERALD
                || i == net.minecraft.world.item.Items.EMERALD_BLOCK
                || i == net.minecraft.world.item.Items.DIAMOND
                || i == net.minecraft.world.item.Items.DIAMOND_BLOCK
                || i == net.minecraft.world.item.Items.NETHERITE_INGOT;
    }

    // ── Sparring (duelo no letal) ───────────────────────────────────────────────

    /**
     * Inicia un duelo no letal: el NPC escala su poder al jugador pero nadie muere.
     * Devuelve true si el duelo arranco. Si {@code arena} es true, omite el mensaje de
     * entrenamiento (el Coliseo pone su propio mensaje).
     */
    private boolean startSpar(ServerPlayer player, boolean arena) {
        if (sparring || isMentorHostile()) return false;
        if (com.myhunterxh.nen.system.Sparring.isSparring(player)) {
            player.displayClientMessage(Component.translatable("mentor.myhunterxh.already_dueling"), true);
            return false;
        }
        INenCapability pcap = NenCapabilityProvider.get(player);
        if (pcap.getSparCooldownTicks() > 0) {
            int secs = (pcap.getSparCooldownTicks() + 19) / 20;
            player.displayClientMessage(Component.translatable("mentor.myhunterxh.rest", secs), true);
            return false;
        }
        sparring = true;
        sparPlayerId = player.getId();
        sparPlayerUuid = player.getUUID();
        sparStartTick = this.tickCount;
        applyStats(player, false); // escala al jugador y cura a tope para un duelo justo (sin perfil letal)
        setTarget(player);
        com.myhunterxh.nen.system.Sparring.add(player.getUUID());
        triggerAnim("greet");
        if (!arena) {
            player.displayClientMessage(Component.translatable("mentor.myhunterxh.spar_start",
                    getDisplayName()), false);
        }
        level().playSound(null, blockPosition(),
                ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.6F, 0.8F);
        return true;
    }

    /**
     * Inicia un combate del Coliseo del Cielo contra este retador, escalando vida y dano
     * por el piso. Server-only. Devuelve true si el combate arranco.
     */
    public boolean startArenaBout(ServerPlayer player, double hpMult, double dmgMult, boolean useNen) {
        if (!startSpar(player, true)) return false;
        arenaBout = true;
        arenaUsesNen = useNen;
        var hpAttr = getAttribute(Attributes.MAX_HEALTH);
        if (hpAttr != null) hpAttr.setBaseValue(hpAttr.getBaseValue() * hpMult);
        var atkAttr = getAttribute(Attributes.ATTACK_DAMAGE);
        if (atkAttr != null) atkAttr.setBaseValue(atkAttr.getBaseValue() * dmgMult);
        setHealth(getMaxHealth());
        return true;
    }

    /** Avanza el sparring: vigila KO, distancia y tiempo limite, y concluye el duelo. */
    private void tickSpar(ServerLevel level) {
        ServerPlayer player = level.getEntity(sparPlayerId) instanceof ServerPlayer p ? p : null;
        if (player == null || player.isRemoved() || player.isDeadOrDying()) {
            endSpar(null, SparEnd.CANCELLED);
            return;
        }
        if (getTarget() != player) setTarget(player);

        if (getHealth() <= com.myhunterxh.nen.system.Sparring.koThreshold(this)) {
            endSpar(player, SparEnd.WIN); // el jugador deja KO al mentor
            return;
        }
        if (player.getHealth() <= com.myhunterxh.nen.system.Sparring.koThreshold(player)) {
            endSpar(player, SparEnd.LOSE); // el mentor deja KO al jugador
            return;
        }
        if (distanceTo(player) > NenConfig.COMMON.sparMaxRangeBlocks.get()
                || this.tickCount - sparStartTick >= NenConfig.COMMON.sparMaxDurationTicks.get()) {
            endSpar(player, SparEnd.DRAW); // se alejo o se acabo el tiempo: tablas
        }
    }

    /** Termina el sparring, restaura a ambos y reparte XP (victoria + resistencia). */
    private void endSpar(ServerPlayer player, SparEnd outcome) {
        int duration = this.tickCount - sparStartTick;
        boolean wasArena = arenaBout;
        arenaBout = false;
        arenaUsesNen = false;
        sparring = false;
        sparPlayerId = -1;
        setTarget(null);
        setHealth(getMaxHealth()); // el mentor se recupera del sparring
        // Siempre liberamos al jugador del registro (aunque ya no este accesible).
        if (sparPlayerUuid != null) {
            com.myhunterxh.nen.system.Sparring.remove(sparPlayerUuid);
            sparPlayerUuid = null;
        }
        if (player == null || outcome == SparEnd.CANCELLED) {
            if (wasArena) this.discard(); // el retador del Coliseo es desechable
            return;
        }

        // Combate del Coliseo: recompensas y progreso de piso los gestiona HeavensArena.
        if (wasArena) {
            com.myhunterxh.nen.system.HeavensArena.onBoutEnd(player, this, outcome == SparEnd.WIN, duration);
            this.discard();
            return;
        }

        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setSparCooldownTicks(NenConfig.COMMON.sparCooldownTicks.get()); // descanso entre duelos
        int endurance = Math.min(NenConfig.COMMON.sparMaxEnduranceXp.get(),
                (duration / 20) * NenConfig.COMMON.sparXpPerSecond.get());
        int xp = endurance;
        Component msg;
        switch (outcome) {
            case WIN -> {
                xp += NenConfig.COMMON.sparWinXp.get() * (1 + getMentorRank().ordinal());
                cap.addSparWins(1); // metrica de logros de Nen
                com.myhunterxh.nen.system.HunterAttributes.train(player, cap,
                        com.myhunterxh.nen.HunterAttribute.FUERZA, NenConfig.COMMON.attrEffortSpar.get());
                // Misión de confianza: si la del mentor es de sparring, vencerle la completa.
                String tmid = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getKey(getType()).getPath();
                com.myhunterxh.hatsu.umbrella.MentorTrust.onSparWin(player, cap, tmid);
                // Transfusión (Ciencia Quimera): vencer a un mentor te entrega un vial de su tipo de
                // aura. Es la vía para conseguir viales de tipos no afines al tuyo. El cooldown de spar
                // limita el ritmo de forma natural.
                net.minecraft.world.item.ItemStack vial =
                        com.myhunterxh.items.AuraVialItem.create(getMentorType(), 1);
                if (!player.getInventory().add(vial)) player.drop(vial, false);
                player.displayClientMessage(Component.translatable("quimera.myhunterxh.transfusion",
                        Component.translatable("nen.myhunterxh.type." + getMentorType().getSerialName())), true);
                msg = Component.translatable("mentor.myhunterxh.spar_win", getDisplayName());
                // Lealtad: superar a un mentor invocado por el Teléfono refuerza el vínculo.
                if (this.getPersistentData().getBoolean("PhoneSummon")) {
                    String mid = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                            .getKey(getType()).getPath();
                    // Los mentores son muy fuertes: vencer a uno de rango alto da más lealtad.
                    int gain = NenConfig.COMMON.mentorLoyaltyPerSpar.get() * (1 + getMentorRank().ordinal());
                    cap.addMentorLoyalty(mid, gain);
                    player.sendSystemMessage(Component.literal("§d♥ Lealtad con "
                            + getDisplayName().getString() + ": " + cap.getMentorLoyalty(mid)));
                }
            }
            case LOSE -> {
                // El jugador queda KO pero no muere: se recupera a media vida.
                player.setHealth(Math.max(player.getHealth(), player.getMaxHealth() * 0.5F));
                msg = Component.translatable("mentor.myhunterxh.spar_lose", getDisplayName());
            }
            default -> msg = Component.translatable("mentor.myhunterxh.spar_draw");
        }
        if (xp > 0) {
            cap.addHunterXP(xp);
            com.myhunterxh.nen.system.NenProgression.recalculate(cap);
        }
        net.minecraft.network.chat.MutableComponent out = Component.empty().append(msg);
        if (xp > 0) out.append(Component.translatable("mentor.myhunterxh.spar_xp_suffix", xp));
        player.displayClientMessage(out, false);
        NenCapabilityProvider.sync(player);
        level().playSound(null, blockPosition(),
                ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.7F,
                outcome == SparEnd.WIN ? 1.5F : 1.0F);
    }
}
