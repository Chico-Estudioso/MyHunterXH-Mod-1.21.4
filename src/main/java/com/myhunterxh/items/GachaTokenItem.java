package com.myhunterxh.items;

import com.myhunterxh.network.OpenGachaPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Ficha de Gacha: moneda del Gacha de Nen. Clic derecho abre la GUI del Gacha (donde se tira,
 * gastando fichas, para desbloquear Maus extra de tu tipo). La sueltan mentores/jefes.
 */
public class GachaTokenItem extends Item {

    public GachaTokenItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayer(sp, new OpenGachaPacket());
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.myhunterxh.gacha_token.use"));
        tooltip.add(Component.translatable("item.myhunterxh.gacha_token.use2"));
    }
}
