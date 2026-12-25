package com.myhunterxh.company;

import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Predicate;

/** Los materiales de obra. Salen del Arca y, si no llega, de lo que llevas encima. */
public enum Stock {
    WOOD(List.of(Items.OAK_LOG), s -> s.is(ItemTags.LOGS)),
    STONE(List.of(Items.COBBLESTONE), s -> s.is(ItemTags.STONE_CRAFTING_MATERIALS) || s.is(Items.STONE)),
    IRON(List.of(Items.IRON_INGOT), s -> s.is(Items.IRON_INGOT));

    private final List<Item> stored;
    private final Predicate<ItemStack> counts;

    Stock(List<Item> stored, Predicate<ItemStack> counts) {
        this.stored = stored;
        this.counts = counts;
    }

    public Component label() { return Clan.tr("stock." + name().toLowerCase(java.util.Locale.ROOT)); }
    public Item icon() { return stored.get(0); }

    public static int of(BuildingKind.Cost cost, Stock what) {
        return switch (what) {
            case WOOD -> cost.wood();
            case STONE -> cost.stone();
            case IRON -> cost.iron();
        };
    }

    /** Cuánto hay, entre el Arca y la mochila. */
    public int count(Clan clan, Inventory bag) {
        int n = stored.stream().mapToInt(clan::stock).sum();
        for (ItemStack s : bag.items) if (counts.test(s)) n += s.getCount();
        return n;
    }

    private void spend(Clan clan, Inventory bag, int amount) {
        for (Item i : stored) amount -= clan.take(i, amount);
        for (ItemStack s : bag.items) {
            if (amount <= 0) return;
            if (!counts.test(s)) continue;
            int out = Math.min(amount, s.getCount());
            s.shrink(out);
            amount -= out;
        }
    }

    /** ¿Llega para pagarlo todo? El dinero sale siempre de la caja del clan. */
    public static boolean covers(Clan clan, Inventory bag, BuildingKind.Cost cost) {
        if (clan.jenny < cost.jenny()) return false;
        for (Stock s : values()) if (s.count(clan, bag) < of(cost, s)) return false;
        return true;
    }

    static void pay(Clan clan, Inventory bag, BuildingKind.Cost cost) {
        clan.jenny -= cost.jenny();
        for (Stock s : values()) s.spend(clan, bag, of(cost, s));
    }
}
