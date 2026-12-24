package com.myhunterxh.dimension;

import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.IslandZone;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Dónde no se rompe nada, ni a mano ni con Hatsus: las arenas de Greed Island y, en Pórpora, las arenas de los jefes,
 * las poblaciones, los campos de entrenamiento y el centro (salvo lo hondo de su montaña). En el resto de la isla se puede picar y construir.
 */
public final class ArenaProtection {

    /** Bloques protegidos alrededor de cada lugar de la isla. */
    private static final int SITE_MARGIN = 10;

    /** Por debajo de esto, la montaña del Palacio se puede picar: ahí se esconde la Alborita. */
    public static final int MOUNTAIN_CORE = 90;

    private ArenaProtection() {}

    public static boolean isProtected(Level level, BlockPos pos) {
        if (level.dimension() == GreedIsland.DIM) return true;
        if (level.dimension() != Porpora.DIM) return false;
        int x = pos.getX(), z = pos.getZ();
        if (!IslandShape.isNear(x, z)) return true;
        IslandSite site = IslandSite.near(x, z, SITE_MARGIN);
        if (site == IslandSite.PALACIO || IslandShape.zoneAt(x, z) == IslandZone.CENTRO) return pos.getY() >= MOUNTAIN_CORE;
        return site != null;
    }
}
