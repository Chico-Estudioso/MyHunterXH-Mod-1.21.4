package com.myhunterxh.card;

import com.myhunterxh.common.registry.ModEffects;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Todas las cartas (id → definición). Son las mismas en Greed Island y en Pórpora. Una carta nueva es una línea aquí, su
 * objeto en {@code ModItems}, su dibujo {@code card_emblem_<id>.png} y sus textos: nombre, descripción y mensaje al usarla.
 */
public final class Cards {

    private Cards() {}

    private static final Map<String, CardDef> BY_ID = new LinkedHashMap<>();

    static {
        boss("illumi", CardRarity.B);
        boss("hisoka", CardRarity.A);
        boss("razor", CardRarity.A);
        boss("pouf", CardRarity.A);
        boss("uvogin", CardRarity.S);
        boss("neferpitou", CardRarity.S);
        boss("meruem", CardRarity.SS);

        // Hechizos.
        utility("workshop", CardRarity.F, CardEffects::workshop);
        utility("magnet", CardRarity.F, CardEffects::magnet);
        utility("night_vision", CardRarity.F, p -> CardEffects.potion(p, MobEffects.NIGHT_VISION, 2400, 0));
        utility("water_breathing", CardRarity.F, p -> CardEffects.potion(p, MobEffects.WATER_BREATHING, 2400, 0));
        utility("swiftness", CardRarity.E, p -> CardEffects.potion(p, MobEffects.MOVEMENT_SPEED, 600, 1));
        utility("feast", CardRarity.E, CardEffects::feast);
        utility("sanctuary", CardRarity.E, CardEffects::sanctuary);
        utility("cleanse", CardRarity.D, CardEffects::cleanse);
        utility("ender_bag", CardRarity.D, CardEffects::enderBag);
        utility("insight", CardRarity.D, CardEffects::insight);
        utility("second_wind", CardRarity.D, CardEffects::secondWind);
        utility("return", CardRarity.C, CardEffects::returnHome);
        utility("repair", CardRarity.C, CardEffects::repair);
        utility("ward", CardRarity.C, p -> CardEffects.timed(p, "ward", ModEffects.CARD_WARD));
        utility("mirror", CardRarity.B, p -> CardEffects.timed(p, "mirror", ModEffects.CARD_MIRROR));
        utility("lesson", CardRarity.B, p -> CardEffects.timed(p, "lesson", ModEffects.CARD_LESSON));
        utility("breath", CardRarity.A, CardEffects::breath);

        // Bestias: unas te prestan su porte y otras vienen a pelear contigo.
        beast("wolf", CardRarity.E, eff(MobEffects.MOVEMENT_SPEED, 1800, 1), eff(MobEffects.NIGHT_VISION, 3600, 0));
        beast("falcon", CardRarity.E, eff(MobEffects.SLOW_FALLING, 1200, 0), eff(MobEffects.JUMP, 1800, 1));
        beast("salamander", CardRarity.E, eff(MobEffects.FIRE_RESISTANCE, 2400, 0));
        beast("ox", CardRarity.D, eff(MobEffects.DAMAGE_BOOST, 1200, 0), eff(MobEffects.DAMAGE_RESISTANCE, 1200, 0));
        beast("bear", CardRarity.D, eff(MobEffects.REGENERATION, 400, 1), eff(MobEffects.ABSORPTION, 1800, 2));
        beast("turtle", CardRarity.D, eff(MobEffects.DAMAGE_RESISTANCE, 300, 2), eff(MobEffects.MOVEMENT_SLOWDOWN, 300, 1));
        beast("chimera", CardRarity.C, eff(MobEffects.DAMAGE_BOOST, 900, 1), eff(MobEffects.MOVEMENT_SPEED, 900, 1),
                eff(MobEffects.DAMAGE_RESISTANCE, 900, 1));
        reg(new CardDef("beast_smoke", CardRarity.C, CardCategory.BEAST, CardEffects::smokeSquad));
        reg(new CardDef("beast_guardian", CardRarity.B, CardCategory.BEAST, CardEffects::guardian));
        reg(new CardDef("beast_phoenix", CardRarity.A, CardCategory.BEAST,
                p -> CardEffects.timed(p, "beast_phoenix", ModEffects.CARD_PHOENIX)));

        // De adorno: sin ventaja al jugar.
        reg(new CardDef("cosmetic_sparkle", CardRarity.G, CardCategory.COSMETIC, CardEffects::sparkle));
        reg(new CardDef("cosmetic_fireworks", CardRarity.G, CardCategory.COSMETIC, CardEffects::fireworks));
        reg(new CardDef("cosmetic_glow", CardRarity.F, CardCategory.COSMETIC,
                p -> CardEffects.buff(p, "cosmetic_glow", eff(MobEffects.GLOWING, 2400, 0).get())));
        reg(new CardDef("cosmetic_radiance", CardRarity.F, CardCategory.COSMETIC, CardEffects::radiance));
        reg(new CardDef("cosmetic_petals", CardRarity.F, CardCategory.COSMETIC,
                p -> CardEffects.timed(p, "cosmetic_petals", ModEffects.CARD_PETALS)));
        reg(new CardDef("cosmetic_hero", CardRarity.E, CardCategory.COSMETIC,
                p -> CardEffects.buff(p, "cosmetic_hero", eff(MobEffects.HERO_OF_THE_VILLAGE, 3600, 0).get())));
        reg(new CardDef("cosmetic_crown", CardRarity.D, CardCategory.COSMETIC,
                p -> CardEffects.timed(p, "cosmetic_crown", ModEffects.CARD_CROWN)));
    }

