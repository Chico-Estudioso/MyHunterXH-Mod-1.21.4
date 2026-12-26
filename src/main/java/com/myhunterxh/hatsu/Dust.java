package com.myhunterxh.hatsu;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.FastColor;
import net.minecraft.world.phys.Vec3;

/** Polvo de color a partir de un número RRGGBB, que es como guarda los colores todo el mod. */
public final class Dust {

    private Dust() {}

    public static DustParticleOptions of(int rgb, float size) {
        return new DustParticleOptions(Vec3.fromRGB24(rgb).toVector3f(), size);
    }

    /** Un color entre dos: con 0 es el primero y con 1 el segundo. */
    public static int mix(int a, int b, float f) { return FastColor.ARGB32.lerp(f, 0xFF000000 | a, 0xFF000000 | b) & 0xFFFFFF; }
}
