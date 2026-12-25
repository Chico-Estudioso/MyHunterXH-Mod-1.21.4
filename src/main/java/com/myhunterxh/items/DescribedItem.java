package com.myhunterxh.items;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Supplier;

/** Un objeto que no hace nada por sí solo, pero dice para qué sirve. */
public class DescribedItem extends Item {

    private final Supplier<Component> text;

    public DescribedItem(Supplier<Component> text, Properties properties) {
        super(properties);
        this.text = text;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        Lore.add(tooltip, text.get().copy().withStyle(ChatFormatting.GRAY));
    }
}
