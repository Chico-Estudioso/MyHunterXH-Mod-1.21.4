package com.myhunterxh.dimension;

import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.IslandZone;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Dónde no se rompe nada, ni a mano ni con Hatsus: las arenas de Greed Island y, en Pórpora, las arenas de los jefes,
 * las poblaciones, los campos de entrenamiento y el centro. En el resto de la isla se puede picar y construir.
 */
public final class ArenaProtection {

    /** Bloques protegidos alrededor de cada lugar de la isla. */
    private static final int SITE_MARGIN = 10;

    private ArenaProtection() {}

    public static boolean isProtected(Level level, BlockPos pos) {
        if (level.dimension() == GreedIsland.DIM) return true;
        if (level.dimension() != Porpora.DIM) return false;
        int x = pos.getX(), z = pos.getZ();
        return !IslandShape.isNear(x, z)
                || IslandSite.near(x, z, SITE_MARGIN) != null
                || IslandShape.zoneAt(x, z) == IslandZone.CENTRO;
    }
}
