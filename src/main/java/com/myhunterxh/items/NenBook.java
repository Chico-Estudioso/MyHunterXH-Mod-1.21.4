package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.NenType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * NenBook: libro de Nen personalizado segun el tipo del jugador. El tipo se guarda en
 * los datos personalizados del stack. Al usarlo abre el libro guia (GUI propia):
 * Patchouli añadiría una dependencia más.
 */
public class NenBook extends Item {

    private static final String TAG_TYPE = "NenType";

    public NenBook(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            com.myhunterxh.client.ClientScreenOpener.openGuide(getType(player.getItemInHand(hand)));
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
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
