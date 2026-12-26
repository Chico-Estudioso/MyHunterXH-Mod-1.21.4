package com.myhunterxh.items;

import com.myhunterxh.robe.Robes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Una túnica sin pintar. Al usarla se queda para siempre en el vestuario, y se abre el taller. Con una ya puesta solo abre el taller. */
public class RobeItem extends DescribedItem {

    public RobeItem(Properties properties) {
        super(() -> Component.translatable("item.myhunterxh.hunter_robe.desc"), properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p && Robes.give(p)) {
            player.getItemInHand(hand).shrink(1);
            p.displayClientMessage(Component.translatable("robe.myhunterxh.first"), true);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}
