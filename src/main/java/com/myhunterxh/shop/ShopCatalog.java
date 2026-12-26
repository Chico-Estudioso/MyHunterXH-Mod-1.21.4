package com.myhunterxh.shop;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.underworld.UnderworldStory;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Catálogos de las tiendas del mod. La compra exige reputación con la Asociación de Cazadores
 * para los artículos de mayor calidad (más reputación → mayor descuento). La venta permite
 * convertir coleccionables/drops del mundo HxH en Jenny, cerrando el bucle económico.
 */
public final class ShopCatalog {

    private ShopCatalog() {}

    /** Catálogo de COMPRA del Comerciante Ambulante. */
    public static final List<ShopEntry> COMERCIANTE = List.of(
        new ShopEntry(new ItemStack(Items.BREAD, 8),                  50, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(Items.COOKED_BEEF, 4),           120, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.NEN_BANDAGES.get(), 1), 150, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.AURA_VIAL.get(), 1),    120, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(Items.GOLDEN_APPLE),             300, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(Items.IRON_SWORD),               250, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.NEN_GEM.get(), 1),      120, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.STAR_FRAGMENT.get(), 1), 220, 50),
        new ShopEntry(new ItemStack(Items.DIAMOND_SWORD),            900, 100),
        new ShopEntry(new ItemStack(ModItems.AURA_CORE.get(), 1),   1600, 100),
        new ShopEntry(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE),  2200, 150),
        new ShopEntry(new ItemStack(Items.NETHERITE_INGOT),         2800, 200),
        new ShopEntry(new ItemStack(ModItems.NEN_ESSENCE.get(), 1), 4000, 200),
        new ShopEntry(new ItemStack(ModItems.BASE_RICE.get(), 4), 30, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.AURA_WHEAT.get(), 4), 40, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.JASMINE_CRYSTAL.get(), 1), 70, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.SILVER_DISC.get(), 1), 55, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.QUETELIN_CUBE.get(), 1), 90, Integer.MIN_VALUE)
    );

    /** Catálogo de VENTA: coleccionables y drops del mundo HxH a cambio de Jenny (por unidad). */
    public static final List<ShopEntry> VENTA = List.of(
        new ShopEntry(new ItemStack(ModItems.RAW_NEN_CRYSTAL.get(), 1),     15, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.CHAIN_JAIL_LINK.get(), 1),     20, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.NEN_DICE.get(), 1),            25, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.NEN_GEM.get(), 1),             40, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.AURA_GEM.get(), 1),            60, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.CONJURE_BLUEPRINT.get(), 1),   70, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.STAR_FRAGMENT.get(), 1),       90, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.REFINED_NEN_CRYSTAL.get(), 1), 120, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.HUNTER_LICENSE_GOLD.get(), 1), 250, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.PHANTOM_BROOCH.get(), 1),      400, Integer.MIN_VALUE),
        // Los objetos de las bestias alfa.
        new ShopEntry(new ItemStack(ModItems.FIRE_ROACH_LEG.get(), 1),      300, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.LIGHT_FATE_THREAD.get(), 1),   300, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.NIGHT_FRAGMENT.get(), 1),      300, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.SILVERWHITE_HIDE.get(), 1),    300, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.WHITE_TIGER_CLAWS.get(), 1),   300, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.STALKER_JAW.get(), 1),         300, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.CRAWLING_WORM_TOOTH.get(), 1), 300, Integer.MIN_VALUE)
    );

    /** Catálogo del Mercader Temático (caro; requiere algo de reputación). */
    public static final List<ShopEntry> TEMATICO = List.of(
        new ShopEntry(new ItemStack(ModItems.TALISMAN_ENHANCER.get(), 1), 800, 60),
        new ShopEntry(new ItemStack(ModItems.TALISMAN_TRANSMUTER.get(), 1), 800, 60),
        new ShopEntry(new ItemStack(ModItems.TALISMAN_EMITTER.get(), 1), 800, 60),
        new ShopEntry(new ItemStack(ModItems.TALISMAN_CONJURER.get(), 1), 800, 60),
        new ShopEntry(new ItemStack(ModItems.TALISMAN_MANIPULATOR.get(), 1), 800, 60),
        new ShopEntry(new ItemStack(ModItems.TALISMAN_SPECIALIST.get(), 1), 800, 60),
        new ShopEntry(new ItemStack(ModItems.LIGAMENT_SILK_ENHANCER.get(), 1), 200, 30),
        new ShopEntry(new ItemStack(ModItems.LIGAMENT_SILK_TRANSMUTER.get(), 1), 200, 30),
        new ShopEntry(new ItemStack(ModItems.LIGAMENT_SILK_EMITTER.get(), 1), 200, 30),
        new ShopEntry(new ItemStack(ModItems.LIGAMENT_SILK_CONJURER.get(), 1), 200, 30),
        new ShopEntry(new ItemStack(ModItems.LIGAMENT_SILK_MANIPULATOR.get(), 1), 200, 30),
        new ShopEntry(new ItemStack(ModItems.LIGAMENT_SILK_SPECIALIST.get(), 1), 200, 30),
        new ShopEntry(new ItemStack(ModItems.BASICS_CHEST.get(), 1), 300, 40),
        new ShopEntry(new ItemStack(ModItems.AURA_VIAL.get(), 1), 120, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_ENHANCER.get(), 1), 1000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_ENHANCER_ADVANCED.get(), 1), 3000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_ENHANCER_MASTER.get(), 1), 8000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_TRANSMUTER.get(), 1), 1000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_TRANSMUTER_ADVANCED.get(), 1), 3000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_TRANSMUTER_MASTER.get(), 1), 8000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_EMITTER.get(), 1), 1000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_EMITTER_ADVANCED.get(), 1), 3000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_EMITTER_MASTER.get(), 1), 8000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_CONJURER.get(), 1), 1000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_CONJURER_ADVANCED.get(), 1), 3000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_CONJURER_MASTER.get(), 1), 8000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_MANIPULATOR.get(), 1), 1000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_MANIPULATOR_ADVANCED.get(), 1), 3000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_MANIPULATOR_MASTER.get(), 1), 8000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_SPECIALIST.get(), 1), 1000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_SPECIALIST_ADVANCED.get(), 1), 3000, 80),
        new ShopEntry(new ItemStack(ModItems.ESSENCE_STATUE_SPECIALIST_MASTER.get(), 1), 8000, 80)
    );

    /**
     * Catálogo del Mercado Negro (Continente Oscuro / Pórpora): carísimo y con reputación alta. Los siete primeros son los objetos de las
     * bestias alfa: la forja pide uno para lo mejor, así que comprarlos tiene que salir mucho más caro que cazarlas.
     */
    public static final List<ShopEntry> MERCADO_NEGRO = List.of(
        new ShopEntry(new ItemStack(ModItems.FIRE_ROACH_LEG.get(), 1), 2500, 150),
        new ShopEntry(new ItemStack(ModItems.LIGHT_FATE_THREAD.get(), 1), 2500, 150),
        new ShopEntry(new ItemStack(ModItems.SILVERWHITE_HIDE.get(), 1), 3000, 180),
        new ShopEntry(new ItemStack(ModItems.NIGHT_FRAGMENT.get(), 1), 2500, 150),
        new ShopEntry(new ItemStack(ModItems.CRAWLING_WORM_TOOTH.get(), 1), 3000, 180),
        new ShopEntry(new ItemStack(ModItems.STALKER_JAW.get(), 1), 3500, 200),
        new ShopEntry(new ItemStack(ModItems.WHITE_TIGER_CLAWS.get(), 1), 4000, 220),
        new ShopEntry(new ItemStack(ModItems.CALAMITY_BREATH_AI.get(), 1), 6000, 250),
        new ShopEntry(new ItemStack(ModItems.CALAMITY_BREATH_ZOBAE.get(), 1), 6000, 250),
        new ShopEntry(new ItemStack(ModItems.CALAMITY_BREATH_PAP.get(), 1), 6000, 250),
        new ShopEntry(new ItemStack(ModItems.CALAMITY_BREATH_BRION.get(), 1), 6000, 250),
        new ShopEntry(new ItemStack(ModItems.CALAMITY_BREATH_HELLBELL.get(), 1), 6000, 250),
        new ShopEntry(new ItemStack(ModItems.CALAMITY_BREATH_TIZNE.get(), 1), 9000, 300),
        new ShopEntry(new ItemStack(ModItems.CALAMITY_BREATH_NUMA.get(), 1), 9000, 300),
        new ShopEntry(new ItemStack(ModItems.CALAMITY_BREATH_NANA.get(), 1), 9000, 300)
    );

    /** Naipe, en el mercado de Pórpora: cartas del Libro. Se gastan al usarlas, así que siempre hacen falta. Las de rareza B y A no
     *  las vende: salen al vencer a un jefe o en el Gacha. */
    public static final List<ShopEntry> NAIPE = List.of(
        card("workshop", 1, 120),
        card("magnet", 1, 150),
        card("night_vision", 1, 150),
        card("water_breathing", 1, 150),
        card("sanctuary", 1, 200),
        card("feast", 1, 250),
        card("swiftness", 1, 250),
        card("beast_salamander", 1, 350),
        card("beast_falcon", 1, 400),
        card("beast_wolf", 1, 400),
        card("cleanse", 1, 400),
        card("insight", 1, 450),
        card("ender_bag", 1, 500),
        card("return", 1, 500),
        card("beast_ox", 1, 600),
        card("beast_turtle", 1, 700),
        card("beast_bear", 1, 900),
        card("second_wind", 1, 900),
        card("repair", 1, 1200),
        card("beast_smoke", 1, 1500),
        card("ward", 1, 1500),
        card("beast_chimera", 1, 2000),
        card("cosmetic_fireworks", 1, 100),
        card("cosmetic_petals", 1, 250),
        card("cosmetic_hero", 1, 350),
        card("cosmetic_radiance", 1, 350),
        card("cosmetic_crown", 1, 800)
    );

    /** Lo que Naipe compra: cualquier carta de las suyas, a una cuarta parte, y las que no vende, que son las mejores. */
    private static final List<ShopEntry> NAIPE_VENTA = naipeBuys();

    private static List<ShopEntry> naipeBuys() {
        List<ShopEntry> out = new java.util.ArrayList<>(List.of(
                card("breath", 1, 1200), card("beast_phoenix", 1, 1200), card("beast_guardian", 1, 700), card("mirror", 1, 700),
                card("lesson", 1, 700)));
        for (ShopEntry e : NAIPE) out.add(new ShopEntry(e.stack().copy(), Math.max(1, e.basePriceJenny() / 4), e.minRepAssoc()));
        return List.copyOf(out);
    }

    private static ShopEntry card(String id, int count, int price) {
        return new ShopEntry(new ItemStack(ModItems.UTILITY_CARDS.get(id).get(), count), price, Integer.MIN_VALUE);
    }

    public static List<ShopEntry> forVendor(String vendorId) {
        return switch (vendorId == null ? "" : vendorId) {
            case "comerciante", "ambulante", "caravana" -> COMERCIANTE;
            case "tematico" -> TEMATICO;
            case "mercado_negro" -> MERCADO_NEGRO;
            case "naipe" -> NAIPE;
            default -> List.of();
        };
    }

    /** Por reputación; el mercado negro también se abre al salvar la subasta (arco 2). */
    public static boolean isUnlocked(String vendorId, ShopEntry entry, INenCapability cap) {
        return entry.isUnlocked(cap.getReputationAssociation())
                || "mercado_negro".equals(vendorId) && UnderworldStory.hasMarketAccess(cap);
    }

    public static List<ShopEntry> sellListFor(String vendorId) {
        return switch (vendorId == null ? "" : vendorId) {
            case "comerciante", "ambulante", "caravana", "tematico", "mercado_negro" -> VENTA;
            case "naipe" -> NAIPE_VENTA;
            default -> List.of();
        };
    }

    /**
     * Lo que cuesta de verdad: rebaja la reputación, y sube o baja lo que se diga de ti estos días. Una caravana salvada lo deja a mitad
     * de lo que vale: esa rebaja no se suma a las otras, o comprar y vender daría dinero.
     */
    public static int price(String vendorId, ShopEntry entry, INenCapability cap, long now) {
        double price = entry.finalPrice(cap.getReputationAssociation()) * cap.talk().price(now);
        if ("caravana".equals(vendorId)) price = Math.min(price, entry.basePriceJenny() * NenConfig.COMMON.happenCaravanPrice.get());
        return Math.max(1, (int) Math.round(price));
    }

    /** Ejecutado en el servidor cuando el cliente pulsa «Comprar». */
    public static void handleBuy(ServerPlayer player, String vendorId, int slot) {
        List<ShopEntry> catalog = forVendor(vendorId);
        if (slot < 0 || slot >= catalog.size()) return;

        ShopEntry entry = catalog.get(slot);
        var cap = NenCapabilityProvider.get(player);
        // El precio de amigo solo lo hace quien lo debe, y mientras esté.
        if ("caravana".equals(vendorId) && !Happenings.canBargain(player)) vendorId = "comerciante";

        if (!isUnlocked(vendorId, entry, cap)) {
            player.displayClientMessage(
                Component.translatable("shop.myhunterxh.no_reputation"), true);
            return;
        }

        int price = price(vendorId, entry, cap, player.level().getGameTime());
        if (cap.getJenny() < price) {
            player.displayClientMessage(
                Component.translatable("shop.myhunterxh.no_jenny", price), true);
            return;
        }

        cap.addJenny(-price);
        ItemStack toGive = entry.stack().copy();
        if (!player.getInventory().add(toGive)) {
            player.drop(toGive, false);
        }
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(
            Component.translatable("shop.myhunterxh.bought", price), true);
    }

    /** Ejecutado en el servidor cuando el cliente pulsa «Vender». Vende una unidad del artículo. */
    public static void handleSell(ServerPlayer player, String vendorId, int slot) {
        List<ShopEntry> sellList = sellListFor(vendorId);
        if (slot < 0 || slot >= sellList.size()) return;

        ShopEntry entry = sellList.get(slot);
        int needed = entry.stack().getCount();
        int have = player.getInventory().countItem(entry.stack().getItem());
        if (have < needed) {
            player.displayClientMessage(
                Component.translatable("shop.myhunterxh.nothing_to_sell", entry.stack().getHoverName()), true);
            return;
        }

        removeItems(player, entry.stack().getItem(), needed);
        var cap = NenCapabilityProvider.get(player);
        int payout = entry.basePriceJenny();
        cap.addJenny(payout);
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(
            Component.translatable("shop.myhunterxh.sold", payout), true);
    }

    private static void removeItems(ServerPlayer player, net.minecraft.world.item.Item item, int count) {
        var inv = player.getInventory();
        int remaining = count;
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
    }
}
