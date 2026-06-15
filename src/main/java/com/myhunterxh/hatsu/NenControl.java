package com.myhunterxh.hatsu;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Efectos de <b>control de masas</b> de aura (atracción/telequinesis y atrapamiento/raíz), pensados
 * sobre todo para Manipuladores y Conjuradores. Adaptación de arquetipos de control de Iron's Spells
 * &amp; Spellbooks (semántica y clase propias). Todo server-side; partículas visibles para todos.
 */
public final class NenControl {

    private NenControl() {}

    /** Atrae a los seres vivos del radio hacia {@code center} (telequinesis). */
    public static void pull(ServerLevel level, Vec3 center, double radius, double strength,
                            ServerPlayer source, int color) {
        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius), e -> e.isAlive() && e != source)) {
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

    /** Atrapa/enraíza a los seres del radio (ralentización fuerte + debilidad) durante un tiempo. */
    public static void ensnare(ServerLevel level, Vec3 pos, double radius, int durationTicks,
                               ServerPlayer source, int color) {
        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(pos, pos).inflate(radius), e -> e.isAlive() && e != source)) {
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 6));
            t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 2));
        }
        level.sendParticles(new DustParticleOptions(color, 1.3F),
                pos.x, pos.y + 0.3, pos.z, 40, radius * 0.5, 0.2, radius * 0.5, 0.0);
    }
}
