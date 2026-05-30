package com.myhunterxh.shop;

import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Catálogos de las tiendas del mod. Los items de mayor calidad exigen
 * reputación con la Asociación de Cazadores. Mayor reputación → mayor descuento.
 */
public final class ShopCatalog {

    private ShopCatalog() {}

    /** Catálogo del Comerciante Ambulante. */
    public static final List<ShopEntry> COMERCIANTE = List.of(
        new ShopEntry(new ItemStack(Items.BREAD, 8),                  50, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(Items.COOKED_BEEF, 4),           120, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(Items.GOLDEN_APPLE),              300, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(Items.IRON_SWORD),                250, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(Items.IRON_CHESTPLATE),           400, Integer.MIN_VALUE),
        new ShopEntry(new ItemStack(Items.EXPERIENCE_BOTTLE, 5),     450, 50),
        new ShopEntry(new ItemStack(Items.DIAMOND_SWORD),             900, 100),
        new ShopEntry(new ItemStack(Items.DIAMOND_CHESTPLATE),       1100, 100),
        new ShopEntry(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE),   2200, 150),
        new ShopEntry(new ItemStack(Items.NETHERITE_INGOT),          2800, 200)
    );

    public static List<ShopEntry> forVendor(String vendorId) {
        return "comerciante".equals(vendorId) ? COMERCIANTE : List.of();
    }

    /** Ejecutado en el servidor cuando el cliente pulsa «Comprar». */
    public static void handleBuy(ServerPlayer player, String vendorId, int slot) {
        List<ShopEntry> catalog = forVendor(vendorId);
        if (slot < 0 || slot >= catalog.size()) return;

        ShopEntry entry = catalog.get(slot);
        var cap = NenCapabilityProvider.get(player);
        int repAssoc = cap.getReputationAssociation();

        if (!entry.isUnlocked(repAssoc)) {
            player.displayClientMessage(
                Component.literal("§cNecesitas más reputación con la Asociación de Cazadores."), true);
            return;
        }

        int price = entry.finalPrice(repAssoc);
        if (cap.getJenny() < price) {
            player.displayClientMessage(
                Component.literal("§cNo tienes suficiente Jenny (necesitas " + price + ")."), true);
            return;
        }

        cap.addJenny(-price);
        ItemStack toGive = entry.stack().copy();
        if (!player.getInventory().add(toGive)) {
            player.drop(toGive, false);
        }
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(
            Component.literal("§aComprado por " + price + " Jenny."), true);
    }
}
