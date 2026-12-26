package com.myhunterxh.hatsu;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.Vec3;

/** Polvo de color a partir de un número RRGGBB, que es como guarda los colores todo el mod. */
public final class Dust {

    private Dust() {}

    public static DustParticleOptions of(int rgb, float size) {
        return new DustParticleOptions(Vec3.fromRGB24(rgb).toVector3f(), size);
    }
}
