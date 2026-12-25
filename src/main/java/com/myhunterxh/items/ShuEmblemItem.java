package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.shu.ShuCategory;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    /** Clic derecho: reúne 4 emblemas de categorías distintas del inventario para forjar un Sello. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        Inventory inv = player.getInventory();
        Map<String, Integer> byCategory = new LinkedHashMap<>(); // categoria -> primer slot
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof ShuEmblemItem) {
                ShuCategory c = categoryOf(s);
                if (c != null) byCategory.putIfAbsent(c.key(), i);
            }
        }
        if (byCategory.size() < 4) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("shu.myhunterxh.seal_need_emblems"), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        if (!level.isClientSide()) {
            int consumed = 0;
            for (int slot : byCategory.values()) {
                inv.getItem(slot).shrink(1);
                if (++consumed >= 4) break;
            }
            ItemStack seal = new ItemStack(ModItems.SHU_SEAL.get());
            if (!player.getInventory().add(seal)) player.drop(seal, false);
            level.playSound(null, player.blockPosition(),
                    ModSounds.vanilla("block.beacon.activate"), SoundSource.PLAYERS, 0.8F, 1.4F);
            player.displayClientMessage(Component.translatable("shu.myhunterxh.seal_forged"), true);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        ShuCategory cat = categoryOf(stack);
        if (cat != null) {
            tooltip.add(Component.translatable("item.myhunterxh.shu_emblem.of",
                    Component.translatable(cat.displayKey())));
        }
        tooltip.add(Component.translatable("item.myhunterxh.shu_emblem.combine"));
    }
}
