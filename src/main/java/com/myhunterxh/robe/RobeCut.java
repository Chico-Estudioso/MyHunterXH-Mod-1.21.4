package com.myhunterxh.robe;

import java.util.Locale;

/** Cuánto se ve de la cabeza. */
public enum RobeCut {
    /** Capucha cerrada: solo los ojos. */
    EYES,
    /** Capucha abierta por delante: la cara. */
    FACE,
    /** Sin capucha: la cara y el pelo. */
    HAIR;

    public String key() { return "screen.myhunterxh.robe.cut." + name().toLowerCase(Locale.ROOT); }

    /** ¿Está abierta la capucha en ese píxel de la cara (16×16)? */
    public boolean open(int x, int y) {
        return switch (this) {
            case EYES -> x >= 2 && x < 14 && y >= 7 && y < 11;
            case FACE -> x >= 2 && x < 14 && y >= 5 && y < 16 || x >= 3 && x < 13 && y == 4;
            case HAIR -> true;
        };
    }

    public static RobeCut byName(String name) {
        for (RobeCut c : values()) if (c.name().equals(name)) return c;
        return HAIR;
    }
}
