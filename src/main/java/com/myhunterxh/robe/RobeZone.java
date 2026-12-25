package com.myhunterxh.robe;

import java.util.Locale;

/**
 * Las piezas del patrón de la túnica, tal como se pintan: desenrolladas, de lado a lado. Cada una guarda sus píxeles seguidos
 * dentro de {@link RobeDesign#pixels}. Cómo se cosen al cuerpo lo dice {@link RobePattern}.
 */
public enum RobeZone {
    /** Costado, delante, costado y espalda, de los hombros a los tobillos. */
    BODY(48, 46, new int[] {8, 24, 32}),
    RIGHT_SLEEVE(32, 22, new int[] {8, 16, 24}),
    LEFT_SLEEVE(32, 22, new int[] {8, 16, 24}),
    /** Arriba, la coronilla (sobre la cara); debajo, costado, cara, costado y nuca. */
    HOOD(64, 32, new int[] {16, 32, 48}),
    COLLAR(80, 6, new int[] {20, 40, 60});

    public final int w, h;
    /** Dónde caen las costuras: para dibujar las guías. */
    public final int[] seams;
    /** Primer píxel dentro del diseño. */
    private int start;

    RobeZone(int w, int h, int[] seams) {
        this.w = w;
        this.h = h;
        this.seams = seams;
    }

    /** Píxeles de todo el diseño. */
    public static final int TOTAL;

    static {
        int at = 0;
        for (RobeZone z : values()) {
            z.start = at;
            at += z.w * z.h;
        }
        TOTAL = at;
    }

    /** ¿Se puede pintar ahí? Los lados de la coronilla no existen. */
    public boolean has(int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h && (this != HOOD || y >= 16 || x >= 16 && x < 32);
    }

    public int at(int x, int y) { return start + y * w + x; }

    /** La otra columna del espejo: el eje es el centro de la parte de delante. */
    public int mirror(int x) {
        int axis = seams[0] + seams[1]; // las dos costuras de la cara de delante
        return Math.floorMod(axis - 1 - x, w);
    }

    /** La pieza hermana, para pintar las dos mangas a la vez; o null. */
    public RobeZone twin() { return this == RIGHT_SLEEVE ? LEFT_SLEEVE : this == LEFT_SLEEVE ? RIGHT_SLEEVE : null; }

    public String key() { return "screen.myhunterxh.robe.zone." + name().toLowerCase(Locale.ROOT); }
}
