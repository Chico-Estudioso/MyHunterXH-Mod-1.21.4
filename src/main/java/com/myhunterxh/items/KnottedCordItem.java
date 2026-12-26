package com.myhunterxh.items;

import com.myhunterxh.expedition.Expedition;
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

/** La cuerda con la que contaba Beyra: abre el mapa y, en el Continente, deja viajar desde cualquier sitio ({@code expedition/ActFour}). */
public class KnottedCordItem extends Item {

    public KnottedCordItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p) Expedition.openMap(p);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Lore.add(tooltip, Component.translatable("item.myhunterxh.knotted_cord.desc"));
    }
}
