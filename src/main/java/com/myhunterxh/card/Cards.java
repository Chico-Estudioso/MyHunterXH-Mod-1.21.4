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

        // Cartas de bestia — invocan el porte de un animal (buffs temáticos temporales).
        reg(new CardDef("beast_ox", CardRarity.D, CardCategory.BEAST,
                p -> CardEffects.buff(p, "beast_ox",
                        eff(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 1200, 0),
                        eff(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 1200, 0))));
        reg(new CardDef("beast_wolf", CardRarity.E, CardCategory.BEAST,
                p -> CardEffects.buff(p, "beast_wolf",
                        eff(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 1800, 1),
                        eff(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 3600, 0))));
        reg(new CardDef("beast_falcon", CardRarity.E, CardCategory.BEAST,
                p -> CardEffects.buff(p, "beast_falcon",
                        eff(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 1200, 0),
                        eff(net.minecraft.world.effect.MobEffects.JUMP, 1800, 1))));
        reg(new CardDef("beast_bear", CardRarity.D, CardCategory.BEAST,
                p -> CardEffects.buff(p, "beast_bear",
                        eff(net.minecraft.world.effect.MobEffects.REGENERATION, 400, 1),
                        eff(net.minecraft.world.effect.MobEffects.ABSORPTION, 1800, 2))));
        reg(new CardDef("beast_chimera", CardRarity.C, CardCategory.BEAST,
                p -> CardEffects.buff(p, "beast_chimera",
                        eff(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 900, 1),
                        eff(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 900, 1),
                        eff(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 900, 1))));

        // Cartas cosméticas — puro espectáculo, sin ventaja jugable.
        reg(new CardDef("cosmetic_glow", CardRarity.F, CardCategory.COSMETIC,
                p -> CardEffects.buff(p, "cosmetic_glow",
                        eff(net.minecraft.world.effect.MobEffects.GLOWING, 2400, 0))));
        reg(new CardDef("cosmetic_hero", CardRarity.E, CardCategory.COSMETIC,
                p -> CardEffects.buff(p, "cosmetic_hero",
                        eff(net.minecraft.world.effect.MobEffects.HERO_OF_THE_VILLAGE, 3600, 0))));
        reg(new CardDef("cosmetic_sparkle", CardRarity.G, CardCategory.COSMETIC, CardEffects::sparkle));
        reg(new CardDef("cosmetic_radiance", CardRarity.F, CardCategory.COSMETIC, CardEffects::radiance));
    }

    /** Atajo para construir una instancia de efecto de poción para las cartas de bestia. */
    private static net.minecraft.world.effect.MobEffectInstance eff(
            net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int duration, int amplifier) {
        return new net.minecraft.world.effect.MobEffectInstance(effect, duration, amplifier);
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
