package com.myhunterxh.nameless;

import com.myhunterxh.card.CardRarity;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.prestige.Mineral;
import com.myhunterxh.prestige.Pouch;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/** Lo que se cambia por ceniza y se gasta: lo mismo que ya se consigue por otros caminos. */
public enum Goods {
    TOKEN(60),
    CARD(45),
    FINE_CARD(140),
    MINERAL(80);

    public final String id = "goods_" + name().toLowerCase(Locale.ROOT);
    public final int price;

    Goods(int price) { this.price = price; }

    public Component label() { return Component.translatable("nameless.myhunterxh." + id); }
    public Component text() { return Component.translatable("nameless.myhunterxh." + id + ".text"); }

    /** Lo que se ve en la lista. */
    public ItemStack icon() {
        return new ItemStack(switch (this) {
            case TOKEN -> ModItems.GACHA_TOKEN.get();
            case CARD -> ModItems.CARD_SWIFTNESS.get();
            case FINE_CARD -> ModItems.CARD_SECOND_WIND.get();
            case MINERAL -> ModItems.MINERALS.values().iterator().next().get();
        });
    }

    /** Lo entrega. Devuelve qué ha tocado. */
    Component hand(ServerPlayer p) {
        if (this == CARD || this == FINE_CARD) return Ashes.card(p, this == CARD ? CardRarity.F : CardRarity.B);
        ItemStack stack = icon();
        if (this == MINERAL) { // uno de los que ya conoce: de los prestigios por los que ha pasado
            int reached = Math.max(1, NenCapabilityProvider.get(p).innate().rebirths());
            Mineral[] known = java.util.Arrays.stream(Mineral.values()).filter(m -> m.prestige <= reached && ModItems.MINERALS.containsKey(m)).toArray(Mineral[]::new);
            stack = new ItemStack(ModItems.MINERALS.get(known[p.getRandom().nextInt(known.length)]).get(), 2);
        }
        Component name = Component.literal(stack.getCount() + " × ").append(stack.getHoverName());
        Pouch.give(p, stack);
        return name;
    }

    public static Goods byId(String id) {
        for (Goods g : values()) if (g.id.equals(id)) return g;
        return null;
    }
}
