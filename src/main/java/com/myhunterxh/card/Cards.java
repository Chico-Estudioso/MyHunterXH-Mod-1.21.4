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

        // Cartas de utilidad (primera tanda) — efectos enchufables.
        reg(new CardDef("return", CardRarity.C, CardCategory.UTILITY, CardEffects::returnHome));
        reg(new CardDef("second_wind", CardRarity.D, CardCategory.UTILITY, CardEffects::secondWind));
        reg(new CardDef("swiftness", CardRarity.E, CardCategory.UTILITY,
                p -> CardEffects.potion(p, net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 600, 1)));
        reg(new CardDef("night_vision", CardRarity.F, CardCategory.UTILITY,
                p -> CardEffects.potion(p, net.minecraft.world.effect.MobEffects.NIGHT_VISION, 2400, 0)));
        reg(new CardDef("water_breathing", CardRarity.F, CardCategory.UTILITY,
                p -> CardEffects.potion(p, net.minecraft.world.effect.MobEffects.WATER_BREATHING, 2400, 0)));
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

    /** Item con el que se representa una carta en la GUI (su icono), o {@code null} si no hay. */
    public static net.minecraft.world.item.Item displayItem(String cardId) {
        CardDef def = byId(cardId);
        if (def == null) return null;
        if (def.category() == CardCategory.BOSS) {
            String bossId = cardId.startsWith("boss_") ? cardId.substring("boss_".length()) : cardId;
            var holder = com.myhunterxh.common.registry.ModItems.BOSS_CARDS.get(bossId);
            return holder != null ? holder.get() : null;
        }
        var holder = com.myhunterxh.common.registry.ModItems.UTILITY_CARDS.get(cardId);
        return holder != null ? holder.get() : null;
    }
}
