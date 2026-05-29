package com.myhunterxh.items;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Tarjeta de Cazador: prueba de haber superado el examen. Al inspeccionarla muestra
 * el rango y nivel del portador.
 */
public class HunterCard extends Item {

    public HunterCard(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.myhunterxh.hunter_card.desc"));
    }

    /** Texto de estado del portador para mostrar en pantallas/tooltips dinamicos. */
    public static Component statusOf(Player player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) {
            return Component.literal("Sin licencia de Cazador");
        }
        return Component.literal(cap.getHunterRank().getDisplayName() + " - Nivel " + cap.getHunterLevel());
    }
}