    private static void boss(String id, CardRarity rarity) {
        reg(new CardDef(bossCardId(id), rarity, CardCategory.BOSS));
    }

    private static void utility(String id, CardRarity rarity, CardEffect effect) {
        reg(new CardDef(id, rarity, CardCategory.UTILITY, effect));
    }

    private static void beast(String id, CardRarity rarity, Buff... buffs) {
        reg(new CardDef("beast_" + id, rarity, CardCategory.BEAST, p -> {
            MobEffectInstance[] all = new MobEffectInstance[buffs.length];
            for (int i = 0; i < all.length; i++) all[i] = buffs[i].get();
            return CardEffects.buff(p, "beast_" + id, all);
        }));
    }

    /** Un efecto de una carta. Se crea uno nuevo cada vez: el juego va gastando el que se le da. */
    private interface Buff { MobEffectInstance get(); }

    private static Buff eff(Holder<MobEffect> effect, int duration, int amplifier) {
        return () -> new MobEffectInstance(effect, duration, amplifier);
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

    /** Una carta al azar entre las que no son de jefe, de esa rareza o mejor. Cuanto más rara, menos sale. */
    public static CardDef random(RandomSource random, CardRarity atLeast) {
        int total = 0;
        for (CardDef c : all()) total += chance(c, atLeast);
        int pick = random.nextInt(total);
        for (CardDef c : all()) {
            pick -= chance(c, atLeast);
            if (pick < 0) return c;
        }
        throw new IllegalStateException("No hay cartas de rareza " + atLeast);
    }

    private static int chance(CardDef c, CardRarity atLeast) {
        return c.category() == CardCategory.BOSS || c.rarity().compareTo(atLeast) < 0 ? 0 : c.rarity().weight();
    }

    /** id de carta para la carta de un jefe (p.ej. "meruem" → "boss_meruem"). */
    public static String bossCardId(String bossId) {
        return "boss_" + bossId;
    }

    /** Nombre de una carta, del color de su rareza. */
    public static net.minecraft.network.chat.Component name(CardDef def) {
        net.minecraft.world.item.Item item = displayItem(def.id());
        return (item == null ? net.minecraft.network.chat.Component.literal(def.id())
                : net.minecraft.network.chat.Component.translatable(item.getDescriptionId())).withStyle(def.rarity().color());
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
