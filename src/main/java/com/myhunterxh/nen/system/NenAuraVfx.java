package com.myhunterxh.nen.system;

import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.technique.EnHandler;
import com.myhunterxh.particle.AuraParticleOptions;
import com.myhunterxh.particle.GlowParticleOptions;
import com.myhunterxh.particle.SparkParticleOptions;
import com.myhunterxh.particle.WaveParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Efectos visuales de aura emitidos por el servidor (rework visual 2-3/3), visibles para todos.
 * La pieza central es la <b>carga de Ki</b> del Ren al estilo de Dragon Ball; el resto de técnicas
 * reutilizan el mismo lenguaje visual con intensidades distintas:
 * <ul>
 *   <li><b>Ren</b>: carga completa (columna + escombros en espiral + pulso de suelo + chispas).</li>
 *   <li><b>Ken</b>: aura sostenida (columna moderada + pulso de suelo, sin chispas).</li>
 *   <li><b>Ryu</b>: aura parpadeante (columna ligera, en ticks alternos).</li>
 *   <li><b>En</b>: leve aura + anillo de percepción que se expande al radio del En.</li>
 *   <li><b>Ko</b>: muy poco en el cuerpo, con una <b>concentración densa en la mano</b>.</li>
 * </ul>
 * Color = tipo de Nen del jugador.
 */
public final class NenAuraVfx {

    private NenAuraVfx() {}

    /** Despacha el efecto de aura del jugador según su estado. Llamar cada tick (es barato si no hay nada). */
    public static void tick(ServerPlayer player, INenCapability cap) {
        switch (cap.getActiveTechnique()) {
            case REN -> shroud(player, cap, renIntensity(cap), true, true, true);
            case KEN -> shroud(player, cap, 0.55f, false, true, false);
            case RYU -> { if (player.tickCount % 2 == 0) shroud(player, cap, 0.5f, false, false, false); }
            default -> { }
        }
        if (cap.isEnActive() && player.tickCount % 4 == 0) en(player, cap);
        if (cap.isKoArmed()) ko(player, cap);
    }

    /**
     * Aura envolvente del color del tipo. {@code intensity} (0..1) escala densidad/altura.
     * {@code helix} añade escombros en espiral desde los pies; {@code groundPulse} el anillo de suelo
     * pulsante; {@code sparks} las chispas eléctricas (solo si la intensidad es alta).
     */
    private static void shroud(ServerPlayer player, INenCapability cap, float intensity,
                               boolean helix, boolean groundPulse, boolean sparks) {
        ServerLevel level = player.serverLevel();
        int col = cap.getNenType().getColor();
        AuraParticleOptions aura = new AuraParticleOptions(col);
        RandomSource rnd = player.getRandom();
        double cx = player.getX(), cy = player.getY(), cz = player.getZ();
        double w = player.getBbWidth(), h = player.getBbHeight();

        int ring = 4 + (int) (12 * intensity);
        for (int i = 0; i < ring; i++) {
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            double r = w * (0.5 + 0.3 * rnd.nextDouble());
            double ox = Math.cos(ang) * r, oz = Math.sin(ang) * r;
            double oy = rnd.nextDouble() * h * 0.95;
            spawn(level, aura, cx + ox, cy + oy, cz + oz, -ox * 0.02, 0.08 + 0.14 * intensity, -oz * 0.02);
        }

        // Orbes de brillo propios ascendiendo en la columna: dan el resplandor de "energía" al aura.
        if (player.tickCount % 3 == 0) {
            int glow = 1 + (int) (2 * intensity);
            for (int i = 0; i < glow; i++) {
                double ang = rnd.nextDouble() * Math.PI * 2.0;
                double r = w * (0.3 + 0.3 * rnd.nextDouble());
                double ox = Math.cos(ang) * r, oz = Math.sin(ang) * r;
                double oy = rnd.nextDouble() * h * 0.7;
                level.sendParticles(new GlowParticleOptions(col, 0.26F + 0.18F * intensity),
                        cx + ox, cy + oy, cz + oz, 0, -ox * 0.02, 0.10 + 0.10 * intensity, -oz * 0.02, 1.0);
            }
        }

        if (helix) {
            int helixN = 3 + (int) (4 * intensity);
            double t = player.tickCount * 0.5;
            for (int i = 0; i < helixN; i++) {
                double ang = t + i * (Math.PI * 2.0 / helixN);
                double r = w * 0.7;
                double ox = Math.cos(ang) * r, oz = Math.sin(ang) * r;
                spawn(level, aura, cx + ox, cy + 0.05, cz + oz, -ox * 0.04, 0.28 + 0.16 * intensity, -oz * 0.04);
            }
        }

        if (groundPulse && player.tickCount % 10 == 0) {
            int pts = 18 + (int) (12 * intensity);
            for (int i = 0; i < pts; i++) {
                double ang = (Math.PI * 2.0 / pts) * i;
                double ox = Math.cos(ang), oz = Math.sin(ang);
                spawn(level, aura, cx + ox * w * 0.8, cy + 0.05, cz + oz * w * 0.8,
                        ox * (0.16 + 0.12 * intensity), 0.02, oz * (0.16 + 0.12 * intensity));
            }
            // Onda de choque propia a ras de suelo acompañando el pulso (anillo limpio del color).
            level.sendParticles(new WaveParticleOptions(col, (float) (w * 2.2 + 1.0), true),
                    cx, cy + 0.05, cz, 1, 0.0, 0.0, 0.0, 0.0);
        }

        if (sparks && intensity > 0.6f && player.tickCount % 5 == 0) {
            for (int i = 0; i < 2; i++) {
                double ox = (rnd.nextDouble() - 0.5) * w * 1.6;
                double oy = rnd.nextDouble() * h;
                double oz = (rnd.nextDouble() - 0.5) * w * 1.6;
                // Destellos propios del color del tipo (sustituyen a la chispa vanilla, más coherentes).
                level.sendParticles(new SparkParticleOptions(col, 0.4F),
                        cx + ox, cy + oy, cz + oz, 1, 0.0, 0.0, 0.0, 0.05);
            }
        }
    }

