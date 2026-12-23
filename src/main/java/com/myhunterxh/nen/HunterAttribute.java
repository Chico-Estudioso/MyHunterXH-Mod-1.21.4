package com.myhunterxh.nen;

/**
 * Los seis atributos del Cazador. El orden es el del hexágono de la Tarjeta, en sentido horario desde arriba.
 * Cada uno va de 0 a 100: lo entrenado (haciendo cosas) más los puntos que reparte el jugador. Las reglas y los
 * efectos están en {@link com.myhunterxh.nen.system.HunterAttributes}.
 */
public enum HunterAttribute {
    FUERZA("fuerza", 0xE0563C),
    RESISTENCIA("resistencia", 0xD9A441),
    AGILIDAD("agilidad", 0x5FC8FF),
    AURA("aura", 0xB07CFF),
    CONTROL("control", 0x78DC8C),
    PERCEPCION("percepcion", 0xFF9AD5);

    private static final HunterAttribute[] VALUES = values();
    public static final int COUNT = VALUES.length;

    private final String serialName;
    private final int color;

    HunterAttribute(String serialName, int color) {
        this.serialName = serialName;
        this.color = color;
    }

    public String getSerialName() { return serialName; }
    public int getColor() { return color; }

    /** Nombre visible. */
    public String key() { return "attribute.myhunterxh." + serialName; }
    /** Cómo se entrena, en imperativo: también es el consejo que da la comparación. */
    public String trainKey() { return key() + ".train"; }
    /** Qué mejora ahora mismo (recibe los porcentajes ya calculados). */
    public String effectKey() { return key() + ".effect"; }
    /** Mini bonificación del tramo 1, 2 o 3. */
    public String bonusKey(int tier) { return key() + ".bonus" + tier; }

    public static HunterAttribute byIndex(int i) {
        return i >= 0 && i < VALUES.length ? VALUES[i] : null;
    }

    public static HunterAttribute byName(String name) {
        for (HunterAttribute a : VALUES) {
            if (a.serialName.equals(name)) return a;
        }
        return null;
    }
}
