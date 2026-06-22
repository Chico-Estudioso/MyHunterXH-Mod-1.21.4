package com.myhunterxh.hatsu;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.particle.GlowParticleOptions;
import com.myhunterxh.particle.WaveParticleOptions;

/**
 * <b>Sabor temático del casteo</b>: utilidades para que lo que se ve al lanzar una técnica salga de
 * la mano del jugador (la "palma") con la partícula de acento del elemento de esa técnica (chispas
 * para rayo, llamas para fuego, escarcha para hielo…). Así el casteo y el efecto lanzado comparten
 * lenguaje visual y "tienen sentido" entre sí.
 */
public final class NenFlavor {

    private NenFlavor() {}

    /** Posición aproximada de la mano principal extendida, a la altura del puño al frente. */
    public static Vec3 handPos(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        return p.getEyePosition().add(look.scale(0.6)).add(0.0, -0.35, 0.0);
    }

    /** Emite un puñado de partículas de acento en la mano: el casteo "sale de la palma". */
    public static void handBurst(ServerPlayer p, ParticleOptions accent, int count) {
        ServerLevel level = p.serverLevel();
        Vec3 hand = handPos(p);
        RandomSource rnd = p.getRandom();
        for (int i = 0; i < count; i++) {
            double jx = (rnd.nextDouble() - 0.5) * 0.25;
            double jy = (rnd.nextDouble() - 0.5) * 0.25;
            double jz = (rnd.nextDouble() - 0.5) * 0.25;
            level.sendParticles(accent, hand.x + jx, hand.y + jy, hand.z + jz, 1, 0.0, 0.0, 0.0, 0.0);
        }
        // Resplandor de Nen en la palma: orbe luminoso del color del tipo del lanzador. Da el
        // "fogonazo" vistoso del casteo a TODA técnica que emite acento desde la mano.
        handGlow(p, NenCapabilityProvider.get(p).getNenType().getColor());
    }

    /** Orbe de brillo del color dado en la palma del lanzador (fogonazo de casteo). */
    public static void handGlow(ServerPlayer p, int color) {
        Vec3 hand = handPos(p);
        p.serverLevel().sendParticles(new GlowParticleOptions(color, 0.6F),
                hand.x, hand.y, hand.z, 1, 0.02, 0.02, 0.02, 0.0);
    }

    /**
     * Traza una "atadura": una línea de partículas entre dos puntos (de la mano del lanzador al
     * objetivo). Sirve para cadenas conjuradas, agujas teledirigidas y similares.
     */
    public static void tether(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle, double step) {
        Vec3 delta = to.subtract(from);
        double dist = delta.length();
        if (dist < 1.0E-4) return;
        Vec3 dir = delta.scale(1.0 / dist);
        for (double d = 0.0; d <= dist; d += step) {
            Vec3 pos = from.add(dir.scale(d));
            level.sendParticles(particle, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** Atadura desde la mano del lanzador hasta el centro de un objetivo. */
    public static void tetherToEntity(ServerPlayer p, net.minecraft.world.entity.LivingEntity target, ParticleOptions particle) {
        tether(p.serverLevel(), handPos(p), target.getBoundingBox().getCenter(), particle, 0.4);
    }

    /** Anillo horizontal de partículas alrededor de un centro (pulso/onda visual). */
    public static void ring(ServerLevel level, Vec3 center, double radius, ParticleOptions particle, int points) {
        for (int i = 0; i < points; i++) {
            double a = (Math.PI * 2.0 * i) / points;
            double x = center.x + Math.cos(a) * radius;
            double z = center.z + Math.sin(a) * radius;
            level.sendParticles(particle, x, center.y, z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /**
     * Onda de choque limpia ({@code nen_wave}) centrada en {@code center}: un anillo expansivo del
     * color dado que crece hasta {@code radius}. Pensada para escudos/barreras y explosiones, como
     * alternativa vistosa al anillo de puntos.
     */
    public static void shockwave(ServerLevel level, Vec3 center, int color, float radius) {
        shockwave(level, center, color, radius, false);
    }

    /**
     * Variante de {@link #shockwave} con orientación elegible: {@code ground=true} dibuja el anillo
     * tumbado en el suelo (cúpulas/escudos), {@code false} orientado a la cámara (explosiones).
     */
    public static void shockwave(ServerLevel level, Vec3 center, int color, float radius, boolean ground) {
        level.sendParticles(new WaveParticleOptions(color, radius, ground),
                center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
    }
}
