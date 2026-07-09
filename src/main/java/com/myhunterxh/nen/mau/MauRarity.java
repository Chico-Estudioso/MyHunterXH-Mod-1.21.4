package com.myhunterxh.nen.mau;

/**
 * Rareza de una Mau (触). Sistema <b>simple</b> (sin profundidad): común / rara / épica. Aporta un
 * color y una etiqueta para la UI de selección y, más adelante, para el filtrado del Gacha.
 */
public enum MauRarity {
    COMUN("§a", 0xFF8FE6A0, "Común"),
    RARA("§9", 0xFF66CCFF, "Rara"),
    EPICA("§5", 0xFFB07CFF, "Épica");

    private final String colorCode; // código de color de chat (§...)
    private final int color;        // color ARGB para la UI
    private final String display;   // nombre legible

    MauRarity(String colorCode, int color, String display) {
        this.colorCode = colorCode;
        this.color = color;
        this.display = display;
    }

    public String colorCode() { return colorCode; }
    public int color() { return color; }
    public String display() { return display; }
}
