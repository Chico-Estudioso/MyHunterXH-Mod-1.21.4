package com.myhunterxh.entity.ai;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.hatsu.Dust;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.nameless.Echoes;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.in.Prick;
import com.myhunterxh.nen.in.Unseen;
import com.myhunterxh.nen.mau.MauEffects;
import com.myhunterxh.particle.WaveParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/**
 * Meta de IA para NPCs con Nen: activa una técnica ofensiva o defensiva según
 * su tipo de Nen cada 4-7 segundos mientras tiene objetivo en combate cercano.
 *
 * Técnicas por tipo:
 *  ENHANCER    – Ko: su golpe pega el doble un rato
 *  TRANSMUTER  – Speed Burst: corre más y pega más
 *  EMITTER     – Nen Blast: explosión a su alrededor, tan fuerte como su golpe
 *  CONJURER    – Nen Shield: Resistance + Absorption en sí mismo
 *  MANIPULATOR – Aura Bind: Slowness + Weakness en el objetivo
 *  SPECIALIST  – Combo: pega más, corre más y frena al objetivo
 *
 * Tres de ellos esconden de vez en cuando el golpe con In: se nota la punzada y hay dos segundos para mirar o quitarse.
 *
 * La llevan todos los que pelean, pero solo la usa quien tiene Nen: los de la calle lo despiertan más tarde (FoeGrowth).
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
        if (mob instanceof WorldNpcEntity npc && npc.squad() != null && npc.squad().waits(npc)) return false; // aún no le toca
        INenCapability cap = mob.getData(ModCapabilities.NEN);
        if (!cap.isNenUnlocked() || !cap.isNenActivated() || NenControl.isSilenced(mob)) return false;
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
        // Con tope: a nivel 39 la cuenta daría 6. La escala fina ya la pone el nivel.
        int power = Math.min(NenConfig.COMMON.npcNenPowerMax.get(),
                Math.max(0, cap.getHunterLevel() / 5 - 1));
        int dur   = 60 + power * 20;

        if (target instanceof ServerPlayer p && hides() && Prick.canAnswer(p)) ambush(p, level);
        else activate(cap.getNenType(), power, dur, target, level);
        cooldown = MIN_COOLDOWN + mob.getRandom().nextInt(COOLDOWN_JITTER);
    }

    // ── golpe escondido ───────────────────────────────────────────────────────

    /** Bloques alrededor de donde estaba el jugador. */
    private static final double AMBUSH = 2.6;

    private boolean hides() {
        EntityType<?> type = mob.getType();
        return (type == ModWorldNpcs.CAZADOR_RENEGADO.get() || type == ModWorldNpcs.ASESINO_SUELDO.get() || type == ModWorldNpcs.PORPORA_VIDENTE.get())
                && mob.getRandom().nextDouble() < NenConfig.COMMON.inFoeChance.get();
    }

    /** Deja su aura escondida donde está el jugador y la revienta al rato. */
    private void ambush(ServerPlayer p, ServerLevel level) {
        Prick.warn(p, mob);
        Vec3 at = p.position();
        int fall = Prick.delay(p);
        float damage = (float) (mob.getAttributeValue(Attributes.ATTACK_DAMAGE) * NenConfig.COMMON.inFoeHit.get());
        MauEffects.add(new MauEffects.Active() {
            private int age;
            /** Lo que ya ha visto lo sigue viendo, aunque se le apague el Gyo. */
            private boolean seen = Unseen.looks(p);

            @Override
            public boolean tick() {
                if (!mob.isAlive() || NenControl.isSilenced(mob)) return false;
                seen |= Unseen.looks(p);
                if (++age % 4 == 1) Unseen.by(seen ? null : mob, () -> ring(level, at));
                if (age < fall) return true;
                level.sendParticles(new WaveParticleOptions(Prick.VEIL, (float) AMBUSH, true), at.x, at.y + 0.1, at.z, 1, 0, 0, 0, 0);
                sound(level, "entity.evoker_fangs.attack", 0.9F, 0.8F);
                if (p.level() == level && p.position().distanceTo(at) <= AMBUSH) p.hurt(mob.damageSources().mobAttack(mob), damage);
                return false;
            }
        });
    }

    private static void ring(ServerLevel level, Vec3 at) {
        for (int i = 0; i < 20; i++) {
            double a = Math.PI / 10 * i;
            level.sendParticles(Dust.of(Prick.VEIL, 1.0F), at.x + Math.cos(a) * AMBUSH, at.y + 0.15, at.z + Math.sin(a) * AMBUSH, 1, 0, 0, 0, 0);
        }
    }

    // ── técnicas ──────────────────────────────────────────────────────────────

    private void activate(NenType type, int power, int dur, LivingEntity target, ServerLevel level) {
        switch (type) {
            case ENHANCER -> {
                fury(NenConfig.COMMON.foeFuryEnhancer.get(), dur);
                particles(level, mob, 20, 0.4, ParticleTypes.FLAME);
                sound(level, "entity.blaze.shoot", 0.5f, 1.4f);
            }
            case TRANSMUTER -> {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,    dur, 1 + power, false, false));
                fury(NenConfig.COMMON.foeFuryTransmuter.get(), dur);
                particles(level, mob, 25, 0.4, ParticleTypes.ELECTRIC_SPARK);
                sound(level, "entity.lightning_bolt.impact", 0.4f, 1.6f);
            }
            case EMITTER -> {
                float damage = (float) (mob.getAttributeValue(Attributes.ATTACK_DAMAGE) * NenConfig.COMMON.foeBlast.get());
                AABB box = mob.getBoundingBox().inflate(7.0);
                List<Player> players = level.getEntitiesOfClass(Player.class, box);
                for (Player p : players) {
                    p.hurt(mob.damageSources().magic(), damage);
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
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 1 + power, false, false));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,          dur, 0,         false, false));
                particles(level, target, 20, 0.5, ParticleTypes.WITCH);
                sound(level, "entity.elder_guardian.curse", 0.5f, 1.3f);
            }
            case SPECIALIST -> {
                fury(NenConfig.COMMON.foeFurySpecialist.get(), dur);
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,    dur, 1,         false, false));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur / 2, 1, false, false));
                particles(level, mob, 30, 0.6, ParticleTypes.DRAGON_BREATH);
                sound(level, "entity.ender_dragon.growl", 0.4f, 1.8f);
            }
        }
    }

    /** Sube su golpe en esa parte (1.0 = el doble) un rato. */
    private void fury(double by, int dur) {
        if (Echoes.isEcho(mob)) by *= NenConfig.COMMON.echoFury.get(); // ya pegan por la hondura: el doble encima mataría de un golpe
        int grade = (int) Math.round(by * 10);
        if (grade > 0) mob.addEffect(new MobEffectInstance(ModEffects.NEN_FURY, dur, grade - 1, false, false));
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
