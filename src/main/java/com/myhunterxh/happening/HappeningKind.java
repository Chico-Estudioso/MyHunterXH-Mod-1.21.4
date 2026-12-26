package com.myhunterxh.happening;

import com.myhunterxh.common.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** Lo que puede pasar cerca de ti. Uno nuevo es una entrada aquí, su clase, su línea en {@link Happenings#make} y sus textos. */
public enum HappeningKind {
    PREY("prey", 0xFFD98E4A, () -> new ItemStack(ModItems.HUNTING_KNIFE.get())),
    CARAVAN("caravan", 0xFF7FD36B, () -> new ItemStack(Items.CHEST_MINECART)),
    WANTED("wanted", 0xFFFF6B5E, () -> new ItemStack(Items.CROSSBOW)),
    ROCK("rock", 0xFF8FD8FF, () -> new ItemStack(ModItems.RAW_NEN_CRYSTAL.get()));

    public final String id;
    public final int color;
    private final Supplier<ItemStack> icon;

    HappeningKind(String id, int color, Supplier<ItemStack> icon) {
        this.id = id;
        this.color = color;
        this.icon = icon;
    }

    public ItemStack icon() { return icon.get(); }
    public Component title() { return tr(id); }
    public Component desc() { return tr(id + ".desc"); }

    public static Component tr(String key, Object... args) { return Component.translatable("happening.myhunterxh." + key, args); }

    public static @Nullable HappeningKind byId(String id) {
        for (HappeningKind k : values()) if (k.id.equals(id)) return k;
        return null;
    }
}
