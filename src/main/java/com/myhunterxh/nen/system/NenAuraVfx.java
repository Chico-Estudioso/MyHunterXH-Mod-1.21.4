package com.myhunterxh.nen.system;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.particle.AuraParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

/**
 * Efectos visuales de aura emitidos por el servidor (rework visual 2/3): la <b>carga de Ki</b> del
 * Ren, al estilo de Dragon Ball, visible para todos los jugadores cercanos. Combina una columna de
 * llamas ascendente, escombros en espiral subiendo desde los pies, un pulso de choque en el suelo y
 * chispas eléctricas cuando la carga es intensa. El color es el del tipo de Nen del jugador.
 */
public final class NenAuraVfx {

    private NenAuraVfx() {}

    /** Emite la carga de Ki del Ren para este jugador (llamar cada tick mientras Ren esté activo). */
    public static void tickRen(ServerPlayer player, INenCapability cap) {
        ServerLevel level = player.serverLevel();
        AuraParticleOptions aura = new AuraParticleOptions(cap.getNenType().getColor());
        RandomSource rnd = player.getRandom();

        double cx = player.getX(), cy = player.getY(), cz = player.getZ();
        double w = player.getBbWidth(), h = player.getBbHeight();
        float intensity = renIntensity(cap); // 0.4 .. 1.0

        // 1) Columna de llamas envolviendo el cuerpo (más densa/alta con la intensidad).
        int ring = 8 + (int) (8 * intensity);
        for (int i = 0; i < ring; i++) {
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            double r = w * (0.5 + 0.3 * rnd.nextDouble());
            double ox = Math.cos(ang) * r, oz = Math.sin(ang) * r;
            double oy = rnd.nextDouble() * h * 0.95;
            spawn(level, aura, cx + ox, cy + oy, cz + oz, -ox * 0.02, 0.12 + 0.12 * intensity, -oz * 0.02);
        }

        // 2) Escombros/aura en espiral ascendente desde los pies (hélice giratoria).
        int helix = 3 + (int) (4 * intensity);
        double t = player.tickCount * 0.5;
        for (int i = 0; i < helix; i++) {
            double ang = t + i * (Math.PI * 2.0 / helix);
            double r = w * 0.7;
            double ox = Math.cos(ang) * r, oz = Math.sin(ang) * r;
            spawn(level, aura, cx + ox, cy + 0.05, cz + oz, -ox * 0.04, 0.28 + 0.16 * intensity, -oz * 0.04);
        }

        // 3) Pulso de choque en el suelo (onda expansiva pulsante).
        if (player.tickCount % 10 == 0) {
            int pts = 20 + (int) (12 * intensity);
            for (int i = 0; i < pts; i++) {
                double ang = (Math.PI * 2.0 / pts) * i;
                double ox = Math.cos(ang), oz = Math.sin(ang);
                spawn(level, aura, cx + ox * w * 0.8, cy + 0.05, cz + oz * w * 0.8,
                        ox * (0.18 + 0.12 * intensity), 0.02, oz * (0.18 + 0.12 * intensity));
            }
        }

        // 4) Chispas eléctricas crepitando alrededor cuando la carga es alta.
        if (intensity > 0.6f && player.tickCount % 5 == 0) {
            for (int i = 0; i < 2; i++) {
                double ox = (rnd.nextDouble() - 0.5) * w * 1.6;
                double oy = rnd.nextDouble() * h;
                double oz = (rnd.nextDouble() - 0.5) * w * 1.6;
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        cx + ox, cy + oy, cz + oz, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    /**
     * Estallido inicial de la carga: una onda de aura más grande al activar el Ren (un solo disparo).
     */
    public static void burst(ServerPlayer player, INenCapability cap) {
        ServerLevel level = player.serverLevel();
        AuraParticleOptions aura = new AuraParticleOptions(cap.getNenType().getColor());
        double cx = player.getX(), cy = player.getY() + 0.05, cz = player.getZ();
        int pts = 40;
        for (int i = 0; i < pts; i++) {
            double ang = (Math.PI * 2.0 / pts) * i;
            double ox = Math.cos(ang), oz = Math.sin(ang);
            spawn(level, aura, cx + ox * 0.5, cy, cz + oz * 0.5, ox * 0.5, 0.06, oz * 0.5);
        }
    }

    /** Emite una sola partícula con velocidad exacta (count=0 hace que delta sea la velocidad). */
    private static void spawn(ServerLevel level, AuraParticleOptions opts,
                              double x, double y, double z, double vx, double vy, double vz) {
        level.sendParticles(opts, x, y, z, 0, vx, vy, vz, 1.0);
    }

    /**
     * Intensidad [0.4..1.0] del Ren derivada del nivel de Cazador (el mod modela Ren por ticks,
     * no por nivel discreto): a mayor nivel, carga más densa, alta y con chispas.
     */
    private static float renIntensity(INenCapability cap) {
        int level = cap.getHunterLevel();
        return 0.4f + Math.min(0.6f, level / 100.0f * 0.6f);
    }
}
