package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.items.HunterCard;
import com.myhunterxh.items.JennyItem;
import com.myhunterxh.items.NenBook;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.items.SilverCupLeafItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** Registro de items del mod y de la pestania creativa. */
public final class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(MyHunterXH.MOD_ID);

    /** Las armaduras de caza: de aquí salen su aspecto, su sonido y con qué se reparan. */
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, MyHunterXH.MOD_ID);

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MyHunterXH.MOD_ID);

    public static final DeferredHolder<Item, SilverCupLeafItem> SILVER_CUP_LEAF =
            ITEMS.registerItem("silver_cup_leaf", SilverCupLeafItem::new,
                    new Item.Properties().stacksTo(1));

    public static final DeferredHolder<Item, HunterCard> HUNTER_CARD =
            ITEMS.registerItem("hunter_card", HunterCard::new,
                    new Item.Properties().stacksTo(1));

    public static final DeferredHolder<Item, NenBook> NEN_BOOK =
            ITEMS.registerItem("nen_book", NenBook::new,
                    new Item.Properties().stacksTo(1));

    /** El Libro de cartas: clic derecho abre la interfaz de la colección. */
    public static final DeferredHolder<Item, com.myhunterxh.items.CardBookItem> CARD_BOOK =
            ITEMS.registerItem("card_book", com.myhunterxh.items.CardBookItem::new,
                    new Item.Properties().stacksTo(1)
                            .rarity(net.minecraft.world.item.Rarity.EPIC));

    /** Carta en blanco: base crafteable que, con un catalizador, se convierte en la carta de un jefe. */
    public static final DeferredHolder<Item, com.myhunterxh.items.BossCardItem> BOSS_CARD =
            ITEMS.registerItem("boss_card", props -> new com.myhunterxh.items.BossCardItem("", props),
                    new Item.Properties().stacksTo(16)
                            .rarity(net.minecraft.world.item.Rarity.UNCOMMON));

    /** Cartas de jefe (id del jefe → item): retan a ese jefe en Greed Island. */
    public static final java.util.Map<String, DeferredHolder<Item, com.myhunterxh.items.BossCardItem>> BOSS_CARDS =
            new java.util.LinkedHashMap<>();

    private static DeferredHolder<Item, com.myhunterxh.items.BossCardItem> registerBossCard(String bossId) {
        DeferredHolder<Item, com.myhunterxh.items.BossCardItem> holder = ITEMS.registerItem(
                "boss_card_" + bossId,
                props -> new com.myhunterxh.items.BossCardItem(bossId, props),
                new Item.Properties().stacksTo(16)
                        .rarity(net.minecraft.world.item.Rarity.EPIC));
        BOSS_CARDS.put(bossId, holder);
        return holder;
    }

    public static final DeferredHolder<Item, com.myhunterxh.items.BossCardItem> BOSS_CARD_ILLUMI = registerBossCard("illumi");
    public static final DeferredHolder<Item, com.myhunterxh.items.BossCardItem> BOSS_CARD_HISOKA = registerBossCard("hisoka");
    public static final DeferredHolder<Item, com.myhunterxh.items.BossCardItem> BOSS_CARD_RAZOR = registerBossCard("razor");
    public static final DeferredHolder<Item, com.myhunterxh.items.BossCardItem> BOSS_CARD_POUF = registerBossCard("pouf");
    public static final DeferredHolder<Item, com.myhunterxh.items.BossCardItem> BOSS_CARD_UVOGIN = registerBossCard("uvogin");
    public static final DeferredHolder<Item, com.myhunterxh.items.BossCardItem> BOSS_CARD_NEFERPITOU = registerBossCard("neferpitou");
    public static final DeferredHolder<Item, com.myhunterxh.items.BossCardItem> BOSS_CARD_MERUEM = registerBossCard("meruem");

    /** Cartas de utilidad (cardId → item): se depositan en el Libro y se usan desde la GUI. */
    public static final java.util.Map<String, DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem>> UTILITY_CARDS =
            new java.util.LinkedHashMap<>();

    private static DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> registerUtilityCard(String cardId) {
        DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> holder = ITEMS.registerItem(
                "card_" + cardId,
                props -> new com.myhunterxh.items.UtilityCardItem(cardId, props),
                new Item.Properties().stacksTo(64)
                        .rarity(net.minecraft.world.item.Rarity.RARE));
        UTILITY_CARDS.put(cardId, holder);
        return holder;
    }

    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_RETURN = registerUtilityCard("return");
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_SECOND_WIND = registerUtilityCard("second_wind");
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_SWIFTNESS = registerUtilityCard("swiftness");
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_NIGHT_VISION = registerUtilityCard("night_vision");
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_WATER_BREATHING = registerUtilityCard("water_breathing");

    static {
        for (String id : new String[] {"workshop", "magnet", "feast", "sanctuary", "cleanse", "ender_bag", "insight", "repair", "ward",
                "mirror", "lesson", "breath", "beast_salamander", "beast_turtle", "beast_smoke", "beast_guardian", "beast_phoenix",
                "cosmetic_fireworks", "cosmetic_petals", "cosmetic_crown"}) registerUtilityCard(id);
    }

    // Cartas de bestia y cosméticas (usan el mismo ítem genérico; su categoría la define su CardDef).
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_BEAST_OX = registerUtilityCard("beast_ox");
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_BEAST_WOLF = registerUtilityCard("beast_wolf");
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_BEAST_FALCON = registerUtilityCard("beast_falcon");
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_BEAST_BEAR = registerUtilityCard("beast_bear");
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_BEAST_CHIMERA = registerUtilityCard("beast_chimera");
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_COSMETIC_GLOW = registerUtilityCard("cosmetic_glow");
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_COSMETIC_HERO = registerUtilityCard("cosmetic_hero");
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_COSMETIC_SPARKLE = registerUtilityCard("cosmetic_sparkle");
    public static final DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> CARD_COSMETIC_RADIANCE = registerUtilityCard("cosmetic_radiance");

    public static final DeferredHolder<Item, com.myhunterxh.items.PorporaKeyItem> PORPORA_KEY =
            ITEMS.registerItem("porpora_key", com.myhunterxh.items.PorporaKeyItem::new,
                    new Item.Properties().stacksTo(1)
                            .rarity(net.minecraft.world.item.Rarity.EPIC));

    /** Ojo de Aura: el talismán del arco 2. Abre los nodos un rato y luego pasa factura. */
    public static final DeferredHolder<Item, com.myhunterxh.items.AuraEyeItem> OJO_DE_AURA =
            ITEMS.registerItem("ojo_de_aura", com.myhunterxh.items.AuraEyeItem::new,
                    new Item.Properties().stacksTo(1).fireResistant()
                            .rarity(net.minecraft.world.item.Rarity.EPIC));

    /** La semilla del tercer acto, el fruto de su árbol y el mapa del Continente. */
    public static final DeferredHolder<Item, com.myhunterxh.items.BreathSeedItem> BREATH_SEED =
            ITEMS.registerItem("breath_seed", com.myhunterxh.items.BreathSeedItem::new,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC));
    public static final DeferredHolder<Item, com.myhunterxh.items.BreathFruitItem> BREATH_FRUIT =
            ITEMS.registerItem("breath_fruit", com.myhunterxh.items.BreathFruitItem::new,
                    new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.RARE)
                            .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).alwaysEdible().build()));
    public static final DeferredHolder<Item, com.myhunterxh.items.ContinentMapItem> CONTINENT_MAP =
            ITEMS.registerItem("continent_map", com.myhunterxh.items.ContinentMapItem::new,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC));
    public static final DeferredHolder<Item, com.myhunterxh.items.KnottedCordItem> KNOTTED_CORD =
            ITEMS.registerItem("knotted_cord", com.myhunterxh.items.KnottedCordItem::new,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC));
    public static final DeferredHolder<Item, com.myhunterxh.items.NamelessCompassItem> NAMELESS_COMPASS =
            ITEMS.registerItem("nameless_compass", com.myhunterxh.items.NamelessCompassItem::new,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC));

    /** Reliquias únicas de jefe (id del jefe → item), reparto de loot en la Pórpora. */
    public static final java.util.Map<String, DeferredHolder<Item, com.myhunterxh.items.RelicItem>> RELICS =
            new java.util.LinkedHashMap<>();

    private static DeferredHolder<Item, com.myhunterxh.items.RelicItem> registerRelic(String bossId) {
        DeferredHolder<Item, com.myhunterxh.items.RelicItem> holder = ITEMS.registerItem(
                "relic_" + bossId,
                props -> new com.myhunterxh.items.RelicItem(bossId, props),
                new Item.Properties().stacksTo(1).fireResistant()
                        .rarity(net.minecraft.world.item.Rarity.EPIC));
        RELICS.put(bossId, holder);
        return holder;
    }

    public static final DeferredHolder<Item, com.myhunterxh.items.RelicItem> RELIC_ILLUMI = registerRelic("illumi");
    public static final DeferredHolder<Item, com.myhunterxh.items.RelicItem> RELIC_HISOKA = registerRelic("hisoka");
    public static final DeferredHolder<Item, com.myhunterxh.items.RelicItem> RELIC_RAZOR = registerRelic("razor");
    public static final DeferredHolder<Item, com.myhunterxh.items.RelicItem> RELIC_POUF = registerRelic("pouf");
    public static final DeferredHolder<Item, com.myhunterxh.items.RelicItem> RELIC_UVOGIN = registerRelic("uvogin");
    public static final DeferredHolder<Item, com.myhunterxh.items.RelicItem> RELIC_NEFERPITOU = registerRelic("neferpitou");
    public static final DeferredHolder<Item, com.myhunterxh.items.RelicItem> RELIC_MERUEM = registerRelic("meruem");

    public static final DeferredHolder<Item, NenImbuedItem> NEN_IMBUED_TOKEN =
            ITEMS.registerItem("nen_imbued_token", NenImbuedItem::new,
                    new Item.Properties());

    public static final DeferredHolder<Item, Item> SILVA_CARD =
            ITEMS.registerItem("silva_card", p -> new com.myhunterxh.items.DescribedItem(
                    () -> net.minecraft.network.chat.Component.translatable("item.myhunterxh.silva_card.desc"), p), new Item.Properties().stacksTo(16));

    /** Pistola de Nen conjurada por la Mau del Conjurador (5 balas, se disipa al vaciarse). */
    public static final DeferredHolder<Item, com.myhunterxh.items.ConjuredNenPistolItem> NEN_PISTOL =
            ITEMS.registerItem("nen_pistol",
                    com.myhunterxh.items.ConjuredNenPistolItem::new,
                    new Item.Properties().stacksTo(1));

    /** Moneda del mundo HxH. Se obtiene completando misiones y se gasta en NPCs. */
    public static final DeferredHolder<Item, JennyItem> JENNY =
            ITEMS.registerItem("jenny", JennyItem::new, new Item.Properties().stacksTo(64));

    /** Ordenador de Cazador: abre la GUI de contratos categorizados. */
    public static final DeferredHolder<Item, com.myhunterxh.items.HunterComputerItem> HUNTER_COMPUTER =
            ITEMS.registerItem("hunter_computer",
                    com.myhunterxh.items.HunterComputerItem::new,
                    new Item.Properties().stacksTo(1));

    /** Teléfono de Cazador (Fase 10.4): contactos, GPS, contratos y tarjeta digital. */
    public static final DeferredHolder<Item, com.myhunterxh.items.HunterPhoneItem> HUNTER_PHONE =
            ITEMS.registerItem("hunter_phone",
                    com.myhunterxh.items.HunterPhoneItem::new,
                    new Item.Properties().stacksTo(1));

    /** Perfil de Cazador: abre la creacion de personaje (test, clan, resumen). */
    public static final DeferredHolder<Item, com.myhunterxh.items.HunterProfileItem> HUNTER_PROFILE =
            ITEMS.registerItem("hunter_profile",
                    com.myhunterxh.items.HunterProfileItem::new,
                    new Item.Properties().stacksTo(1));

    // --- Lote de items tematicos (coleccionables/decorativos del mundo HxH) ---
    public static final DeferredHolder<Item, Item> STAR_FRAGMENT =
            ITEMS.registerItem("star_fragment", Item::new, new Item.Properties().stacksTo(64));
    public static final DeferredHolder<Item, Item> AURA_GEM =
            ITEMS.registerItem("aura_gem", Item::new, new Item.Properties().stacksTo(64));
    public static final DeferredHolder<Item, Item> NEN_BANDAGES =
            ITEMS.registerItem("nen_bandages", Item::new, new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> CONJURE_BLUEPRINT =
            ITEMS.registerItem("conjure_blueprint", Item::new, new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> HUNTER_LICENSE_GOLD =
            ITEMS.registerItem("hunter_license_gold", Item::new, new Item.Properties().stacksTo(1));
    public static final DeferredHolder<Item, com.myhunterxh.items.AuraVialItem> AURA_VIAL =
            ITEMS.registerItem("aura_vial", com.myhunterxh.items.AuraVialItem::new, new Item.Properties().stacksTo(16));
    /** Vial de cristal vacío: se carga de aura con Ren para volverse un vial de aura de un tipo. */
    public static final DeferredHolder<Item, Item> CRYSTAL_VIAL =
            ITEMS.registerItem("crystal_vial", Item::new, new Item.Properties().stacksTo(16));
    /** Vial de sangre de un mob, obtenido con la app de Shu "Sangre mortal" (azada). */
    public static final DeferredHolder<Item, com.myhunterxh.items.BloodVialItem> BLOOD_VIAL =
            ITEMS.registerItem("blood_vial", com.myhunterxh.items.BloodVialItem::new, new Item.Properties().stacksTo(16));
    // --- Cadena OreRuti (cultivo de menas, app de Shu de la azada) ---
    public static final DeferredHolder<Item, com.myhunterxh.items.OreProductItem> ORE_SEED =
            ITEMS.registerItem("ore_seed", com.myhunterxh.items.OreProductItem::new, new Item.Properties());
    public static final DeferredHolder<Item, com.myhunterxh.items.OreProductItem> SEED_ESSENCE =
            ITEMS.registerItem("seed_essence", com.myhunterxh.items.OreProductItem::new, new Item.Properties());
    public static final DeferredHolder<Item, com.myhunterxh.items.OreProductItem> PLANTING_SEED =
            ITEMS.registerItem("planting_seed", com.myhunterxh.items.OreProductItem::new, new Item.Properties());
    public static final DeferredHolder<Item, com.myhunterxh.items.OreProductItem> ORE_FRAGMENT =
            ITEMS.registerItem("ore_fragment", com.myhunterxh.items.OreProductItem::new, new Item.Properties());
    /** Emblema de Shu de una categoría (maestría); materia para los Sellos permanentes. */
    public static final DeferredHolder<Item, com.myhunterxh.items.ShuEmblemItem> SHU_EMBLEM =
            ITEMS.registerItem("shu_emblem", com.myhunterxh.items.ShuEmblemItem::new, new Item.Properties().stacksTo(16));
    /** Sello de Shu: impregna permanentemente un arma/herramienta (el Shu no expira). */
    public static final DeferredHolder<Item, com.myhunterxh.items.ShuSealItem> SHU_SEAL =
            ITEMS.registerItem("shu_seal", com.myhunterxh.items.ShuSealItem::new, new Item.Properties().stacksTo(16));
    /** Vial de Aura Máxima: consumible de alquimia que sube tu aura máxima hasta un tope. */
    public static final DeferredHolder<Item, com.myhunterxh.items.AuraMaxVialItem> AURA_MAX_VIAL =
            ITEMS.registerItem("aura_max_vial", com.myhunterxh.items.AuraMaxVialItem::new,
                    new Item.Properties().stacksTo(16));
    /** Manzana de Nen: acelera la recarga de aura durante un tiempo (con enfriamiento). */
    public static final DeferredHolder<Item, com.myhunterxh.items.AuraAppleItem> NEN_APPLE =
            ITEMS.registerItem("nen_apple", com.myhunterxh.items.AuraAppleItem::new,
                    new Item.Properties().stacksTo(16));

    // ── Items nuevos de mercaderes (Ciencia Quimera): placeholder negro/rosa ──
    public static final DeferredHolder<Item, Item> BASE_RICE =
            ITEMS.registerItem("base_rice", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("quimera.myhunterxh.basic", com.myhunterxh.quimera.Prep.ARROZ.label()), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> AURA_WHEAT =
            ITEMS.registerItem("aura_wheat", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("quimera.myhunterxh.basic", com.myhunterxh.quimera.Prep.PAN.label()), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> LIGHT_FATE_THREAD =
            ITEMS.registerItem("light_fate_thread", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("hunt.myhunterxh.trophy"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> FIRE_ROACH_LEG =
            ITEMS.registerItem("fire_roach_leg", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("hunt.myhunterxh.trophy"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> JASMINE_CRYSTAL =
            ITEMS.registerItem("jasmine_crystal", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("quimera.myhunterxh.basic", com.myhunterxh.quimera.Prep.TE.label()), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> SILVERWHITE_HIDE =
            ITEMS.registerItem("silverwhite_hide", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("hunt.myhunterxh.trophy"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> SILVER_DISC =
            ITEMS.registerItem("silver_disc", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("quimera.myhunterxh.basic", com.myhunterxh.quimera.Prep.LENTE.label()), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> QUETELIN_CUBE =
            ITEMS.registerItem("quetelin_cube", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("quimera.myhunterxh.basic", com.myhunterxh.quimera.Prep.GOMINOLA.label()), p), new Item.Properties());
    public static final DeferredHolder<Item, com.myhunterxh.items.RobeItem> HUNTER_ROBE =
            ITEMS.registerItem("hunter_robe", com.myhunterxh.items.RobeItem::new, new Item.Properties().stacksTo(1));
    /** El Cebo que enseña a hacer Mauro. */
    public static final DeferredHolder<Item, com.myhunterxh.items.BaitItem> BEAST_BAIT =
            ITEMS.registerItem("beast_bait", com.myhunterxh.items.BaitItem::new, new Item.Properties());

    public static final DeferredHolder<Item, com.myhunterxh.items.BasicsChestItem> BASICS_CHEST =
            ITEMS.registerItem("basics_chest", com.myhunterxh.items.BasicsChestItem::new,
                    new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> LIGAMENT_SILK_ENHANCER =
            ITEMS.registerItem("ligament_silk_enhancer", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.silkText(com.myhunterxh.nen.NenType.ENHANCER), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> LIGAMENT_SILK_TRANSMUTER =
            ITEMS.registerItem("ligament_silk_transmuter", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.silkText(com.myhunterxh.nen.NenType.TRANSMUTER), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> LIGAMENT_SILK_EMITTER =
            ITEMS.registerItem("ligament_silk_emitter", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.silkText(com.myhunterxh.nen.NenType.EMITTER), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> LIGAMENT_SILK_CONJURER =
            ITEMS.registerItem("ligament_silk_conjurer", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.silkText(com.myhunterxh.nen.NenType.CONJURER), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> LIGAMENT_SILK_MANIPULATOR =
            ITEMS.registerItem("ligament_silk_manipulator", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.silkText(com.myhunterxh.nen.NenType.MANIPULATOR), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> LIGAMENT_SILK_SPECIALIST =
            ITEMS.registerItem("ligament_silk_specialist", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.silkText(com.myhunterxh.nen.NenType.SPECIALIST), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> NIGHT_FRAGMENT =
            ITEMS.registerItem("night_fragment", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("hunt.myhunterxh.trophy"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> CRAWLING_WORM_TOOTH =
            ITEMS.registerItem("crawling_worm_tooth", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("hunt.myhunterxh.trophy"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> STALKER_JAW =
            ITEMS.registerItem("stalker_jaw", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("hunt.myhunterxh.trophy"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> WHITE_TIGER_CLAWS =
            ITEMS.registerItem("white_tiger_claws", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("hunt.myhunterxh.trophy"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> CALAMITY_BREATH_AI =
            ITEMS.registerItem("calamity_breath_ai", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.breathText("ai"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> CALAMITY_BREATH_ZOBAE =
            ITEMS.registerItem("calamity_breath_zobae", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.breathText("zobae"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> CALAMITY_BREATH_PAP =
            ITEMS.registerItem("calamity_breath_pap", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.breathText("pap"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> CALAMITY_BREATH_BRION =
            ITEMS.registerItem("calamity_breath_brion", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.breathText("brion"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> CALAMITY_BREATH_HELLBELL =
            ITEMS.registerItem("calamity_breath_hellbell", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.breathText("hellbell"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> CALAMITY_BREATH_TIZNE =
            ITEMS.registerItem("calamity_breath_tizne", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.breathText("tizne"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> CALAMITY_BREATH_NUMA =
            ITEMS.registerItem("calamity_breath_numa", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.breathText("numa"), p), new Item.Properties());
    public static final DeferredHolder<Item, Item> CALAMITY_BREATH_NANA =
            ITEMS.registerItem("calamity_breath_nana", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.breathText("nana"), p), new Item.Properties());

    // ── 18 estatuas de esencia (tipo x rango) ──
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_ENHANCER =
            ITEMS.registerItem("essence_statue_enhancer", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.ENHANCER, com.myhunterxh.hatsu.MentorRank.PRINCIPIANTE), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_ENHANCER_ADVANCED =
            ITEMS.registerItem("essence_statue_enhancer_advanced", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.ENHANCER, com.myhunterxh.hatsu.MentorRank.AVANZADO), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_ENHANCER_MASTER =
            ITEMS.registerItem("essence_statue_enhancer_master", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.ENHANCER, com.myhunterxh.hatsu.MentorRank.MAESTRO), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_TRANSMUTER =
            ITEMS.registerItem("essence_statue_transmuter", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.TRANSMUTER, com.myhunterxh.hatsu.MentorRank.PRINCIPIANTE), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_TRANSMUTER_ADVANCED =
            ITEMS.registerItem("essence_statue_transmuter_advanced", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.TRANSMUTER, com.myhunterxh.hatsu.MentorRank.AVANZADO), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_TRANSMUTER_MASTER =
            ITEMS.registerItem("essence_statue_transmuter_master", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.TRANSMUTER, com.myhunterxh.hatsu.MentorRank.MAESTRO), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_EMITTER =
            ITEMS.registerItem("essence_statue_emitter", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.EMITTER, com.myhunterxh.hatsu.MentorRank.PRINCIPIANTE), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_EMITTER_ADVANCED =
            ITEMS.registerItem("essence_statue_emitter_advanced", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.EMITTER, com.myhunterxh.hatsu.MentorRank.AVANZADO), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_EMITTER_MASTER =
            ITEMS.registerItem("essence_statue_emitter_master", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.EMITTER, com.myhunterxh.hatsu.MentorRank.MAESTRO), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_CONJURER =
            ITEMS.registerItem("essence_statue_conjurer", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.CONJURER, com.myhunterxh.hatsu.MentorRank.PRINCIPIANTE), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_CONJURER_ADVANCED =
            ITEMS.registerItem("essence_statue_conjurer_advanced", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.CONJURER, com.myhunterxh.hatsu.MentorRank.AVANZADO), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_CONJURER_MASTER =
            ITEMS.registerItem("essence_statue_conjurer_master", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.CONJURER, com.myhunterxh.hatsu.MentorRank.MAESTRO), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_MANIPULATOR =
            ITEMS.registerItem("essence_statue_manipulator", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.MANIPULATOR, com.myhunterxh.hatsu.MentorRank.PRINCIPIANTE), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_MANIPULATOR_ADVANCED =
            ITEMS.registerItem("essence_statue_manipulator_advanced", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.MANIPULATOR, com.myhunterxh.hatsu.MentorRank.AVANZADO), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_MANIPULATOR_MASTER =
            ITEMS.registerItem("essence_statue_manipulator_master", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.MANIPULATOR, com.myhunterxh.hatsu.MentorRank.MAESTRO), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_SPECIALIST =
            ITEMS.registerItem("essence_statue_specialist", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.SPECIALIST, com.myhunterxh.hatsu.MentorRank.PRINCIPIANTE), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_SPECIALIST_ADVANCED =
            ITEMS.registerItem("essence_statue_specialist_advanced", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.SPECIALIST, com.myhunterxh.hatsu.MentorRank.AVANZADO), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ESSENCE_STATUE_SPECIALIST_MASTER =
            ITEMS.registerItem("essence_statue_specialist_master", p -> new com.myhunterxh.items.DescribedItem(() -> com.myhunterxh.quimera.Essences.statueText(com.myhunterxh.nen.NenType.SPECIALIST, com.myhunterxh.hatsu.MentorRank.MAESTRO), p), new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> PHANTOM_BROOCH =
            ITEMS.registerItem("phantom_brooch", Item::new, new Item.Properties().stacksTo(1));
    public static final DeferredHolder<Item, Item> CHAIN_JAIL_LINK =
            ITEMS.registerItem("chain_jail_link", Item::new, new Item.Properties().stacksTo(64));
    public static final DeferredHolder<Item, Item> NEN_DICE =
            ITEMS.registerItem("nen_dice", Item::new, new Item.Properties().stacksTo(16));

    // --- Sistema de mena de Nen (Fase 8): bruto -> gema -> derivados ---
    /** Cristal de Nen en bruto: lo que suelta la mena de Nen al picarla. Se funde en Gema. */
    public static final DeferredHolder<Item, Item> RAW_NEN_CRYSTAL =
            ITEMS.registerItem("raw_nen_crystal", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("item.myhunterxh.raw_nen_crystal.desc"), p), new Item.Properties().stacksTo(64));
    /** Gema de Nen: producto de fundir el cristal en bruto. Base de todos los derivados. */
    public static final DeferredHolder<Item, Item> NEN_GEM =
            ITEMS.registerItem("nen_gem", Item::new, new Item.Properties().stacksTo(64));
    /** Cristal de Nen refinado: combina Gemas; ingrediente de recetas avanzadas y partes de arma. */
    public static final DeferredHolder<Item, Item> REFINED_NEN_CRYSTAL =
            ITEMS.registerItem("refined_nen_crystal", p -> new com.myhunterxh.items.DescribedItem(() -> net.minecraft.network.chat.Component.translatable("item.myhunterxh.refined_nen_crystal.desc"), p), new Item.Properties().stacksTo(64));
    /** Ficha de Gacha: moneda del Gacha de Nen (clic derecho abre la GUI). La sueltan mentores/jefes. */
    public static final DeferredHolder<Item, com.myhunterxh.items.GachaTokenItem> GACHA_TOKEN =
            ITEMS.registerItem("gacha_token", com.myhunterxh.items.GachaTokenItem::new,
                    new Item.Properties().stacksTo(64));
    /** Nucleo de Aura: 9 Gemas; recarga el aura por completo con cooldown largo. */
    public static final DeferredHolder<Item, com.myhunterxh.items.AuraCoreItem> AURA_CORE =
            ITEMS.registerItem("aura_core", com.myhunterxh.items.AuraCoreItem::new,
                    new Item.Properties().stacksTo(16));
    /** Esencia de Nen: sube de forma permanente el aura maxima (con tope). */
    public static final DeferredHolder<Item, com.myhunterxh.items.NenEssenceItem> NEN_ESSENCE =
            ITEMS.registerItem("nen_essence", com.myhunterxh.items.NenEssenceItem::new,
                    new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC));

    // --- Talismanes de Nen (uno por tipo; se sintonizan y dan bonus por afinidad) ---
    public static final DeferredHolder<Item, com.myhunterxh.items.TalismanItem> TALISMAN_ENHANCER =
            talisman("talisman_enhancer", com.myhunterxh.nen.NenType.ENHANCER);
    public static final DeferredHolder<Item, com.myhunterxh.items.TalismanItem> TALISMAN_TRANSMUTER =
            talisman("talisman_transmuter", com.myhunterxh.nen.NenType.TRANSMUTER);
    public static final DeferredHolder<Item, com.myhunterxh.items.TalismanItem> TALISMAN_EMITTER =
            talisman("talisman_emitter", com.myhunterxh.nen.NenType.EMITTER);
    public static final DeferredHolder<Item, com.myhunterxh.items.TalismanItem> TALISMAN_CONJURER =
            talisman("talisman_conjurer", com.myhunterxh.nen.NenType.CONJURER);
    public static final DeferredHolder<Item, com.myhunterxh.items.TalismanItem> TALISMAN_MANIPULATOR =
            talisman("talisman_manipulator", com.myhunterxh.nen.NenType.MANIPULATOR);
    public static final DeferredHolder<Item, com.myhunterxh.items.TalismanItem> TALISMAN_SPECIALIST =
            talisman("talisman_specialist", com.myhunterxh.nen.NenType.SPECIALIST);

    private static DeferredHolder<Item, com.myhunterxh.items.TalismanItem> talisman(
            String name, com.myhunterxh.nen.NenType type) {
        return ITEMS.registerItem(name,
                props -> new com.myhunterxh.items.TalismanItem(type, props),
                new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON));
    }

    // Huevos: los dos colores son el del personaje y el de su tipo de Nen.
    public static final DeferredItem<SpawnEggItem> EXAMINER_SPAWN_EGG =
            ITEMS.registerItem("examiner_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModEntities.EXAMINER, 0x2B2B33, 0xE8C24A, props));

    public static final DeferredItem<SpawnEggItem> CANDIDATE_SPAWN_EGG =
            ITEMS.registerItem("candidate_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModEntities.CANDIDATE, 0x9AA0A6, 0xCFD6DC, props));

    public static final DeferredItem<SpawnEggItem> NETERO_SPAWN_EGG =
            ITEMS.registerItem("netero_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModEntities.NETERO, 0x7A1F1F, 0xE8C24A, props));

    // Huevos de mentores PRINCIPIANTE (fase 4.2)
    public static final DeferredItem<SpawnEggItem> GON_SPAWN_EGG =
            ITEMS.registerItem("gon_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.GON, 0x2F7A2F, 0xFFD700, props));
    public static final DeferredItem<SpawnEggItem> KILLUA_SPAWN_EGG =
            ITEMS.registerItem("killua_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.KILLUA, 0x5B7FA6, 0x1E90FF, props));
    public static final DeferredItem<SpawnEggItem> LEORIO_SPAWN_EGG =
            ITEMS.registerItem("leorio_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.LEORIO, 0x8A6E4B, 0xFF2020, props));
    public static final DeferredItem<SpawnEggItem> KURAPIKA_SPAWN_EGG =
            ITEMS.registerItem("kurapika_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.KURAPIKA, 0xCBA135, 0x32CD32, props));
    public static final DeferredItem<SpawnEggItem> ILLUMI_SPAWN_EGG =
            ITEMS.registerItem("illumi_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.ILLUMI, 0x1A1A1F, 0x9B30FF, props));
    public static final DeferredItem<SpawnEggItem> PAIRO_SPAWN_EGG =
            ITEMS.registerItem("pairo_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.PAIRO, 0x6B4A2F, 0xFF69B4, props));

    // Huevos de mentores AVANZADO (fase 4.3)
    public static final DeferredItem<SpawnEggItem> BISCUIT_SPAWN_EGG =
            ITEMS.registerItem("biscuit_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.BISCUIT, 0xE89AB0, 0xFFD700, props));
    public static final DeferredItem<SpawnEggItem> HISOKA_SPAWN_EGG =
            ITEMS.registerItem("hisoka_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.HISOKA, 0xB02A5A, 0x1E90FF, props));
    public static final DeferredItem<SpawnEggItem> RAZOR_SPAWN_EGG =
            ITEMS.registerItem("razor_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.RAZOR, 0x356E8F, 0xFF2020, props));
    public static final DeferredItem<SpawnEggItem> SHIZUKU_SPAWN_EGG =
            ITEMS.registerItem("shizuku_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.SHIZUKU, 0x2B2B33, 0x32CD32, props));
    public static final DeferredItem<SpawnEggItem> KORTOPI_SPAWN_EGG =
            ITEMS.registerItem("kortopi_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.KORTOPI, 0x4A3A2A, 0x32CD32, props));
    public static final DeferredItem<SpawnEggItem> POUF_SPAWN_EGG =
            ITEMS.registerItem("pouf_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.POUF, 0x2A2D6E, 0x9B30FF, props));

    // Huevos de mentores MAESTRO (fase 4.4)
    public static final DeferredItem<SpawnEggItem> UVOGIN_SPAWN_EGG =
            ITEMS.registerItem("uvogin_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.UVOGIN, 0x6B4A2F, 0xFFD700, props));
    public static final DeferredItem<SpawnEggItem> SILVA_SPAWN_EGG =
            ITEMS.registerItem("silva_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.SILVA, 0xCFCFD6, 0x1E90FF, props));
    public static final DeferredItem<SpawnEggItem> MERUEM_SPAWN_EGG =
            ITEMS.registerItem("meruem_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.MERUEM, 0x4B6B4B, 0xFF2020, props));
    public static final DeferredItem<SpawnEggItem> NEFERPITOU_SPAWN_EGG =
            ITEMS.registerItem("neferpitou_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.NEFERPITOU, 0xE6E6E6, 0x32CD32, props));
    public static final DeferredItem<SpawnEggItem> MOREL_SPAWN_EGG =
            ITEMS.registerItem("morel_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.MOREL, 0x2A2A2A, 0x9B30FF, props));
    public static final DeferredItem<SpawnEggItem> GING_SPAWN_EGG =
            ITEMS.registerItem("ging_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.GING, 0x4A6B2F, 0xFF69B4, props));

    // Spawn eggs de NPCs del mundo (para testing y modo creativo)
    public static final DeferredItem<SpawnEggItem> MERCADER_TEMATICO_EGG =
            ITEMS.registerItem("mercader_tematico_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.MERCADER_TEMATICO, 0x3A6A8A, 0xFFD700, props));
    public static final DeferredItem<SpawnEggItem> MERCADO_NEGRO_EGG =
            ITEMS.registerItem("mercado_negro_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.MERCADO_NEGRO, 0x181818, 0xC09030, props));
    public static final DeferredItem<SpawnEggItem> CAZADOR_NOVEL_EGG =
            ITEMS.registerItem("cazador_novel_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.CAZADOR_NOVEL, 0x4B6B2F, 0xE8C24A, props));
    public static final DeferredItem<SpawnEggItem> CAZADOR_EXPERIMENTADO_EGG =
            ITEMS.registerItem("cazador_experimentado_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.CAZADOR_EXPERIMENTADO, 0x2F5F4F, 0xE8C24A, props));
    public static final DeferredItem<SpawnEggItem> CAZADOR_ELITE_EGG =
            ITEMS.registerItem("cazador_elite_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.CAZADOR_ELITE, 0x1E3A6E, 0xFFD700, props));
    public static final DeferredItem<SpawnEggItem> MAFIA_GUARD_EGG =
            ITEMS.registerItem("mafia_guard_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.MAFIA_GUARD, 0x1A1A1A, 0x8A0000, props));
    public static final DeferredItem<SpawnEggItem> JEFE_MAFIOSO_EGG =
            ITEMS.registerItem("jefe_mafioso_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.JEFE_MAFIOSO, 0x241A14, 0xE8C24A, props));
    public static final DeferredItem<SpawnEggItem> CAZADOR_RENEGADO_EGG =
            ITEMS.registerItem("cazador_renegado_spawn_egg",
                    props -> new DeferredSpawnEggItem(ModWorldNpcs.CAZADOR_RENEGADO, 0x5A1E1E, 0xFF2020, props));

    // Huevos de los Guardianes de Pórpora (enemigos de la dimensión).
    public static final DeferredItem<SpawnEggItem> PORPORA_CENTINELA_EGG = ITEMS.registerItem(
            "porpora_centinela_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.PORPORA_CENTINELA, 0x6A3AA0, 0xFFD700, props));
    public static final DeferredItem<SpawnEggItem> PORPORA_ALQUIMISTA_EGG = ITEMS.registerItem(
            "porpora_alquimista_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.PORPORA_ALQUIMISTA, 0x6A3AA0, 0x1E90FF, props));
    public static final DeferredItem<SpawnEggItem> PORPORA_ESPECTRO_EGG = ITEMS.registerItem(
            "porpora_espectro_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.PORPORA_ESPECTRO, 0x6A3AA0, 0xFF2020, props));
    public static final DeferredItem<SpawnEggItem> PORPORA_CONJURADOR_EGG = ITEMS.registerItem(
            "porpora_conjurador_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.PORPORA_CONJURADOR, 0x6A3AA0, 0x32CD32, props));
    public static final DeferredItem<SpawnEggItem> PORPORA_TITIRITERO_EGG = ITEMS.registerItem(
            "porpora_titiritero_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.PORPORA_TITIRITERO, 0x4A2070, 0x9B30FF, props));
    public static final DeferredItem<SpawnEggItem> PORPORA_VIDENTE_EGG = ITEMS.registerItem(
            "porpora_vidente_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.PORPORA_VIDENTE, 0x6A3AA0, 0xFF69B4, props));

    // Corazón Carmesí (arco del Inframundo).
    public static final DeferredItem<SpawnEggItem> CARMESI_PURPURA_EGG = ITEMS.registerItem(
            "carmesi_purpura_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.CARMESI_PURPURA, 0x5A00B0, 0xE0263C, props));
    public static final DeferredItem<SpawnEggItem> CARMESI_VERDUGO_EGG = ITEMS.registerItem(
            "carmesi_verdugo_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.CARMESI_VERDUGO, 0x3A0070, 0xE0263C, props));
    public static final DeferredItem<SpawnEggItem> CARMESI_ARTERIA_EGG = ITEMS.registerItem(
            "carmesi_arteria_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.CARMESI_ARTERIA, 0x8A1024, 0xFF4650, props));
    public static final DeferredItem<SpawnEggItem> CARMESI_CORAZON_EGG = ITEMS.registerItem(
            "carmesi_corazon_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.CARMESI_CORAZON, 0xB00020, 0xFFD23C, props));
    public static final DeferredItem<SpawnEggItem> FORZADO_EGG = ITEMS.registerItem(
            "forzado_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.FORZADO, 0xB8A8A0, 0xD62034, props));
    public static final DeferredItem<SpawnEggItem> CARMESI_VENA_EGG = ITEMS.registerItem(
            "carmesi_vena_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.CARMESI_VENA, 0xA01440, 0x78BEFF, props));
    public static final DeferredItem<SpawnEggItem> CARMESI_SANGRADOR_EGG = ITEMS.registerItem(
            "carmesi_sangrador_spawn_egg", props -> new DeferredSpawnEggItem(ModWorldNpcs.CARMESI_SANGRADOR, 0xE8E0E0, 0x8A1024, props));

    // ── Caza ───────────────────────────────────────────────

    /** Lo que pega un arma de caza de cada letra (D a SS), a qué ritmo y cuánto más lejos llega. */
    public record HuntWeapon(com.myhunterxh.hunt.Wound wound, double speed, double reach, double... damage) {

        public static HuntWeapon of(Item item) {
            for (java.util.Map.Entry<String, HuntWeapon> e : WEAPON_STATS.entrySet()) if (HUNT_WEAPONS.get(e.getKey()).get() == item) return e.getValue();
            return null;
        }
    }

    /** Una pieza por cada parte que se puede sacar. La bolsa de una persona no tiene: da el Jenny al momento. */
    public static final java.util.Map<com.myhunterxh.hunt.PartKind, DeferredHolder<Item, com.myhunterxh.items.HuntPartItem>> HUNT_PARTS =
            new java.util.EnumMap<>(com.myhunterxh.hunt.PartKind.class);
    private static final java.util.Map<String, HuntWeapon> WEAPON_STATS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, DeferredHolder<Item, com.myhunterxh.items.HuntWeaponItem>> HUNT_WEAPONS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, DeferredHolder<Item, com.myhunterxh.items.HuntArmorItem>> HUNT_ARMOR = new java.util.LinkedHashMap<>();
    public static final java.util.Map<com.myhunterxh.hunt.alpha.AlphaKind, DeferredItem<SpawnEggItem>> ALPHA_EGGS =
            new java.util.EnumMap<>(com.myhunterxh.hunt.alpha.AlphaKind.class);

    public static final DeferredHolder<Item, com.myhunterxh.items.HuntKnifeItem> HUNTING_KNIFE = ITEMS.registerItem("hunting_knife",
            props -> new com.myhunterxh.items.HuntKnifeItem(0, () -> Ingredient.of(net.minecraft.world.item.Items.IRON_INGOT), props),
            new Item.Properties().durability(com.myhunterxh.items.HuntKnifeItem.PLAIN_USES));
    public static final DeferredHolder<Item, com.myhunterxh.items.HuntKnifeItem> NEN_KNIFE = ITEMS.registerItem("nen_knife",
            props -> new com.myhunterxh.items.HuntKnifeItem(0.2, () -> Ingredient.of(repairTag("knife")), props),
            new Item.Properties().durability(900).rarity(net.minecraft.world.item.Rarity.RARE));

    static {
        for (com.myhunterxh.hunt.PartKind kind : com.myhunterxh.hunt.PartKind.values()) {
            if (kind == com.myhunterxh.hunt.PartKind.POUCH) continue;
            HUNT_PARTS.put(kind, ITEMS.registerItem("hunt_" + kind.id, props -> new com.myhunterxh.items.HuntPartItem(kind, props), new Item.Properties()));
        }
        huntWeapon("fang_dagger", new HuntWeapon(com.myhunterxh.hunt.Wound.BLADE, 2.0, 0, 4, 4.5, 5.5, 6.5, 7.25, 8));
        huntWeapon("claw_blade", new HuntWeapon(com.myhunterxh.hunt.Wound.BLADE, 1.6, 0, 5, 6, 7, 8, 9, 10));
        huntWeapon("horn_spear", new HuntWeapon(com.myhunterxh.hunt.Wound.POINT, 1.2, 1, 6, 7, 8.5, 9.5, 10.5, 12));
        for (com.myhunterxh.hunt.HuntSet set : com.myhunterxh.hunt.HuntSet.values()) {
            DeferredHolder<ArmorMaterial, ArmorMaterial> material = ARMOR_MATERIALS.register(set.id, set::material);
            for (ArmorItem.Type type : ArmorItem.Type.values()) {
                if (type == ArmorItem.Type.BODY) continue;
                String id = set.id + "_" + type.getName();
                HUNT_ARMOR.put(id, ITEMS.registerItem(id,
                        props -> new com.myhunterxh.items.HuntArmorItem(set, material, type, props), new Item.Properties().durability(type.getDurability(15))));
            }
        }
        for (com.myhunterxh.hunt.alpha.AlphaKind kind : com.myhunterxh.hunt.alpha.AlphaKind.values()) {
            ALPHA_EGGS.put(kind, ITEMS.registerItem(kind.id + "_spawn_egg", props -> new DeferredSpawnEggItem(ModEntities.ALPHAS.get(kind), kind.egg[0], kind.egg[1], props)));
        }
    }

    private static void huntWeapon(String id, HuntWeapon stats) {
        WEAPON_STATS.put(id, stats);
        HUNT_WEAPONS.put(id, ITEMS.registerItem(id, props -> new com.myhunterxh.items.HuntWeaponItem(stats.wound(), () -> Ingredient.of(repairTag(id)), props),
                new Item.Properties().durability(250)));
    }

    /** Con qué se repara en el yunque: las piezas de las que está hecho. Se pone al registrar: antes, la etiqueta aún no se puede leer. */
    private static net.minecraft.tags.TagKey<Item> repairTag(String id) {
        return net.minecraft.tags.TagKey.create(Registries.ITEM, MyHunterXH.id("hunt_repair_" + id));
    }

    /** Preparados y vendas de ligamento: salen de la Mesa de Alquimia. */
    public static final java.util.Map<com.myhunterxh.quimera.Prep, DeferredItem<com.myhunterxh.items.PrepItem>> PREPS =
            new java.util.EnumMap<>(com.myhunterxh.quimera.Prep.class);
    static {
        for (com.myhunterxh.quimera.Prep prep : com.myhunterxh.quimera.Prep.values()) {
            PREPS.put(prep, ITEMS.registerItem(prep.id, p -> new com.myhunterxh.items.PrepItem(prep, p), new Item.Properties()));
        }
    }

    /** Los minerales de cada prestigio. */
    public static final java.util.Map<com.myhunterxh.prestige.Mineral, DeferredItem<Item>> MINERALS =
            new java.util.EnumMap<>(com.myhunterxh.prestige.Mineral.class);

    static {
        for (com.myhunterxh.prestige.Mineral m : com.myhunterxh.prestige.Mineral.values()) {
            MINERALS.put(m, ITEMS.registerItem(m.id, Item::new, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
        }
    }

    /** La caza tiene su propia pestaña: con todas las letras no cabría en la otra. */
    public static final Supplier<CreativeModeTab> HUNT_TAB = TABS.register("hunt_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.myhunterxh.hunt_tab"))
                    .icon(() -> HUNTING_KNIFE.get().getDefaultInstance())
                    .withTabsBefore(MyHunterXH.id("nen_tab"))
                    .displayItems((params, output) -> {
                        output.accept(HUNTING_KNIFE.get());
                        output.accept(NEN_KNIFE.get());
                        output.accept(ModBlocks.NEN_FORGE.get());
                        for (DeferredItem<SpawnEggItem> egg : ALPHA_EGGS.values()) output.accept(egg.get());
                        for (com.myhunterxh.prestige.Mineral m : com.myhunterxh.prestige.Mineral.values()) {
                            output.accept(m.item());
                            output.accept(m.ore());
                        }
                        for (com.myhunterxh.hunt.HuntForge.Recipe r : com.myhunterxh.hunt.HuntForge.recipes()) {
                            for (com.myhunterxh.hunt.Grade grade : com.myhunterxh.hunt.Grade.values()) output.accept(r.preview(grade));
                        }
                        for (com.myhunterxh.hunt.PartKind kind : HUNT_PARTS.keySet()) {
                            for (com.myhunterxh.hunt.Prey prey : com.myhunterxh.hunt.PreyBook.all()) {
                                if (!prey.parts().contains(kind)) continue;
                                for (com.myhunterxh.hunt.Grade grade : com.myhunterxh.hunt.Grade.values()) {
                                    output.accept(com.myhunterxh.items.HuntPartItem.create(kind, prey.id(), grade, 1));
                                }
                                break;
                            }
                        }
                    })
                    .build());

    public static final Supplier<CreativeModeTab> NEN_TAB = TABS.register("nen_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.myhunterxh.nen_tab"))
                    .icon(() -> HUNTER_CARD.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(SILVER_CUP_LEAF.get());
                        output.accept(HUNTER_CARD.get());
                        output.accept(NEN_BOOK.get());
                        output.accept(CARD_BOOK.get());
                        output.accept(BOSS_CARD.get());
                        for (DeferredHolder<Item, com.myhunterxh.items.BossCardItem> card : BOSS_CARDS.values()) {
                            output.accept(card.get());
                        }
                        for (DeferredHolder<Item, com.myhunterxh.items.UtilityCardItem> card : UTILITY_CARDS.values()) {
                            output.accept(card.get());
                        }
                        output.accept(PORPORA_KEY.get());
                        output.accept(OJO_DE_AURA.get());
                        output.accept(BREATH_SEED.get());
                        output.accept(BREATH_FRUIT.get());
                        output.accept(CONTINENT_MAP.get());
                        output.accept(KNOTTED_CORD.get());
                        output.accept(NAMELESS_COMPASS.get());
                        ModBlocks.TROPHIES.values().forEach(output::accept);
                        output.accept(GACHA_TOKEN.get());
                        for (DeferredHolder<Item, com.myhunterxh.items.RelicItem> relic : RELICS.values()) {
                            output.accept(relic.get());
                        }
                        output.accept(NEN_IMBUED_TOKEN.get());
                        output.accept(SILVA_CARD.get());
                        output.accept(JENNY.get());
                        output.accept(HUNTER_COMPUTER.get());
                        output.accept(HUNTER_PHONE.get());
                        output.accept(ModBlocks.CLAN_BANNER.get());
                        output.accept(HUNTER_PROFILE.get());
                        // Lote de items tematicos
                        output.accept(STAR_FRAGMENT.get());
                        output.accept(AURA_GEM.get());
                        output.accept(NEN_BANDAGES.get());
                        output.accept(CONJURE_BLUEPRINT.get());
                        output.accept(HUNTER_LICENSE_GOLD.get());
                        output.accept(AURA_VIAL.get());
                        output.accept(CRYSTAL_VIAL.get());
                        output.accept(BLOOD_VIAL.get());
                        output.accept(ORE_SEED.get());
                        output.accept(SEED_ESSENCE.get());
                        output.accept(PLANTING_SEED.get());
                        output.accept(ORE_FRAGMENT.get());
                        output.accept(SHU_EMBLEM.get());
                        output.accept(SHU_SEAL.get());
                        output.accept(AURA_MAX_VIAL.get());
                        output.accept(NEN_APPLE.get());
                        PREPS.values().forEach(i -> output.accept(i.get()));
                        output.accept(BASE_RICE.get());
                        output.accept(AURA_WHEAT.get());
                        output.accept(LIGHT_FATE_THREAD.get());
                        output.accept(FIRE_ROACH_LEG.get());
                        output.accept(JASMINE_CRYSTAL.get());
                        output.accept(SILVERWHITE_HIDE.get());
                        output.accept(SILVER_DISC.get());
                        output.accept(QUETELIN_CUBE.get());
                        output.accept(BASICS_CHEST.get());
                        output.accept(HUNTER_ROBE.get());
                        output.accept(BEAST_BAIT.get());
                        output.accept(LIGAMENT_SILK_ENHANCER.get());
                        output.accept(LIGAMENT_SILK_TRANSMUTER.get());
                        output.accept(LIGAMENT_SILK_EMITTER.get());
                        output.accept(LIGAMENT_SILK_CONJURER.get());
                        output.accept(LIGAMENT_SILK_MANIPULATOR.get());
                        output.accept(LIGAMENT_SILK_SPECIALIST.get());
                        output.accept(NIGHT_FRAGMENT.get());
                        output.accept(CRAWLING_WORM_TOOTH.get());
                        output.accept(STALKER_JAW.get());
                        output.accept(WHITE_TIGER_CLAWS.get());
                        output.accept(CALAMITY_BREATH_AI.get());
                        output.accept(CALAMITY_BREATH_ZOBAE.get());
                        output.accept(CALAMITY_BREATH_PAP.get());
                        output.accept(CALAMITY_BREATH_BRION.get());
                        output.accept(CALAMITY_BREATH_HELLBELL.get());
                        output.accept(CALAMITY_BREATH_TIZNE.get());
                        output.accept(CALAMITY_BREATH_NUMA.get());
                        output.accept(CALAMITY_BREATH_NANA.get());
                        output.accept(ESSENCE_STATUE_ENHANCER.get());
                        output.accept(ESSENCE_STATUE_ENHANCER_ADVANCED.get());
                        output.accept(ESSENCE_STATUE_ENHANCER_MASTER.get());
                        output.accept(ESSENCE_STATUE_TRANSMUTER.get());
                        output.accept(ESSENCE_STATUE_TRANSMUTER_ADVANCED.get());
                        output.accept(ESSENCE_STATUE_TRANSMUTER_MASTER.get());
                        output.accept(ESSENCE_STATUE_EMITTER.get());
                        output.accept(ESSENCE_STATUE_EMITTER_ADVANCED.get());
                        output.accept(ESSENCE_STATUE_EMITTER_MASTER.get());
                        output.accept(ESSENCE_STATUE_CONJURER.get());
                        output.accept(ESSENCE_STATUE_CONJURER_ADVANCED.get());
                        output.accept(ESSENCE_STATUE_CONJURER_MASTER.get());
                        output.accept(ESSENCE_STATUE_MANIPULATOR.get());
                        output.accept(ESSENCE_STATUE_MANIPULATOR_ADVANCED.get());
                        output.accept(ESSENCE_STATUE_MANIPULATOR_MASTER.get());
                        output.accept(ESSENCE_STATUE_SPECIALIST.get());
                        output.accept(ESSENCE_STATUE_SPECIALIST_ADVANCED.get());
                        output.accept(ESSENCE_STATUE_SPECIALIST_MASTER.get());
                        output.accept(PHANTOM_BROOCH.get());
                        output.accept(CHAIN_JAIL_LINK.get());
                        output.accept(NEN_DICE.get());
                        // Sistema de mena de Nen (Fase 8)
                        output.accept(RAW_NEN_CRYSTAL.get());
                        output.accept(NEN_GEM.get());
                        output.accept(REFINED_NEN_CRYSTAL.get());
                        output.accept(AURA_CORE.get());
                        output.accept(NEN_ESSENCE.get());
                        output.accept(TALISMAN_ENHANCER.get());
                        output.accept(TALISMAN_TRANSMUTER.get());
                        output.accept(TALISMAN_EMITTER.get());
                        output.accept(TALISMAN_CONJURER.get());
                        output.accept(TALISMAN_MANIPULATOR.get());
                        output.accept(TALISMAN_SPECIALIST.get());
                        output.accept(ModBlocks.MISSION_BOARD_ITEM.get());
                        // Lote de bloques decorativos
                        output.accept(ModBlocks.NEN_ORE.get());
                        output.accept(ModBlocks.NEN_CRYSTAL_BLOCK.get());
                        output.accept(ModBlocks.REFINED_NEN_CRYSTAL_BLOCK.get());
                        output.accept(ModBlocks.HUNTER_ASSOCIATION_LAMP.get());
                        output.accept(ModBlocks.EXAM_ARENA_TILE.get());
                        output.accept(ModBlocks.MAFIA_FLOOR.get());
                        output.accept(ModBlocks.TRAINING_DUMMY.get());
                        output.accept(ModBlocks.NEN_FORGE.get());
                        output.accept(ModBlocks.JENNY_VAULT.get());
                        output.accept(ModBlocks.ALCHEMY_TABLE_ITEM.get());
                        output.accept(ModBlocks.AURA_LANTERN.get());
                        output.accept(ModBlocks.REINFORCED_MISSION_BOARD.get());
                        output.accept(ModBlocks.MEDITATION_STONE.get());
                        output.accept(ModBlocks.PORPORA_STONE.get());
                        output.accept(ModBlocks.PORPORA_ROCK.get());
                        output.accept(ModBlocks.PORPORA_GRASS_BLOCK.get());
                        output.accept(ModBlocks.PORPORA_LEAVES.get());
                        output.accept(ModBlocks.PORPORA_LOG.get());
                        ContinentBlocks.ALL.values().forEach(block -> output.accept(block.get()));
                        output.accept(EXAMINER_SPAWN_EGG.get());
                        output.accept(CANDIDATE_SPAWN_EGG.get());
                        output.accept(NETERO_SPAWN_EGG.get());
                        output.accept(GON_SPAWN_EGG.get());
                        output.accept(KILLUA_SPAWN_EGG.get());
                        output.accept(LEORIO_SPAWN_EGG.get());
                        output.accept(KURAPIKA_SPAWN_EGG.get());
                        output.accept(ILLUMI_SPAWN_EGG.get());
                        output.accept(PAIRO_SPAWN_EGG.get());
                        output.accept(BISCUIT_SPAWN_EGG.get());
                        output.accept(HISOKA_SPAWN_EGG.get());
                        output.accept(RAZOR_SPAWN_EGG.get());
                        output.accept(SHIZUKU_SPAWN_EGG.get());
                        output.accept(KORTOPI_SPAWN_EGG.get());
                        output.accept(POUF_SPAWN_EGG.get());
                        output.accept(UVOGIN_SPAWN_EGG.get());
                        output.accept(SILVA_SPAWN_EGG.get());
                        output.accept(MERUEM_SPAWN_EGG.get());
                        output.accept(NEFERPITOU_SPAWN_EGG.get());
                        output.accept(MOREL_SPAWN_EGG.get());
                        output.accept(GING_SPAWN_EGG.get());
                        // NPCs del mundo
                        output.accept(MERCADER_TEMATICO_EGG.get());
                        output.accept(MERCADO_NEGRO_EGG.get());
                        output.accept(CAZADOR_NOVEL_EGG.get());
                        output.accept(CAZADOR_EXPERIMENTADO_EGG.get());
                        output.accept(CAZADOR_ELITE_EGG.get());
                        output.accept(MAFIA_GUARD_EGG.get());
                        output.accept(JEFE_MAFIOSO_EGG.get());
                        output.accept(CAZADOR_RENEGADO_EGG.get());
                        output.accept(PORPORA_CENTINELA_EGG.get());
                        output.accept(PORPORA_ALQUIMISTA_EGG.get());
                        output.accept(PORPORA_ESPECTRO_EGG.get());
                        output.accept(PORPORA_CONJURADOR_EGG.get());
                        output.accept(PORPORA_TITIRITERO_EGG.get());
                        output.accept(PORPORA_VIDENTE_EGG.get());
                        output.accept(CARMESI_PURPURA_EGG.get());
                        output.accept(CARMESI_VERDUGO_EGG.get());
                        output.accept(CARMESI_ARTERIA_EGG.get());
                        output.accept(CARMESI_CORAZON_EGG.get());
                        output.accept(FORZADO_EGG.get());
                        output.accept(CARMESI_VENA_EGG.get());
                        output.accept(CARMESI_SANGRADOR_EGG.get());
                    })
                    .build());

    private ModItems() {}

    public static void register(IEventBus modBus) {
        ARMOR_MATERIALS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
    }
}
