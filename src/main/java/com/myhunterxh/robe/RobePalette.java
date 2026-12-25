package com.myhunterxh.robe;

/** Los colores de la túnica. Un píxel guarda su número; el 0 es la tela sin pintar. */
public final class RobePalette {

    /** Cinco tonos, de oscuro a claro, de cada uno de los ocho colores. */
    private static final int[] COLORS = {
            0x0B0B10, 0x24242C, 0x55555F, 0x9C9CA6, 0xF2F2F2, // gris
            0x3A0A12, 0x7A1020, 0xC41E2E, 0xE85A5A, 0xF7A8A0, // rojo
            0x4A2208, 0x8A4210, 0xD9711C, 0xF2A23C, 0xF8D07A, // naranja
            0x3C3208, 0x86700E, 0xD8B41E, 0xF4DA4A, 0xFBF0A6, // amarillo
            0x0C2A12, 0x1C5A28, 0x2F9A42, 0x6CCB62, 0xB9ECA6, // verde
            0x062C36, 0x0E5F70, 0x1C9DB2, 0x54D2DC, 0xB2F2F0, // turquesa
            0x0C1440, 0x1E3488, 0x2F62D0, 0x6C9CF0, 0xB6D2FA, // azul
            0x260A3C, 0x54208A, 0x8E3CCB, 0xC07AE8, 0xEBC0F4, // morado
    };
    public static final int SHADES = 5, HUES = COLORS.length / SHADES, COUNT = COLORS.length;
    /** Lo que se ve donde no se ha pintado. */
    public static final int CLOTH = 0x17171E;

    private RobePalette() {}

    /** El color de un píxel guardado. */
    public static int color(int pixel) { return pixel <= 0 || pixel > COUNT ? CLOTH : COLORS[pixel - 1]; }

    /** El número que se guarda para el tono {@code shade} del color {@code hue}. */
    public static byte pixel(int hue, int shade) { return (byte) (hue * SHADES + shade + 1); }
}
