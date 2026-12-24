package com.myhunterxh.hunt;

/** Calidad de una pieza de caza, con las mismas letras que las cartas. Sin clases de Minecraft. */
public enum Grade {
    D(0x6ED66E), C(0x60DCE6), B(0x6082FF), A(0xE078F0), S(0xFFBE32), SS(0xFF564C);

    /** Por debajo de esta nota la pieza se pierde. */
    private static final double LOST = 0.20;

    public final int color;

    Grade(int color) { this.color = color; }

    /** Lo mejor que puede dar una presa de ese nivel, por bien que se corte. */
    public static Grade ceiling(int level) {
        if (level >= 85) return SS;
        if (level >= 65) return S;
        if (level >= 45) return A;
        if (level >= 25) return B;
        return level >= 10 ? C : D;
    }

    /** La pieza que sale con esa nota (0 a 1), o null si se ha echado a perder. */
    public Grade with(double note) {
        if (note < LOST) return null;
        int down = note >= 0.88 ? 0 : note >= 0.68 ? 1 : note >= 0.45 ? 2 : 3;
        return values()[Math.max(0, ordinal() - down)];
    }

    public boolean atLeast(Grade other) { return ordinal() >= other.ordinal(); }

    /** Por número guardado; null si no es ninguna. */
    public static Grade of(int ordinal) { return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : null; }
}
