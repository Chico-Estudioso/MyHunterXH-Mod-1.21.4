package com.myhunterxh.hatsu;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que un Hatsu le hace a la voluntad de otro: arrastrarlo, clavarlo en el sitio o cortarle el Nen. Todas las técnicas de
 * control pasan por aquí, para que duren lo mismo y los jefes aguanten siempre igual.
 */
public final class NenControl {

    private NenControl() {}

    private static boolean isBoss(LivingEntity e) {
        return e instanceof NenMentor mentor && mentor.isBoss();
    }

    /** Lo deja clavado: ni anda ni salta, pero puede seguir pegando a quien tenga al lado. A un jefe, solo un momento. */
    public static void bind(LivingEntity e, int ticks) {
        int real = isBoss(e) ? (int) (ticks * NenConfig.COMMON.hatsuBossControl.get()) : ticks;
        if (real <= 0) return;
        e.addEffect(new MobEffectInstance(ModEffects.BOUND, real, 0));
        e.setDeltaMovement(0.0, Math.min(0.0, e.getDeltaMovement().y), 0.0);
        e.hurtMarked = true;
    }

    /** Le corta el Nen: ni técnicas ni toda su defensa mientras dure. A un jefe no hay quien se lo corte. */
    public static void silence(LivingEntity e, int ticks) {
        if (isBoss(e) || ticks <= 0) return;
        e.addEffect(new MobEffectInstance(ModEffects.FORCED_ZETSU, ticks, 0));
        if (e instanceof ServerPlayer p) {
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.setCollapseLockout(Math.max(cap.getCollapseLockout(), ticks));
            NenCapabilityProvider.sync(p);
        }
    }

    public static boolean isSilenced(LivingEntity e) { return e.hasEffect(ModEffects.FORCED_ZETSU); }

    /** Aturdido: clavado, sin fuerza y sin Nen. */
    public static void stun(LivingEntity e, int ticks) {
        bind(e, ticks);
        silence(e, ticks);
        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 2));
    }

    /** Atrae a los seres vivos del radio hacia {@code center} (telequinesis). */
    public static void pull(ServerLevel level, Vec3 center, double radius, double strength,
                            ServerPlayer source, int color) {
        for (LivingEntity t : Aim.near(level, center, radius, source)) {
            Vec3 dir = center.subtract(t.position());
            double d = dir.length();
            if (d < 0.5) continue;
            Vec3 v = dir.scale(strength / d);
            t.push(v.x, Math.min(0.4, v.y + 0.1), v.z);
            t.hurtMarked = true;
        }
        level.sendParticles(new DustParticleOptions(color, 1.4F),
                center.x, center.y + 0.5, center.z, 30, radius * 0.4, 0.4, radius * 0.4, 0.02);
    }

    /** Atrapa a los que haya en el radio: clavados y pegando menos. */
    public static void ensnare(ServerLevel level, Vec3 pos, double radius, int durationTicks,
                               ServerPlayer source, int color) {
        for (LivingEntity t : Aim.near(level, pos, radius, source)) {
            bind(t, durationTicks);
            t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 1));
        }
        level.sendParticles(new DustParticleOptions(color, 1.3F),
                pos.x, pos.y + 0.3, pos.z, 40, radius * 0.5, 0.2, radius * 0.5, 0.0);
    }
}
