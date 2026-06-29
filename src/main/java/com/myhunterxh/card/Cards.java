package com.myhunterxh.card;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registro central de cartas (id → definición). Por ahora contiene las cartas de jefe; las de
 * utilidad, bestia y cosméticas se irán añadiendo aquí con sus efectos cuando se monte el Libro.
 */
public final class Cards {

    private Cards() {}

    private static final Map<String, CardDef> BY_ID = new LinkedHashMap<>();

    static {
        reg(new CardDef("boss_illumi", CardRarity.B, CardCategory.BOSS));
        reg(new CardDef("boss_hisoka", CardRarity.A, CardCategory.BOSS));
        reg(new CardDef("boss_razor", CardRarity.A, CardCategory.BOSS));
        reg(new CardDef("boss_pouf", CardRarity.A, CardCategory.BOSS));
        reg(new CardDef("boss_uvogin", CardRarity.S, CardCategory.BOSS));
        reg(new CardDef("boss_neferpitou", CardRarity.S, CardCategory.BOSS));
        reg(new CardDef("boss_meruem", CardRarity.SS, CardCategory.BOSS));
    }

    private static void reg(CardDef def) {
        BY_ID.put(def.id(), def);
    }

    public static CardDef byId(String id) {
        return BY_ID.get(id);
    }

    public static Collection<CardDef> all() {
        return BY_ID.values();
    }

    /** id de carta para la carta de un jefe (p.ej. "meruem" → "boss_meruem"). */
    public static String bossCardId(String bossId) {
        return "boss_" + bossId;
    }
}
