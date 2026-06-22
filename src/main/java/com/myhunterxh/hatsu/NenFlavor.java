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
     * <b>Orbe de poder en el puño</b>: efecto de "concentración de aura" mientras se canaliza o conjura
     * una técnica. Forma un núcleo luminoso que crece con la {@code intensity} (0..1) y hace converger
     * pequeños orbes de energía hacia la mano, como si el jugador reuniera poder. Llamar cada pocos
     * ticks durante el casteo.
     */
    public static void concentrationOrb(ServerPlayer p, int color, float intensity) {
        ServerLevel level = p.serverLevel();
        Vec3 hand = handPos(p);
        RandomSource rnd = p.getRandom();
        float t = intensity < 0.0F ? 0.0F : (intensity > 1.0F ? 1.0F : intensity);
        // Núcleo pulsante que crece con la intensidad.
        float core = 0.25F + 0.55F * t;
        level.sendParticles(new GlowParticleOptions(color, core),
                hand.x, hand.y, hand.z, 1, 0.01, 0.01, 0.01, 0.0);
        // Energía que converge hacia el puño: orbes pequeños naciendo en una esfera y cayendo al centro.
        int n = 3 + (int) (t * 4);
        double radius = 0.55 + 0.25 * t;
        for (int i = 0; i < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2.0;
            double el = (rnd.nextDouble() - 0.5) * Math.PI;
            double ce = Math.cos(el);
            double ox = Math.cos(a) * ce * radius;
            double oy = Math.sin(el) * radius;
            double oz = Math.sin(a) * ce * radius;
            // count=0 => (dx,dy,dz) es la VELOCIDAD: la dirigimos hacia dentro (hacia la mano).
            double sp = 0.10;
            level.sendParticles(new GlowParticleOptions(color, 0.16F),
                    hand.x + ox, hand.y + oy, hand.z + oz, 0, -ox * sp, -oy * sp, -oz * sp, 1.0);
        }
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
