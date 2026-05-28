package com.myhunterxh.nen;

/**
 * Los seis tipos de Nen (Hatsu). El orden de declaracion define el hexagono del Nen:
 * ENHANCER -> TRANSMUTER -> EMITTER -> CONJURER -> MANIPULATOR -> SPECIALIST -> (ENHANCER).
 * Los tipos adyacentes son mas compatibles; los opuestos, menos.
 */
public enum NenType {
    ENHANCER("enhancer", 0xFFD700, "Reforzamiento", "Fuerza +20%, Resistencia +15%"),
    TRANSMUTER("transmuter", 0x1E90FF, "Transformacion", "Velocidad de ataque +15%, altera propiedades del aura"),
    EMITTER("emitter", 0xFF2020, "Emision", "Proyectiles de aura, Alcance +25%"),
    CONJURER("conjurer", 0x32CD32, "Materializacion", "Crea items/armas de Nen, contratos de Nen"),
    MANIPULATOR("manipulator", 0x9B30FF, "Manipulacion", "Control de entidades, ralentiza enemigos"),
    SPECIALIST("specialist", 0xFF69B4, "Especializacion", "Habilidades unicas e impredecibles");

    private final String serialName;
    private final int color;
    private final String displayName;
    private final String flavor;

    NenType(String serialName, int color, String displayName, String flavor) {
        this.serialName = serialName;
        this.color = color;
        this.displayName = displayName;
        this.flavor = flavor;
    }

    /** Nombre estable para serializacion NBT (no usar ordinal()). */
    public String getSerialName() {
        return serialName;
    }

    /** Color RGB del tipo (sin alfa), usado por HUD y particulas. */
    public int getColor() {
        return color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getFlavor() {
        return flavor;
    }

    /** Clave de traduccion del tipo, p.ej. "nen.myhunterxh.type.enhancer". */
    public String getTranslationKey() {
        return "nen.myhunterxh.type." + serialName;
    }

    public static NenType byName(String name) {
        if (name == null) return ENHANCER;
        for (NenType type : values()) {
            if (type.serialName.equalsIgnoreCase(name) || type.name().equalsIgnoreCase(name)) {
                return type;
            }
        }
        return ENHANCER;
    }

    /**
     * Multiplicador de coste de aura al usar una habilidad asociada a {@code other},
     * segun la posicion en el hexagono respecto a este tipo:
     * <ul>
     *   <li>mismo tipo: 1.0</li>
     *   <li>adyacente: 0.8</li>
     *   <li>a dos pasos: 1.0</li>
     *   <li>opuesto (tres pasos): 1.5</li>
     * </ul>
     */
    public float affinityCostMultiplier(NenType other) {
        if (other == this) return 1.0F;
        int n = values().length;
        int diff = Math.floorMod(other.ordinal() - this.ordinal(), n);
        int distance = Math.min(diff, n - diff); // 1, 2 o 3
        return switch (distance) {
            case 1 -> 0.8F;
            case 3 -> 1.5F;
            default -> 1.0F;
        };
    }

    public boolean isAdjacentTo(NenType other) {
        int n = values().length;
        int diff = Math.floorMod(other.ordinal() - this.ordinal(), n);
        return diff == 1 || diff == n - 1;
    }

    public NenType opposite() {
        int n = values().length;
        return values()[(ordinal() + n / 2) % n];
    }
}
