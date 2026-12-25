package com.myhunterxh.client.render;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

/** El cielo del Sin Nombre: siempre el mismo rato después de que se vaya el sol, con la niebla del color de la ceniza. */
public final class NamelessSky extends DimensionSpecialEffects.OverworldEffects {

    private static final Vec3 ASH = new Vec3(0.34, 0.29, 0.42);

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        // Cada suelo conserva algo de su niebla.
        return color.scale(0.35).add(ASH.scale(0.55));
    }

    @Override
    public boolean isFoggyAt(int x, int z) { return false; }
}
