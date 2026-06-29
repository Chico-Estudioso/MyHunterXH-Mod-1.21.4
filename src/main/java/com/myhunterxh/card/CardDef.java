package com.myhunterxh.card;

/**
 * Definición de una carta del Libro: su id estable, rareza, categoría y (opcionalmente) el efecto
 * que ejecuta al usarla. Las cartas de jefe no llevan efecto aquí (lo gestiona su item físico con la
 * lógica de progresión); las de utilidad sí lo llevarán cuando se monte el Libro.
 *
 * @param id       id estable (clave en el registro y en las traducciones)
 * @param rarity   rareza (color + peso de gacha)
 * @param category categoría (para gating por zona)
 * @param effect   efecto al usarla, o {@code null} si lo gestiona otro sistema
 */
public record CardDef(String id, CardRarity rarity, CardCategory category, CardEffect effect) {

    public CardDef(String id, CardRarity rarity, CardCategory category) {
        this(id, rarity, category, null);
    }
}
