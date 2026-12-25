package com.myhunterxh.dimension.continent;

import com.myhunterxh.dimension.ShapeNoise;
import com.myhunterxh.dimension.island.IslandShape;

/** Un trozo de terreno para enseñarlo en relieve: alturas y colores en una rejilla cuadrada. Sin clases de Minecraft. */
public final class Relief {

    /** Casillas por lado. */
    public static final int CELLS = 56;

    public final double x, z, span;
    /** Alturas en las esquinas, contadas desde el mar y en fracciones del lado. */
    private final float[] heights = new float[(CELLS + 1) * (CELLS + 1)];
    private final int[] colors = new int[CELLS * CELLS];

    public Relief(double x, double z, double span) {
        this.x = x;
        this.z = z;
        this.span = span;
        double step = span / CELLS;
        // De cerca se ve tal cual; de lejos, las montañas se exageran para que se noten.
        double lift = Math.clamp(span / 700, 1, 5) / span;
        for (int row = 0; row <= CELLS; row++) {
            for (int col = 0; col <= CELLS; col++) {
                double h = Math.max(ContinentShape.SEA, ContinentShape.height(x - span / 2 + col * step, z - span / 2 + row * step));
                heights[row * (CELLS + 1) + col] = (float) ((h - ContinentShape.SEA) * lift);
            }
        }
        for (int row = 0; row < CELLS; row++) {
            for (int col = 0; col < CELLS; col++) {
                double px = x - span / 2 + (col + 0.5) * step, pz = z - span / 2 + (row + 0.5) * step, h = ContinentShape.height(px, pz);
                Realm realm = ContinentShape.realmAt(px, pz);
                int c = realm == Realm.ISLA ? IslandShape.mapColor(px, pz, step) : ContinentShape.color(realm, px, pz, h);
                double light = Math.clamp((height(col + 1, row + 1) - height(col, row)) * CELLS * 0.35, -0.5, 0.35);
                colors[row * CELLS + col] = 0xFF000000 | (light >= 0 ? ShapeNoise.mix(c, 0xFFFFFF, light) : ShapeNoise.mix(c, 0x0A0614, -light));
            }
        }
    }

    public float height(int col, int row) { return heights[row * (CELLS + 1) + col]; }

    /** Altura en un punto cualquiera del trozo. */
    public float heightAt(double px, double pz) {
        int col = (int) Math.clamp(Math.round((px - x) / span * CELLS + CELLS / 2.0), 0, CELLS), row = (int) Math.clamp(Math.round((pz - z) / span * CELLS + CELLS / 2.0), 0, CELLS);
        return height(col, row);
    }

    public int color(int col, int row) { return colors[row * CELLS + col]; }
}
