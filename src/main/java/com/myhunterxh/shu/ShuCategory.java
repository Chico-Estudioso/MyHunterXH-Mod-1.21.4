package com.myhunterxh.shu;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;
import java.util.function.Predicate;

/**
 * Categoría de ítem para las aplicaciones de Shu. Cubre herramientas y armas (algunas por tag,
 * otras por item concreto). De momento solo PICKAXE/SWORD/AXE tienen aplicaciones; el resto quedan
 * preparadas para diseñarles apps más adelante.
 */
public enum ShuCategory {
    PICKAXE(s -> s.is(ItemTags.PICKAXES)),
    SWORD(s -> s.is(ItemTags.SWORDS)),
    AXE(s -> s.is(ItemTags.AXES)),
    SHOVEL(s -> s.is(ItemTags.SHOVELS)),
    HOE(s -> s.is(ItemTags.HOES)),
    FISHING_ROD(s -> s.is(Items.FISHING_ROD)),
    BOW(s -> s.is(Items.BOW) || s.is(Items.CROSSBOW)),
    TRIDENT(s -> s.is(Items.TRIDENT)),
    MACE(s -> s.is(Items.MACE));

    private final Predicate<ItemStack> matcher;

    ShuCategory(Predicate<ItemStack> matcher) { this.matcher = matcher; }

    public boolean matches(ItemStack stack) { return !stack.isEmpty() && matcher.test(stack); }

    /** Categoría de un stack, o {@code null} si no encaja en ninguna. */
    public static ShuCategory of(ItemStack stack) {
        for (ShuCategory c : values()) if (c.matches(stack)) return c;
        return null;
    }

    /** Clave estable (para capability/lang): "pickaxe", "sword", ... */
    public String key() { return name().toLowerCase(Locale.ROOT); }

    public static ShuCategory byKey(String key) {
        for (ShuCategory c : values()) if (c.key().equals(key)) return c;
        return null;
    }

    public String displayKey() { return "shu.myhunterxh.category." + key(); }

    /** Herramienta de trabajo, y no arma: en estas caben dos usos a la vez con el cuarto renacer. */
    public boolean isTool() {
        return switch (this) {
            case PICKAXE, AXE, SHOVEL, HOE, FISHING_ROD -> true;
            default -> false;
        };
    }

    /** Dónde se guarda el segundo uso. */
    public String secondKey() { return key() + "+"; }

    /** True si esta categoría ya tiene aplicaciones diseñadas. */
    public boolean hasApps() { return !ShuApp.forCategory(this).isEmpty(); }
}
