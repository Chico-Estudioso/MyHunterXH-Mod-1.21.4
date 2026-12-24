package com.myhunterxh.dimension.continent;

import com.myhunterxh.dimension.island.IslandShape;

/** Qué se construye en cada {@link ContinentSite}. Lo coloca {@code ContinentSitePiece}. */
public final class ContinentPlan {

    private ContinentPlan() {}

    /** Pincel para un lugar, recortado a una caja en coordenadas suyas. */
    public static Brush brush(int x0, int y0, int z0, Brush.Out out, int minX, int maxX, int minZ, int maxZ) {
        return new Brush(out, (x, z) -> (int) Math.ceil(ContinentShape.surface(x0 + x, z0 + z)) - 1 - y0, minX, maxX, minZ, maxZ);
    }

    public static void draw(ContinentSite site, Brush b, CampPlan.Places places) {
        switch (site.kind) {
            case GATE -> GatePlan.draw(b);
            case CAMP -> CampPlan.camp(b, places);
            case BEACON -> CampPlan.beacon(b);
            case SEAL -> CampPlan.seal(b, site.realm, site.index);
            case LAIR -> LairPlan.draw(b, site.realm);
            case WONDER -> WonderPlan.draw(b, site.realm);
            case SEALED_GATE -> GatePlan.sealed(b, Math.atan2(site.z - IslandShape.CENTER_Z, site.x - IslandShape.CENTER_X));
        }
    }
}
