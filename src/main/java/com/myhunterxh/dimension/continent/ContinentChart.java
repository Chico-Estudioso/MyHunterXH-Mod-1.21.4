package com.myhunterxh.dimension.continent;

import com.myhunterxh.dimension.ShapeNoise;
import com.myhunterxh.dimension.island.IslandShape;

import java.util.function.DoubleBinaryOperator;
import java.util.stream.IntStream;

/**
 * El mapa del Continente en píxeles, dos veces: como es, y como lo dibujó quien nunca llegó. Lo descubierto se ve en color y el resto,
 * a tinta sobre papel viejo. Se calcula una vez, sin clases de Minecraft.
 */
public final class ContinentChart {

    public static final int SIZE = 1024;
    /** Bloques que abarca de lado a lado. */
    public static final double SPAN = 19_600;
    private static final double STEP = SPAN / SIZE;

    private static final int LAND = 0xDCCBA2, WATER = 0xC3B794, INK = 0x4A3826, FAINT = 0x9A8560, BEYOND = 0x8E8266;

    private final int[] real = new int[SIZE * SIZE];
    private final int[] paper = new int[SIZE * SIZE];

    public ContinentChart() {
        int n = SIZE + 2;
        float[] height = new float[n * n];
        byte[] realm = new byte[n * n];
        Realm[] all = Realm.values();
        IntStream.range(0, n).parallel().forEach(row -> {
            for (int col = 0; col < n; col++) {
                double x = x(col - 1), z = z(row - 1);
                height[row * n + col] = (float) ContinentShape.height(x, z);
                realm[row * n + col] = (byte) ContinentShape.realmAt(x, z).ordinal();
            }
        });
        IntStream.range(0, SIZE).parallel().forEach(row -> {
            for (int col = 0; col < SIZE; col++) {
                int at = (row + 1) * n + col + 1;
                double x = x(col), z = z(row), h = height[at];
                Realm here = all[realm[at]];
                boolean dry = h > ContinentShape.SEA;
                int c = here == Realm.ISLA ? IslandShape.mapColor(x, z, STEP) : ContinentShape.color(here, x, z, h);
                if (here != Realm.ISLA && dry) {
                    double light = Math.clamp((h - height[at - n - 1]) / STEP * 0.55, -0.55, 0.4);
                    c = light >= 0 ? ShapeNoise.mix(c, 0xFFFFFF, light) : ShapeNoise.mix(c, 0x0A0614, -light);
                }
                real[row * SIZE + col] = c;
                paper[row * SIZE + col] = paper(col, row, here, dry, h, height, realm, at, n);
            }
        });
    }

    /** A tinta: la costa, las fronteras a trazos y poco más. */
    private static int paper(int col, int row, Realm here, boolean dry, double h, float[] height, byte[] realm, int at, int n) {
        double stain = ShapeNoise.fbm(col / 90.0, row / 90.0, 3, 77) * 0.16;
        if (here == Realm.BORDE) return ShapeNoise.mix(BEYOND, INK, 0.15 + stain);
        int base = dry ? LAND : WATER;
        if (here.belt == Realm.Belt.OUTER) base = ShapeNoise.mix(base, BEYOND, 0.45);
        base = ShapeNoise.mix(base, INK, Math.max(0, stain));
        boolean coast = false, border = false;
        for (int side : new int[]{1, -1, n, -n}) {
            coast |= dry != height[at + side] > ContinentShape.SEA;
            border |= realm[at] != realm[at + side];
        }
        if (coast && dry) return ShapeNoise.mix(base, INK, 0.8);
        if (border && dry && (col + row) % 7 < 4) return ShapeNoise.mix(base, INK, 0.6);
        // Las sierras, con rayas cortas; el mar, con olas sueltas.
        if (dry && h > 118 && (col - row & 3) == 0 && height[at - 1] < h) return ShapeNoise.mix(base, INK, Math.min(0.4, (h - 118) / 160));
        if (!dry && row % 9 == 0 && ShapeNoise.noise(col / 7.0, row, 31) > 0.62) return ShapeNoise.mix(base, FAINT, 0.55);
        return base;
    }

    private static double x(int col) { return IslandShape.CENTER_X + (col + 0.5 - SIZE / 2.0) * STEP; }
    private static double z(int row) { return IslandShape.CENTER_Z + (row + 0.5 - SIZE / 2.0) * STEP; }

    /**
     * Color opaco (0xAARRGGBB) de un píxel.
     *
     * @param known cuánto se conoce de un punto del mundo, de 0 (nada) a 1
     */
    public int color(int col, int row, DoubleBinaryOperator known) {
        int i = row * SIZE + col;
        double x = x(col), z = z(row), k = known.applyAsDouble(x, z);
        // El borde de lo conocido no es una raya: la tinta se corre.
        if (k > 0 && k < 1) k = Math.clamp((k - 0.5 + (ShapeNoise.fbm(col / 14.0, row / 14.0, 2, 5) - 0.5) * 0.7) * 2.4 + 0.5, 0, 1);
        return 0xFF000000 | (k <= 0 ? paper[i] : k >= 1 ? real[i] : ShapeNoise.mix(paper[i], real[i], k));
    }

    /** De bloques a píxeles del mapa. */
    public static double u(double x) { return (x - IslandShape.CENTER_X) / STEP + SIZE / 2.0; }
    public static double v(double z) { return (z - IslandShape.CENTER_Z) / STEP + SIZE / 2.0; }
}
