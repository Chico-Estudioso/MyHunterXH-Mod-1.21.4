package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.shu.ShuCategory;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * <b>Emblema de Shu</b> de una categoría. Se obtiene al dominar (usar mucho) las aplicaciones de esa
 * categoría. Guarda la categoría en su componente de datos. Reuniendo varios emblemas se fabrica un
 * <b>Sello de Shu</b> (impregnación permanente).
 */
public class ShuEmblemItem extends Item {

    private static final String TAG_CAT = "ShuCategory";

    public ShuEmblemItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(ShuCategory category, int count) {
        ItemStack stack = new ItemStack(ModItems.SHU_EMBLEM.get(), count);
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_CAT, category.key());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    /** Categoría del emblema, o {@code null} si no la tiene. */
    public static ShuCategory categoryOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        return ShuCategory.byKey(data.copyTag().getString(TAG_CAT));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        ShuCategory cat = categoryOf(stack);
        if (cat != null) {
            tooltip.add(Component.translatable("item.myhunterxh.shu_emblem.of",
                    Component.translatable(cat.displayKey())));
        }
    }
}
