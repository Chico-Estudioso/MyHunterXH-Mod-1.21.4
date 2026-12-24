package com.myhunterxh.items;

import com.myhunterxh.hunt.Grade;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/** La letra que llevan las piezas de caza y el equipo hecho con ellas. */
public final class HuntGrade {

    static final String KEY = "HuntGrade";

    private HuntGrade() {}

    /** La letra de un objeto, o null si no lleva. */
    public static Grade of(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null || !data.contains(KEY) ? null : Grade.of(data.copyTag().getByte(KEY));
    }

    public static void set(ItemStack stack, Grade grade) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putByte(KEY, (byte) grade.ordinal()));
    }

    static void line(ItemStack stack, List<Component> tooltip) {
        Grade grade = of(stack);
        if (grade != null) {
            tooltip.add(Component.translatable("hunt.myhunterxh.grade", Component.literal(grade.name()).withColor(grade.color))
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    static Component colored(Component name, ItemStack stack) {
        Grade grade = of(stack);
        return grade == null ? name : name.copy().withColor(grade.color);
    }
}
