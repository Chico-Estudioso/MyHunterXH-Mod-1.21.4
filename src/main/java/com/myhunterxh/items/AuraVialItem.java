package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.NenType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * Vial de aura de la Ciencia Quimera. Guarda en su componente de datos el <b>tipo de aura</b>
 * (nombre serializado del {@link NenType}). Los viales sin tipo son "vacíos". Ciertas recetas
 * exigen viales de un tipo concreto.
 */
public class AuraVialItem extends Item {

    private static final String TAG_TYPE = "AuraType";

    public AuraVialItem(Properties properties) {
        super(properties);
    }

    /** Crea {@code count} viales del tipo de aura dado. */
    public static ItemStack create(NenType type, int count) {
        ItemStack stack = new ItemStack(ModItems.AURA_VIAL.get(), count);
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_TYPE, type.getSerialName());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    /** Tipo de aura del vial, o {@link NenType#UNKNOWN} si está vacío. */
    public static NenType typeOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return NenType.UNKNOWN;
        return NenType.byName(data.copyTag().getString(TAG_TYPE));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        NenType type = typeOf(stack);
        if (type != NenType.UNKNOWN) {
            tooltip.add(Component.translatable("item.myhunterxh.aura_vial.type",
                    Component.translatable("nen.myhunterxh.type." + type.getSerialName())));
        } else {
            tooltip.add(Component.translatable("item.myhunterxh.aura_vial.empty"));
        }
    }
}
