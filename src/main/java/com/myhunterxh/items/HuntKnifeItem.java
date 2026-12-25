package com.myhunterxh.items;

import com.myhunterxh.client.ClientScreenOpener;
import com.myhunterxh.hunt.Trails;
import com.myhunterxh.hunt.Trick;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Cuchillo para sacar las partes de una presa. Al aire, abre el cuaderno de caza. */
public class HuntKnifeItem extends Item {

    private final double steady;

    /** @param steady lo que ensancha las zonas buenas de los minijuegos (0.2 = un 20 %) */
    public HuntKnifeItem(double steady, Properties properties) {
        super(properties);
        this.steady = steady;
    }

    public double steady() { return steady; }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown() && Trick.has(player, Trick.RASTRO)) {
            if (player instanceof ServerPlayer p) {
                Trails.follow(p);
                p.getCooldowns().addCooldown(p.getItemInHand(hand), Trails.REST_TICKS);
            }
            return InteractionResult.SUCCESS;
        }
        if (level.isClientSide()) ClientScreenOpener.openHuntBook();
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        if (steady > 0) {
            Lore.add(tooltip, Component.translatable("hunt.myhunterxh.steady", Math.round(steady * 100)).withStyle(ChatFormatting.GREEN));
        }
        Lore.add(tooltip, Component.translatable("hunt.myhunterxh.knife_use").withStyle(ChatFormatting.GRAY));
        Lore.add(tooltip, Component.translatable("hunt.myhunterxh.knife_book").withStyle(ChatFormatting.GRAY));
    }
}
