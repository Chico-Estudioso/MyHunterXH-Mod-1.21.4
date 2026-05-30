package com.myhunterxh.nen;

import net.minecraft.util.RandomSource;

/**
 * Afinidad elemental del Transmutador (inspirada en Killua y su afinidad al rayo).
 * Al revelar su tipo, el Transmutador recibe una de estas afinidades de forma
 * aleatoria; determina el efecto de su tecnica Mau. {@link #NONE} es el valor por
 * defecto para el resto de tipos (no tienen afinidad).
 */
public enum ElementAffinity {
    NONE("none", 0xFFFFFF, "Ninguna"),
    FUEGO("fuego", 0xFF5A1E, "Fuego"),
    AGUA("agua", 0x2E8BFF, "Agua"),
    HIELO("hielo", 0x9FE8FF, "Hielo"),
    RAYO("rayo", 0xFFE24A, "Rayo"),
    TIERRA("tierra", 0x9A6B3A, "Tierra"),
    VIENTO("viento", 0xBFF7D0, "Viento"),
    VENENO("veneno", 0x8BD12E, "Veneno");

    private final String serialName;
    private final int color;
    private final String displayName;

    ElementAffinity(String serialName, int color, String displayName) {
        this.serialName = serialName;
        this.color = color;
        this.displayName = displayName;
    }

    public String getSerialName() { return serialName; }
    public int getColor() { return color; }
    public String getDisplayName() { return displayName; }
    public String getTranslationKey() { return "nen.myhunterxh.element." + serialName; }

    public static ElementAffinity byName(String name) {
        if (name == null) return NONE;
        for (ElementAffinity a : values()) {
            if (a.serialName.equalsIgnoreCase(name) || a.name().equalsIgnoreCase(name)) {
                return a;
            }
        }
        return NONE;
    }

    /** Elige una afinidad real (excluye NONE) de forma uniforme. */
    public static ElementAffinity rollReal(RandomSource random) {
        ElementAffinity[] real = { FUEGO, AGUA, HIELO, RAYO, TIERRA, VIENTO, VENENO };
        return real[random.nextInt(real.length)];
    }
}
