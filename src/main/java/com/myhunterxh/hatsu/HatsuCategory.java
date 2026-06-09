package com.myhunterxh.hatsu;

import com.myhunterxh.nen.NenType;

/**
 * Categoria de una tecnica Hatsu, usada para agrupar el loadout en paginas (como las
 * "familias" de Mine Piece). Por defecto cada tecnica cae en la categoria de su tipo de
 * Nen; {@link #EXTRA} queda reservada para habilidades que no pertenezcan a un tipo.
 */
public enum HatsuCategory {
    ENHANCER("enhancer", NenType.ENHANCER.getColor()),
    TRANSMUTER("transmuter", NenType.TRANSMUTER.getColor()),
    EMITTER("emitter", NenType.EMITTER.getColor()),
    CONJURER("conjurer", NenType.CONJURER.getColor()),
    MANIPULATOR("manipulator", NenType.MANIPULATOR.getColor()),
    SPECIALIST("specialist", NenType.SPECIALIST.getColor()),
    EXTRA("extra", 0xCFCFD6);

    private final String serialName;
    private final int color;

    HatsuCategory(String serialName, int color) {
        this.serialName = serialName;
        this.color = color;
    }

    public String getSerialName() { return serialName; }
    public int getColor() { return color; }

    public String getTranslationKey() {
        return "hatsu_category.myhunterxh." + serialName;
    }

    /** Categoria correspondiente al tipo de Nen de una tecnica. */
    public static HatsuCategory forType(NenType type) {
        if (type == null) return EXTRA;
        return switch (type) {
            case ENHANCER -> ENHANCER;
            case TRANSMUTER -> TRANSMUTER;
            case EMITTER -> EMITTER;
            case CONJURER -> CONJURER;
            case MANIPULATOR -> MANIPULATOR;
            case SPECIALIST -> SPECIALIST;
            default -> EXTRA;
        };
    }
}
