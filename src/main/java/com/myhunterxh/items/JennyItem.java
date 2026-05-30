package com.myhunterxh.items;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Moneda del mundo HxH. Recompensa de misiones, se usa en tiendas de NPCs. */
public class JennyItem extends Item {

    public JennyItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7La moneda oficial de la Asociación de Cazadores."));
        tooltip.add(Component.literal("§7Se obtiene completando misiones y se gasta en NPCs."));
    }
}
