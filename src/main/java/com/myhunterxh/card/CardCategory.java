package com.myhunterxh.card;

/**
 * Categoría de carta, usada para el filtrado/gating por zona (p.ej. en Greed Island solo se permiten
 * cartas {@link #BOSS}; en la Pórpora, todas).
 */
public enum CardCategory {
    BOSS,
    UTILITY,
    BEAST,
    COSMETIC
}
