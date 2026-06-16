package com.myhunterxh.hatsu;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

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
    }
}
