package com.myhunterxh.dimension.island;

/** El plano de la isla en píxeles: se calcula una vez y se pinta con las zonas cerradas apagadas. */
public final class IslandChart {

    public static final int SIZE = 256;
    /** Bloques que abarca de lado a lado. */
    public static final double SPAN = 2_300;

    private final int[] colors = new int[SIZE * SIZE];
    private final byte[] zones = new byte[SIZE * SIZE];

    public IslandChart() {
        double step = SPAN / SIZE;
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                double x = IslandShape.CENTER_X + (col + 0.5 - SIZE / 2.0) * step;
                double z = IslandShape.CENTER_Z + (row + 0.5 - SIZE / 2.0) * step;
                int i = row * SIZE + col;
                colors[i] = IslandShape.mapColor(x, z, step);
                zones[i] = (byte) (IslandShape.isLand(x, z) ? IslandShape.zoneAt(x, z).ordinal() : -1);
            }
        }
    }

    /** Color opaco (0xAARRGGBB) de un píxel. {@code open} lleva un bit por zona. */
    public int color(int col, int row, int open) {
        int i = row * SIZE + col;
        int c = colors[i];
        if (zones[i] >= 0 && (open >> zones[i] & 1) == 0) {
            int grey = ((c >> 16 & 0xFF) + (c >> 8 & 0xFF) + (c & 0xFF)) / 3;
            c = (grey * 2 / 5 + 14) << 16 | (grey * 2 / 5 + 10) << 8 | (grey * 2 / 5 + 24);
        }
        return 0xFF000000 | c;
    }

    /** De bloques a fracción (0 a 1) del plano. */
    public static double u(double x) {
        return (x - IslandShape.CENTER_X) / SPAN + 0.5;
    }

    public static double v(double z) {
        return (z - IslandShape.CENTER_Z) / SPAN + 0.5;
    }
}
