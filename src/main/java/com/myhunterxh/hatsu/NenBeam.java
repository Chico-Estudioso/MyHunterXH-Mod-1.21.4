package com.myhunterxh.hatsu;

import com.myhunterxh.nen.NenType;
import com.myhunterxh.particle.AuraParticleOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Efecto continuo de <b>cono/aliento de aura</b> para tecnicas canalizadas (CHANNELED): cada tick
 * daña a los seres dentro de un cono frontal y dibuja un chorro de particulas del color del tipo de
 * Nen, visible para todos. Sirve de base para "alientos"/"chorros" temáticos por tipo (fuego del
 * Emisor, descarga del Transmutador, etc.). Adaptacion del arquetipo de hechizo continuo de Iron's
 * Spells &amp; Spellbooks (clase y semantica propias).
 */
public final class NenBeam {

    private NenBeam() {}

    /**
     * Aplica un tick de cono frontal. {@code range} alcance, {@code halfAngleDeg} medio angulo del
     * cono, {@code damage} dano por tick a cada ser alcanzado.
     */
    public static void cone(ServerLevel level, ServerPlayer source, NenType type,
                            double range, double halfAngleDeg, float damage) {
        cone(level, source, type, range, halfAngleDeg, damage, null);
    }

    /**
     * Igual que {@link #cone(ServerLevel, ServerPlayer, NenType, double, double, float)} pero rocía
     * además una partícula de <b>acento</b> temática a lo largo del chorro (p.ej. chispas de rayo).
     */
    public static void cone(ServerLevel level, ServerPlayer source, NenType type,
                            double range, double halfAngleDeg, float damage, ParticleOptions accent) {
        for (LivingEntity t : inCone(source, range, halfAngleDeg)) {
            t.hurtServer(level, source.damageSources().playerAttack(source), damage);
        }
        spray(level, source, type.getColor(), range, halfAngleDeg, accent);
    }

    /** Los que hay dentro del cono, sin contar a los que tapa una pared. */
    public static List<LivingEntity> inCone(ServerPlayer source, double range, double halfAngleDeg) {
        Vec3 eye = source.getEyePosition(), look = source.getLookAngle();
        double cosHalf = Math.cos(Math.toRadians(halfAngleDeg));
        return Aim.near(source, range).stream().filter(t -> {
            Vec3 to = t.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            return dist <= range && (dist < 1.0 || to.scale(1.0 / dist).dot(look) >= cosHalf) && source.hasLineOfSight(t);
        }).toList();
    }

    /** Solo el chorro de partículas, que se ensancha con la distancia. */
    public static void spray(ServerLevel level, ServerPlayer source, int color, double range, double halfAngleDeg, ParticleOptions accent) {
        Vec3 eye = source.getEyePosition(), look = source.getLookAngle();
        int steps = 8;
        double spreadMax = Math.tan(Math.toRadians(halfAngleDeg)) * range;
        for (int i = 1; i <= steps; i++) {
            double d = range * i / steps;
            Vec3 p = eye.add(look.scale(d));
            double spread = spreadMax * i / steps;
            level.sendParticles(new DustParticleOptions(color, 1.4F),
                    p.x, p.y, p.z, 2, spread * 0.5, spread * 0.5, spread * 0.5, 0.01);
            level.sendParticles(new AuraParticleOptions(color), p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            if (accent != null) {
                level.sendParticles(accent, p.x, p.y, p.z, 1, spread * 0.3, spread * 0.3, spread * 0.3, 0.01);
            }
        }
    }
}
