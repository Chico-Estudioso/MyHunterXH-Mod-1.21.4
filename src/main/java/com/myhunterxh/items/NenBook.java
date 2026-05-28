package com.myhunterxh.items;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.NenType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * NenBook: libro de Nen personalizado segun el tipo del jugador. El tipo se guarda en
 * los datos personalizados del stack.
 *
 * TODO: cuando exista Patchouli para 1.21.4, abrir el libro {@code nen_guide} en
 * {@code use()} (los recursos ya estan en assets/myhunterxh/patchouli_books/nen_guide).
 */
public class NenBook extends Item {

    private static final String TAG_TYPE = "NenType";

    /** Id del futuro libro Patchouli (assets/myhunterxh/patchouli_books/nen_guide). */
    public static final ResourceLocation BOOK_ID = MyHunterXH.id("nen_guide");

    public NenBook(Properties properties) {
        super(properties);
    }

    /** Crea un NenBook etiquetado con el tipo de Nen indicado. */
    public static ItemStack createFor(NenType type) {
        ItemStack stack = new ItemStack(ModItems.NEN_BOOK.get());
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_TYPE, type.getSerialName());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static NenType getType(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return NenType.ENHANCER;
        return NenType.byName(data.copyTag().getString(TAG_TYPE));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        NenType type = getType(stack);
        tooltip.add(Component.translatable("nen.myhunterxh.type." + type.getSerialName()));
        tooltip.add(Component.literal(type.getFlavor()));
    }
}
