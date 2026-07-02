package com.myhunterxh.shu;

import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Utilidades compartidas de las aplicaciones de Shu. */
public final class ShuEffects {

    private ShuEffects() {}

    /**
     * Aplicación de Shu activa para el ítem que empuña el jugador, o {@code null} si no aplica
     * (no es una categoría, no tiene Shu activo, o no hay app elegida para esa categoría).
     */
    public static ShuApp active(ServerPlayer player, ItemStack stack) {
        return active((Player) player, stack);
    }

    /**
     * Versión válida en ambos lados (la capability va sincronizada), útil p.ej. para la velocidad
     * de minado, que el cliente calcula localmente.
     */
    public static ShuApp active(Player player, ItemStack stack) {
        ShuCategory cat = ShuCategory.of(stack);
        if (cat == null) return null;
        if (!NenImbuedItem.isImbued(stack, player.level().getGameTime())) return null;
        INenCapability cap = NenCapabilityProvider.getOrNull(player);
        if (cap == null) return null;
        ShuApp app = ShuApp.byId(cap.getShuApp(cat.key()));
        return (app != null && app.category() == cat && app.isImplemented()) ? app : null;
    }
}
