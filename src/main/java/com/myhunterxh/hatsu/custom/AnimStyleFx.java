package com.myhunterxh.hatsu.custom;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import com.myhunterxh.hatsu.Dust;

/**
 * Reproduce en el mundo las partículas del {@link AnimStyle} elegido para un Hatsu propio, coloreadas
 * por su acento. Se llama al castear la técnica. Cada estilo es un patrón distinto.
 */
public final class AnimStyleFx {

    private AnimStyleFx() {}

    public static void play(ServerLevel level, AnimStyle style, Vec3 c, int rgb) {
        DustParticleOptions dust = Dust.of(rgb & 0xFFFFFF, 1.3F);
        switch (style) {
            case SPIRAL -> {
                for (int i = 0; i < 26; i++) {
                    double a = i * 0.5, r = 0.3 + i * 0.06;
                    p(level, dust, c.x + Math.cos(a) * r, c.y + i * 0.05, c.z + Math.sin(a) * r);
                }
            }
            case BURST -> level.sendParticles(dust, c.x, c.y + 1, c.z, 45, 0.6, 0.6, 0.6, 0.25);
            case RAY -> {
                for (int i = 0; i < 24; i++) p(level, dust, c.x, c.y + 1, c.z);
                level.sendParticles(dust, c.x, c.y + 1, c.z, 10, 0.05, 0.05, 0.05, 0.2);
            }
            case ORBIT -> {
                for (int i = 0; i < 24; i++) {
                    double a = i * 0.26;
                    p(level, dust, c.x + Math.cos(a) * 1.3, c.y + 1 + Math.sin(a * 2) * 0.2, c.z + Math.sin(a) * 1.3);
                }
            }
            case DOME -> {
                for (int i = 0; i < 34; i++) {
                    double a = i * 0.4, ph = i * 0.09;
                    p(level, dust, c.x + Math.cos(a) * 1.6 * Math.cos(ph), c.y + 0.2 + Math.sin(ph) * 1.6,
                            c.z + Math.sin(a) * 1.6 * Math.cos(ph));
                }
            }
            case RAIN -> level.sendParticles(dust, c.x, c.y + 3.5, c.z, 34, 1.6, 0.1, 1.6, 0.0);
            case WAVE -> {
                for (int i = 0; i < 30; i++) {
                    double a = i * 0.21;
                    p(level, dust, c.x + Math.cos(a) * 2.2, c.y + 0.2, c.z + Math.sin(a) * 2.2);
                }
            }
            case PULSE -> {
                for (double r = 0.4; r <= 2.2; r += 0.45) {
                    for (int i = 0; i < 12; i++) {
                        double a = i * 0.52;
                        p(level, dust, c.x + Math.cos(a) * r, c.y + 1, c.z + Math.sin(a) * r);
                    }
                }
            }
        }
    }

    private static void p(ServerLevel level, DustParticleOptions dust, double x, double y, double z) {
        level.sendParticles(dust, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
    }
}
