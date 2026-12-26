package com.myhunterxh.nen.system;

/**
 * La vida en una sola fila de diez corazones: cada diez corazones de más son una capa de otro color encima de la anterior.
 * Aquí solo se cuenta; quien la dibuja es {@code client/hud/HeartOverlay}. La vida va en medios corazones, como en Minecraft.
 */
public final class HeartRow {

    public static final int HEARTS = 10, PER_LAYER = HEARTS * 2;

    /** El color de cada capa. La primera es el rojo de siempre; pasada la última, se vuelve a la segunda. */
    private static final int[] LAYERS = {0xFF1313, 0xFF8420, 0xFFD23C, 0x62DC4C, 0x35D8D2, 0x4A8CFF, 0x9C5CFF, 0xFF70C6};
    /** Cuánto se acerca el último corazón de una capa al color de la siguiente. */
    private static final float DRIFT = 0.55F;

    /**
     * Lo que se ve en un corazón.
     *
     * @param under la capa que asoma entera por debajo, o -1
     * @param over  la capa que lo llena por encima, o -1
     * @param half  la de encima solo lo llena a medias
     */
    public record Cell(int under, int over, boolean half) {}

    private HeartRow() {}

    /** ¿Hace falta? Con diez corazones o menos, los de siempre. */
    public static boolean needed(float maxHealth) { return maxHealth > PER_LAYER; }

    /** En qué capa está la vida: 0 los diez primeros corazones. */
    public static int layer(int health) { return health <= 0 ? 0 : (health - 1) / PER_LAYER; }

    /** El corazón {@code i} (0 a 9) con esa vida. */
    public static Cell at(int health, int i) {
        int layer = layer(health), left = health - layer * PER_LAYER - i * 2;
        return left > 0 ? new Cell(layer - 1, layer, left == 1) : new Cell(layer - 1, -1, false);
    }

    public static int color(int layer, int i) {
        return mix(stop(layer), stop(layer + 1), DRIFT * i / (HEARTS - 1));
    }

    private static int stop(int layer) { return LAYERS[layer < LAYERS.length ? layer : 1 + (layer - 1) % (LAYERS.length - 1)]; }

    public static int mix(int a, int b, float k) {
        int out = 0;
        for (int s = 16; s >= 0; s -= 8) out |= Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * k) << s;
        return out;
    }
}
