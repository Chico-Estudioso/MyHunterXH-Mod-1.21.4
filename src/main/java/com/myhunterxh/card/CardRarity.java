package com.myhunterxh.card;

import net.minecraft.ChatFormatting;

/**
 * Rareza de carta (estilo Greed Island, SS→G). Define el color de la carta/marco y el peso para las
 * tiradas de gacha: a mayor {@code weight}, más común. SS es la más rara, G la más común.
 */
public enum CardRarity {
    G(ChatFormatting.DARK_GRAY, 100),
    F(ChatFormatting.GRAY, 80),
    E(ChatFormatting.WHITE, 60),
    D(ChatFormatting.GREEN, 40),
    C(ChatFormatting.AQUA, 25),
    B(ChatFormatting.BLUE, 15),
    A(ChatFormatting.LIGHT_PURPLE, 8),
    S(ChatFormatting.GOLD, 3),
    SS(ChatFormatting.RED, 1);

    private final ChatFormatting color;
    private final int weight;

    CardRarity(ChatFormatting color, int weight) {
        this.color = color;
        this.weight = weight;
    }

    /** Color con el que se muestra (nombre, tinte de marco, tooltip). */
    public ChatFormatting color() {
        return color;
    }

    /** Peso relativo en las tiradas de gacha (mayor = más probable). */
    public int weight() {
        return weight;
    }
}
