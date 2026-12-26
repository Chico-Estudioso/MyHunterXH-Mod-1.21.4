package com.myhunterxh.company;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BannerPatternLayers;

/**
 * El dibujo del estandarte de un clan: el color de la tela y lo que lleva encima, sacado de un estandarte de Minecraft. Se guarda tal
 * cual, sin abrirlo, para que el clan no necesite los registros del mundo; se abre aquí, cuando hay que enseñarlo o colgarlo.
 */
public record Flag(DyeColor base, BannerPatternLayers patterns) {

    /** Un clan que no ha elegido ninguno. */
    public static final CompoundTag NONE = new CompoundTag();
    /** El morado de siempre, con su rombo dorado. */
    private static final CompoundTag USUAL = usual();

    private static CompoundTag usual() {
        CompoundTag tag = new CompoundTag();
        tag.putString("base", "purple");
        ListTag layers = new ListTag();
        for (String[] l : new String[][] {{"rhombus", "yellow"}, {"circle", "purple"}, {"flower", "yellow"}, {"border", "yellow"}}) {
            CompoundTag layer = new CompoundTag();
            layer.putString("pattern", "minecraft:" + l[0]);
            layer.putString("color", l[1]);
            layers.add(layer);
        }
        tag.put("patterns", layers);
        return tag;
    }

    /** Lo que hay que guardar de ese estandarte. */
    public static CompoundTag of(ItemStack stack, HolderLookup.Provider registries) {
        if (!(stack.getItem() instanceof BannerItem banner)) return NONE;
        CompoundTag tag = new CompoundTag();
        tag.putString("base", banner.getColor().getSerializedName());
        BannerPatternLayers.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), stack.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY))
                .result().ifPresent(t -> tag.put("patterns", t));
        return tag;
    }

    /** Lo que dice ese guardado. Un motivo que ya no existe (de un mod que se ha quitado) deja la tela lisa. */
    public static Flag open(CompoundTag saved, HolderLookup.Provider registries) {
        CompoundTag tag = saved.isEmpty() ? USUAL : saved;
        return new Flag(DyeColor.byName(tag.getString("base"), DyeColor.PURPLE), !tag.contains("patterns") ? BannerPatternLayers.EMPTY
                : BannerPatternLayers.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("patterns")).result().orElse(BannerPatternLayers.EMPTY));
    }

    /** Como objeto: lo que se enseña y lo que se cuelga. */
    public ItemStack stack() {
        ItemStack stack = new ItemStack(BannerBlock.byColor(base));
        stack.set(DataComponents.BANNER_PATTERNS, patterns);
        return stack;
    }

    /** El que va en la pared. */
    public Block wall() { return BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(base.getSerializedName() + "_wall_banner")); }
}
