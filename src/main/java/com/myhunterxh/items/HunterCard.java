package com.myhunterxh.items;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.List;

/**
 * Tarjeta de Cazador: prueba de haber superado el examen. Al inspeccionarla muestra
 * el rango, nivel y tipo de Nen del portador.
 */
public class HunterCard extends Item {

    public HunterCard(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            com.myhunterxh.client.ClientScreenOpener.openHunterCard();
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7[Clic derecho para ver tu expediente]"));
        tooltip.add(Component.translatable("item.myhunterxh.hunter_card.desc"));
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        INenCapability cap = player.getData(ModCapabilities.NEN);
        if (cap == null || !cap.isNenUnlocked()) {
            tooltip.add(Component.literal("§7Sin licencia de Cazador"));
            return;
        }
        tooltip.add(Component.literal("§6Rango: §f" + cap.getHunterRank().getDisplayName()));
        tooltip.add(Component.literal("§6Nivel: §f" + cap.getHunterLevel()));
        tooltip.add(Component.literal("§6Tipo de Nen: §f"
                + Component.translatable("nen.myhunterxh.type." + cap.getNenType().name().toLowerCase()).getString()));
        tooltip.add(Component.literal("§6XP: §f" + cap.getHunterXP()));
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
