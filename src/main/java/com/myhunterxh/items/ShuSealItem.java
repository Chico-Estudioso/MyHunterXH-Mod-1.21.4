package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.shu.ShuCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * <b>Sello de Shu</b>. Se fabrica reuniendo 4 Emblemas de Shu. Al usarlo (mano principal) con un
 * arma o herramienta compatible en la <b>mano secundaria</b>, impregna esa herramienta con Shu
 * <b>permanente</b> (no expira) y se consume.
 */
public class ShuSealItem extends Item {

    public ShuSealItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(player.getItemInHand(hand));

        ItemStack tool = player.getOffhandItem();
        if (ShuCategory.of(tool) == null) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("shu.myhunterxh.seal_need_tool"), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        if (NenImbuedItem.isPermanent(tool)) {
            return InteractionResultHolder.pass(player.getItemInHand(hand)); // ya sellada
        }

        if (!level.isClientSide()) {
            INenCapability cap = NenCapabilityProvider.get(player);
            NenImbuedItem.imbuePermanent(tool, cap.getNenType());
            player.getItemInHand(hand).shrink(1);
            level.playSound(null, player.blockPosition(),
                    ModSounds.vanilla("block.enchantment_table.use"), SoundSource.PLAYERS, 0.9F, 0.8F);
            player.displayClientMessage(Component.translatable("shu.myhunterxh.seal_applied",
                    tool.getHoverName()), true);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        Lore.add(tooltip, Component.translatable("item.myhunterxh.shu_seal.desc"));
    }
}
