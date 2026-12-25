package com.myhunterxh.robe;

/**
 * Cose el diseño: pasa de las piezas que se pintan a la imagen de 128×128 que envuelve el modelo ({@code client/robe/RobeModel}). Los
 * sitios de cada caja son los de Minecraft (ancho a ancho: costado, delante, costado, detrás), al doble de resolución.
 */
public final class RobePattern {

    public static final int SIZE = 128;

    /** Dónde empieza cada caja en la imagen, en píxeles. */
    public static final int TORSO_X = 0, TORSO_Y = 0, SKIRT_R_X = 48, SKIRT_R_Y = 0, SKIRT_L_X = 80, SKIRT_L_Y = 0;
    public static final int SLEEVE_R_X = 0, SLEEVE_R_Y = 32, SLEEVE_L_X = 32, SLEEVE_L_Y = 32;
    public static final int HOOD_X = 0, HOOD_Y = 64, COLLAR_X = 0, COLLAR_Y = 98;
    private static final int TORSO_H = 24, SKIRT_H = 22;

    private RobePattern() {}

    /** La imagen entera, en 0xAARRGGBB, con las pegatinas puestas. {@code art} da los píxeles de cada pegatina. */
    public static int[] sew(RobeDesign design, java.util.function.Function<Sticker, int[]> art) {
        int[][] zones = new int[RobeZone.values().length][];
        for (RobeZone z : RobeZone.values()) zones[z.ordinal()] = paint(design, z, art);
        int[] out = new int[SIZE * SIZE];
        int[] body = zones[RobeZone.BODY.ordinal()];
        int w = RobeZone.BODY.w;
        // El torso es la parte de arriba tal cual; la falda se corta por el centro de delante y de detrás, media por pierna.
        block(out, body, w, 0, 0, w, TORSO_H, TORSO_X, TORSO_Y + 8);
        // Pierna derecha: costado derecho, media delantera, (dentro) y media trasera.
        block(out, body, w, 0, TORSO_H, 16, SKIRT_H, SKIRT_R_X, SKIRT_R_Y + 8);
        block(out, body, w, 40, TORSO_H, 8, SKIRT_H, SKIRT_R_X + 24, SKIRT_R_Y + 8);
        // Pierna izquierda: (dentro), media delantera, costado izquierdo y media trasera.
        block(out, body, w, 16, TORSO_H, 24, SKIRT_H, SKIRT_L_X + 8, SKIRT_L_Y + 8);
        for (int y = 0; y < SKIRT_H; y++) {
            for (int x = 0; x < 8; x++) { // por dentro, la tela del borde en sombra
                out[(SKIRT_R_Y + 8 + y) * SIZE + SKIRT_R_X + 16 + x] = shade(body[(TORSO_H + y) * w + 15], 0.45F);
                out[(SKIRT_L_Y + 8 + y) * SIZE + SKIRT_L_X + x] = shade(body[(TORSO_H + y) * w + 16], 0.45F);
            }
        }
        lid(out, TORSO_X, TORSO_Y, 16, 8, body[8]);
        block(out, zones[RobeZone.RIGHT_SLEEVE.ordinal()], 32, 0, 0, 32, 22, SLEEVE_R_X, SLEEVE_R_Y + 8);
        block(out, zones[RobeZone.LEFT_SLEEVE.ordinal()], 32, 0, 0, 32, 22, SLEEVE_L_X, SLEEVE_L_Y + 8);
        lid(out, SLEEVE_R_X, SLEEVE_R_Y, 8, 8, zones[RobeZone.RIGHT_SLEEVE.ordinal()][8]);
        lid(out, SLEEVE_L_X, SLEEVE_L_Y, 8, 8, zones[RobeZone.LEFT_SLEEVE.ordinal()][8]);
        if (design.cut() != RobeCut.HAIR) {
            int[] hood = zones[RobeZone.HOOD.ordinal()];
            block(out, hood, 64, 16, 0, 16, 16, HOOD_X + 16, HOOD_Y);
            block(out, hood, 64, 0, 16, 64, 16, HOOD_X, HOOD_Y + 16);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) if (design.cut().open(x, y)) out[(HOOD_Y + 16 + y) * SIZE + HOOD_X + 16 + x] = 0;
            }
        }
        if (design.collar()) block(out, zones[RobeZone.COLLAR.ordinal()], 80, 0, 0, 80, 6, COLLAR_X, COLLAR_Y + 20);
        return out;
    }

    /** Una pieza como se ve en el taller: colores, un poco de sombra en los costados y las pegatinas encima. */
    public static int[] paint(RobeDesign design, RobeZone z, java.util.function.Function<Sticker, int[]> art) {
        int[] out = new int[z.w * z.h];
        for (int y = 0; y < z.h; y++) {
            for (int x = 0; x < z.w; x++) if (z.has(x, y)) out[y * z.w + x] = 0xFF000000 | RobePalette.color(design.pixels()[z.at(x, y)]);
        }
        if (z != RobeZone.BODY) return out;
        for (RobeDesign.Placed placed : design.stickers()) {
            int[] pixels = art.apply(placed.sticker());
            if (pixels == null) continue;
            for (int y = 0; y < Sticker.SIZE; y++) {
                for (int x = 0; x < Sticker.SIZE; x++) {
                    int color = pixels[y * Sticker.SIZE + x], at = placed.y() + y;
                    if (color >>> 24 > 127 && at >= 0 && at < z.h) out[at * z.w + Math.floorMod(placed.x() + x, z.w)] = 0xFF000000 | color;
                }
            }
        }
        return out;
    }

    private static void block(int[] out, int[] from, int width, int x, int y, int w, int h, int toX, int toY) {
        for (int row = 0; row < h; row++) System.arraycopy(from, (y + row) * width + x, out, (toY + row) * SIZE + toX, w);
    }

    /** La tapa y el fondo de una caja: un color liso, algo más oscuro. */
    private static void lid(int[] out, int boxX, int boxY, int w, int d, int color) {
        for (int y = 0; y < d; y++) for (int x = 0; x < w; x++) out[(boxY + y) * SIZE + boxX + d + x] = shade(color, 0.85F);
    }

    private static int shade(int argb, float k) {
        return argb & 0xFF000000 | (int) ((argb >> 16 & 255) * k) << 16 | (int) ((argb >> 8 & 255) * k) << 8 | (int) ((argb & 255) * k);
    }
}
