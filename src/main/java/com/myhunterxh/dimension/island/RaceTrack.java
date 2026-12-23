package com.myhunterxh.dimension.island;

/** Recorrido de la carrera de la Pradera: una vuelta que sale del arco y vuelve a él. Sin clases de Minecraft. */
public final class RaceTrack {

    public static final int POINTS = 8;
    private static final double RADIUS = 55;

    private RaceTrack() {}

    /** Punto {@code i} (de 0 a {@link #POINTS} - 1) como {x, y, z}; el último es la meta. */
    public static double[] point(int i) {
        IslandSite start = IslandSite.CARRERA;
        double angle = Math.PI / 2 + (i + 1) * 2 * Math.PI / POINTS;
        double x = start.x + 0.5 + Math.cos(angle) * RADIUS;
        double z = start.z + 0.5 + (Math.sin(angle) - 1) * RADIUS;
        return new double[]{x, Math.max(IslandShape.SEA, Math.ceil(IslandShape.height(x, z))), z};
    }
}
