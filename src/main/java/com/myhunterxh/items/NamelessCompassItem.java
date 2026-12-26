package com.myhunterxh.items;

import com.myhunterxh.nameless.NamelessTrip;
import com.myhunterxh.nameless.Row;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** La Brújula sin Norte: lleva al Sin Nombre y desde ella se hace todo lo demás. No se gasta. */
public class NamelessCompassItem extends Item {

    public NamelessCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p) NamelessTrip.sync(p, Row.of(p) != null && Row.of(p).isChoosing() ? "favor" : "compass");
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Lore.add(tooltip, Component.translatable("item.myhunterxh.nameless_compass.desc"));
    }
}
