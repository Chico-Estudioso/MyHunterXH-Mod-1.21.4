package com.myhunterxh.dimension;

import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.IslandZone;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Dónde no se rompe nada, ni a mano ni con Hatsus: las arenas de Greed Island y, en Pórpora, las arenas de los jefes,
 * las poblaciones, los campos de entrenamiento y el centro (salvo lo hondo de su montaña). En el resto de la isla se puede
 * picar y construir. En el Continente, los dos muros y todo lo que forma parte de la expedición; las maravillas y el terreno, no.
 */
public final class ArenaProtection {

    /** Bloques protegidos alrededor de cada lugar de la isla. */
    private static final int SITE_MARGIN = 10;

    /** Por debajo de esto, la montaña del Palacio se puede picar: ahí se esconde la Alborita. */
    public static final int MOUNTAIN_CORE = 90;

    private ArenaProtection() {}

    public static boolean isProtected(Level level, BlockPos pos) {
        if (level.dimension() == GreedIsland.DIM) return true;
        // En el Sin Nombre, la llegada y las grietas. Su forma solo la sabe el servidor.
        if (Nameless.isHere(level)) return !level.isClientSide() && Nameless.shape().occupied(pos.getX(), pos.getZ(), 3);
        if (level.dimension() != Porpora.DIM) return false;
        int x = pos.getX(), z = pos.getZ();
        if (!IslandShape.isNear(x, z)) return isExpedition(x, z);
        IslandSite site = IslandSite.near(x, z, SITE_MARGIN);
        if (site == IslandSite.PALACIO || IslandShape.zoneAt(x, z) == IslandZone.CENTRO) return pos.getY() >= MOUNTAIN_CORE;
        return site != null;
    }

    private static boolean isExpedition(int x, int z) {
        if (Math.hypot(x - IslandShape.CENTER_X, z - IslandShape.CENTER_Z) > ContinentShape.LIMIT) return true; // las arenas de los jefes
        Realm realm = ContinentShape.realmAt(x, z);
        if (realm == Realm.CONFIN || realm == Realm.MURALLA) return true;
        ContinentSite site = ContinentSite.near(x, z, 2);
        return site != null && site.kind != ContinentSite.Kind.WONDER;
    }
}
