package com.myhunterxh.items;

import com.myhunterxh.mission.HunterContracts;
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

/**
 * Ordenador de Cazador: al usarlo (clic derecho) abre la GUI de contratos categorizados
 * ({@code HunterComputerScreen}) si el portador es un Cazador examinado. La logica corre
 * en servidor: {@link HunterContracts#open} envia el paquete de apertura.
 */
public class HunterComputerItem extends Item {

    public HunterComputerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            HunterContracts.open(sp);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.myhunterxh.hunter_computer.use"));
        Lore.add(tooltip, Component.translatable("item.myhunterxh.hunter_computer.desc"));
    }
}
