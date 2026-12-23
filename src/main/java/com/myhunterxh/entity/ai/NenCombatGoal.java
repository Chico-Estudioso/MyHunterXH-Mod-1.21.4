package com.myhunterxh.entity.ai;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;
import java.util.List;

/**
 * Meta de IA para NPCs con Nen: activa una técnica ofensiva o defensiva según
 * su tipo de Nen cada 4-7 segundos mientras tiene objetivo en combate cercano.
 *
 * Técnicas por tipo:
 *  ENHANCER    – Ko: Strength II en sí mismo
 *  TRANSMUTER  – Speed Burst: Speed II + Strength I en sí mismo
 *  EMITTER     – Nen Blast: daño mágico en área alrededor del NPC
 *  CONJURER    – Nen Shield: Resistance + Absorption en sí mismo
 *  MANIPULATOR – Aura Bind: Slowness + Weakness en el objetivo
 *  SPECIALIST  – Combo: Strength + Speed propios + Slowness en objetivo
 */
public class NenCombatGoal extends Goal {

    private static final double ACTIVATION_RANGE = 10.0;
    private static final int MIN_COOLDOWN = 80;
    private static final int COOLDOWN_JITTER = 60;
    /** Ticks que pasan de media entre dos técnicas (lo usa la comparación de la Tarjeta). */
    public static final int AVERAGE_INTERVAL = MIN_COOLDOWN + COOLDOWN_JITTER / 2;

    private final PathfinderMob mob;
    private int cooldown = 40; // arranque diferido de 2s

    public NenCombatGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.noneOf(Flag.class)); // no bloquea metas de movimiento/ataque
    }

    @Override
    public boolean canUse() {
        if (mob.level().isClientSide()) return false;
        if (cooldown-- > 0) return false;
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && mob.distanceTo(target) <= ACTIVATION_RANGE;
    }

    @Override
    public boolean canContinueToUse() { return false; }

    @Override
    public void start() {
        if (!(mob.level() instanceof ServerLevel level)) return;
        LivingEntity target = mob.getTarget();
        if (target == null) return;

        INenCapability cap = mob.getData(ModCapabilities.NEN);
        // Con tope: a nivel 39 la cuenta daría 6, que es Fuerza VIII. La escala fina ya la pone el nivel.
        int power = Math.min(com.myhunterxh.common.config.NenConfig.COMMON.npcNenPowerMax.get(),
                Math.max(0, cap.getHunterLevel() / 5 - 1));
        int dur   = 60 + power * 20;

        activate(cap.getNenType(), power, dur, target, level);
        cooldown = MIN_COOLDOWN + mob.getRandom().nextInt(COOLDOWN_JITTER);
    }

    // ── técnicas ──────────────────────────────────────────────────────────────

    private void activate(NenType type, int power, int dur, LivingEntity target, ServerLevel level) {
        switch (type) {
            case ENHANCER -> {
                mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, dur, 1 + power, false, false));
                particles(level, mob, 20, 0.4, ParticleTypes.FLAME);
                sound(level, "entity.blaze.shoot", 0.5f, 1.4f);
            }
            case TRANSMUTER -> {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,    dur, 1 + power, false, false));
                mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, dur, power,     false, false));
                particles(level, mob, 25, 0.4, ParticleTypes.ELECTRIC_SPARK);
                sound(level, "entity.lightning_bolt.impact", 0.4f, 1.6f);
            }
            case EMITTER -> {
                float damage = 4.0f + power * 2.0f;
                AABB box = mob.getBoundingBox().inflate(7.0);
                List<Player> players = level.getEntitiesOfClass(Player.class, box);
                for (Player p : players) {
                    p.hurtServer(level, mob.damageSources().magic(), damage);
                }
                particles(level, mob, 30, 1.0, ParticleTypes.SONIC_BOOM);
                sound(level, "entity.ender_dragon.flap", 0.6f, 1.6f);
            }
            case CONJURER -> {
                mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, dur, power, false, false));
                mob.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,        dur, power, false, false));
                particles(level, mob, 20, 0.5, ParticleTypes.END_ROD);
                sound(level, "block.enchantment_table.use", 0.8f, 1.2f);
            }
            case MANIPULATOR -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 2 + power, false, false));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,          dur, power,     false, false));
                particles(level, target, 20, 0.5, ParticleTypes.WITCH);
                sound(level, "entity.elder_guardian.curse", 0.5f, 1.3f);
            }
            case SPECIALIST -> {
                mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, dur, 1 + power, false, false));
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,    dur, 1,         false, false));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur / 2, 1, false, false));
                particles(level, mob, 30, 0.6, ParticleTypes.DRAGON_BREATH);
                sound(level, "entity.ender_dragon.growl", 0.4f, 1.8f);
            }
        }
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private static void particles(ServerLevel level, LivingEntity entity, int count,
                                  double spread, net.minecraft.core.particles.SimpleParticleType type) {
        level.sendParticles(type,
                entity.getX(), entity.getY(0.5), entity.getZ(),
                count, spread, spread * 1.2, spread, 0.05);
    }

    private void sound(ServerLevel level, String path, float volume, float pitch) {
        level.playSound(null, mob.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla(path),
                SoundSource.HOSTILE, volume, pitch);
    }
}
