package com.myhunterxh.items;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ContinentBlocks;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.expedition.Districts;
import com.myhunterxh.hunt.HuntForge;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.prestige.Mineral;
import com.myhunterxh.quimera.AlchemyRecipe;
import com.myhunterxh.quimera.AlchemyRecipes;
import com.myhunterxh.shop.ShopCatalog;
import com.myhunterxh.shop.ShopEntry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * De dónde sale cada objeto del mod, para el buscador del Libro de Nen. Lo que se fabrica, se destila, se forja o se vende sale
 * solo de sus listas; lo demás lo cuenta un texto {@code origin.myhunterxh.<id>} o el de su familia. {@code BookTests} no deja
 * que ninguno se quede sin decir nada.
 */
public final class Origins {

    /** Lo que nadie puede llevarse: lo ponen y lo quitan los combates y los lugares. */
    private static final Set<String> SCENERY = Set.of("aura_extractor", "aura_rock", "echo_rift", "confin_rock", "confin_brick", "confin_door", "confin_rune",
            "seal_stone", "calamity_altar", "expedition_beacon", "memory_plate");

    /** Lo que se hace en una mesa de trabajo, un horno o un cortapiedras. */
    public static final Set<String> CRAFTED = Set.of("alchemy_table", "aura_core", "aura_lantern", "aura_vial", "boss_card", "boss_card_hisoka", "boss_card_illumi",
            "boss_card_meruem", "boss_card_neferpitou", "boss_card_pouf", "boss_card_razor", "boss_card_uvogin", "chain_jail_link", "clan_banner", "exam_arena_tile",
            "hunter_association_lamp", "hunter_computer", "hunter_profile", "hunter_robe", "hunting_knife", "jenny_vault", "mafia_floor", "meditation_stone",
            "mission_board", "nen_bandages", "nen_book", "nen_crystal_block", "nen_dice", "nen_essence", "nen_forge", "nen_gem", "nen_imbued_token", "nen_knife",
            "refined_nen_crystal", "refined_nen_crystal_block", "reinforced_mission_board", "silva_card", "silver_cup_leaf", "star_fragment", "talisman_conjurer",
            "talisman_emitter", "talisman_enhancer", "talisman_manipulator", "talisman_specialist", "talisman_transmuter", "training_dummy");

    /** Quién vende y cómo se llama. */
    private static final Map<String, String> VENDORS = new LinkedHashMap<>();
    static {
        VENDORS.put("comerciante", "entity.myhunterxh.comerciante_ambulante");
        VENDORS.put("tematico", "entity.myhunterxh.mercader_tematico");
        VENDORS.put("mercado_negro", "entity.myhunterxh.mercado_negro");
        VENDORS.put("naipe", "origin.myhunterxh.naipe");
    }

    private Origins() {}

    /** Los objetos del mod que alguien puede llegar a tener. */
    public static List<Item> all() {
        List<Item> out = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals(MyHunterXH.MOD_ID) && !(item instanceof SpawnEggItem) && !SCENERY.contains(id.getPath())) out.add(item);
        }
        return out;
    }

    /** Lo de más adelante no se cuenta a quien aún no ha llegado. */
    public static boolean isKnown(INenCapability cap, Item item) {
        String id = id(item);
        for (Mineral m : Mineral.values()) if (item == m.item() || item == m.ore().asItem()) return m.isKnownWith(cap.innate().rebirths());
        if (id.startsWith("trophy_") || id.equals("nameless_compass")) return cap.nameless().hasCompass();
        if (id.startsWith("calamity_breath_") || id.equals("continent_map") || id.equals("knotted_cord") || isContinent(id)) return Districts.isActThree(cap);
        if (id.equals("breath_seed") || id.equals("ojo_de_aura") || id.startsWith("relic_")) return cap.innate().isReborn();
        return true;
    }

    /** Las maneras de conseguirlo, una por línea. */
    public static List<Component> of(Item item) {
        List<Component> out = new ArrayList<>();
        String id = id(item), own = "origin.myhunterxh." + id, family = "origin.myhunterxh." + family(item, id);
        if (Language.getInstance().has(own)) out.add(Component.translatable(own));
        else if (Language.getInstance().has(family)) out.add(Component.translatable(family));
        for (Mineral m : Mineral.values()) if (item == m.item() || item == m.ore().asItem()) out.add(Component.translatable(m.key() + ".where"));
        if (CRAFTED.contains(id)) out.add(Component.translatable("origin.myhunterxh.crafted"));
        for (AlchemyRecipe r : AlchemyRecipes.all()) {
            if (r.id().equals("quimera_mau") || !r.output().get().is(item)) continue; // esa no da un objeto
            out.add(Component.translatable(AlchemyRecipes.trickOf(r) != null ? "origin.myhunterxh.alchemy_mauro" : "origin.myhunterxh.alchemy"));
        }
        for (HuntForge.Recipe r : HuntForge.recipes()) {
            if (r.result().get() == item) out.add(Component.translatable("origin.myhunterxh.forge", Component.translatable(r.main().key()), Component.translatable(r.extra().key())));
        }
        VENDORS.forEach((vendor, name) -> {
            for (ShopEntry e : ShopCatalog.forVendor(vendor)) {
                if (!e.stack().is(item)) continue;
                Component price = Component.literal(String.format("%,d", e.basePriceJenny()));
                out.add(e.minRepAssoc() > 0 ? Component.translatable("origin.myhunterxh.shop.rep", Component.translatable(name), price, e.minRepAssoc())
                        : Component.translatable("origin.myhunterxh.shop", Component.translatable(name), price));
            }
        });
        return out;
    }

    private static String id(Item item) { return BuiltInRegistries.ITEM.getKey(item).getPath(); }

    private static boolean isContinent(String id) { return ContinentBlocks.ALL.containsKey(id); }

    private static String family(Item item, String id) {
        if (id.startsWith("card_")) return "cards";
        if (id.startsWith("relic_")) return "relics";
        if (id.startsWith("trophy_")) return "trophies";
        if (id.startsWith("calamity_breath_")) return "calamities";
        if (HuntForge.TROPHIES.stream().anyMatch(t -> t.get() == item)) return "alphas";
        for (PartKind k : PartKind.values()) if (ModItems.HUNT_PARTS.containsKey(k) && ModItems.HUNT_PARTS.get(k).get() == item) return "parts";
        if (isContinent(id)) return "continent";
        if (id.startsWith("porpora_") && ModBlocks.BLOCKS.getEntries().stream().anyMatch(b -> b.getId().getPath().equals(id))) return "island";
        return "none";
    }
}