    /** En: leve aura en el cuerpo + un anillo de percepción que se expande hacia el radio del En. */
    private static void en(ServerPlayer player, INenCapability cap) {
        ServerLevel level = player.serverLevel();
        AuraParticleOptions aura = new AuraParticleOptions(cap.getNenType().getColor());
        double cx = player.getX(), cy = player.getY(), cz = player.getZ();
        double radius = EnHandler.perceptionRadius(cap.getHunterLevel());
        double mid = player.getBbHeight() * 0.5;

        int pts = 28;
        for (int i = 0; i < pts; i++) {
            double ang = (Math.PI * 2.0 / pts) * i;
            double ox = Math.cos(ang), oz = Math.sin(ang);
            // Nace cerca del cuerpo y viaja hacia el borde del En (anillo expansivo lento).
            spawn(level, aura, cx + ox * 0.6, cy + mid, cz + oz * 0.6,
                    ox * radius * 0.04, 0.0, oz * radius * 0.04);
        }
    }

    /** Ko: poco en el cuerpo y una concentración densa de aura en la mano principal. */
    private static void ko(ServerPlayer player, INenCapability cap) {
        ServerLevel level = player.serverLevel();
        AuraParticleOptions aura = new AuraParticleOptions(cap.getNenType().getColor());
        RandomSource rnd = player.getRandom();

        // Cuerpo: solo un par de partículas tenues.
        double cx = player.getX(), cy = player.getY(), cz = player.getZ();
        double w = player.getBbWidth(), h = player.getBbHeight();
        for (int i = 0; i < 2; i++) {
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            double ox = Math.cos(ang) * w * 0.5, oz = Math.sin(ang) * w * 0.5;
            spawn(level, aura, cx + ox, cy + rnd.nextDouble() * h * 0.8, cz + oz, 0.0, 0.05, 0.0);
        }

        // Mano: cúmulo denso al frente, a la altura del puño extendido.
        Vec3 look = player.getLookAngle();
        Vec3 hand = player.getEyePosition().add(look.scale(0.5)).add(0.0, -0.4, 0.0);
        for (int i = 0; i < 7; i++) {
            double jx = (rnd.nextDouble() - 0.5) * 0.22;
            double jy = (rnd.nextDouble() - 0.5) * 0.22;
            double jz = (rnd.nextDouble() - 0.5) * 0.22;
            spawn(level, aura, hand.x + jx, hand.y + jy, hand.z + jz,
                    -jx * 0.4, 0.02 - jy * 0.4, -jz * 0.4); // convergen hacia la mano
        }
        // Núcleo de brillo en el puño: el aura concentrada del Ko "luce" como poder reunido.
        level.sendParticles(new GlowParticleOptions(cap.getNenType().getColor(), 0.4F),
                hand.x, hand.y, hand.z, 1, 0.0, 0.0, 0.0, 0.0);
    }

    /** Estallido inicial de la carga: una onda de aura más grande al activar el Ren (un disparo). */
    public static void burst(ServerPlayer player, INenCapability cap) {
        ServerLevel level = player.serverLevel();
        int col = cap.getNenType().getColor();
        AuraParticleOptions aura = new AuraParticleOptions(col);
        double cx = player.getX(), cy = player.getY() + 0.05, cz = player.getZ();
        int pts = 40;
        for (int i = 0; i < pts; i++) {
            double ang = (Math.PI * 2.0 / pts) * i;
            double ox = Math.cos(ang), oz = Math.sin(ang);
            spawn(level, aura, cx + ox * 0.5, cy, cz + oz * 0.5, ox * 0.5, 0.06, oz * 0.5);
        }
        // Remate propio del encendido: onda de choque a ras de suelo + destello luminoso en el pecho.
        level.sendParticles(new WaveParticleOptions(col, 3.2F, true), cx, cy, cz, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(new GlowParticleOptions(col, 1.0F),
                cx, player.getY() + player.getBbHeight() * 0.5, cz, 1, 0.0, 0.0, 0.0, 0.0);
    }

    /** Emite una sola partícula con velocidad exacta (count=0 hace que delta sea la velocidad). */
    private static void spawn(ServerLevel level, AuraParticleOptions opts,
                              double x, double y, double z, double vx, double vy, double vz) {
        level.sendParticles(opts, x, y, z, 0, vx, vy, vz, 1.0);
    }

    /** Intensidad [0.4..1.0] del Ren derivada del nivel de Cazador. */
    private static float renIntensity(INenCapability cap) {
        int level = cap.getHunterLevel();
        return 0.4f + Math.min(0.6f, level / 100.0f * 0.6f);
    }
}
