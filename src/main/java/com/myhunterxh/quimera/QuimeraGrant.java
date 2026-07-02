package com.myhunterxh.quimera;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Entrega de la <b>Mesa de Alquimia</b> (Ciencia Quimera) al desbloquear los Hatsus.
 *
 * <p><b>Placeholder inicial</b>: se concede una única vez cuando el jugador tiene su primer Hatsu
 * aprendido (proxy de "has desbloqueado el árbol de Hatsus"). Cuando exista la etapa formal de
 * desbloqueo del árbol, basta mover esta condición ahí. Se marca con un flag en el mapa de usos
 * de habilidad para no repetir la entrega.
 */
public final class QuimeraGrant {

    private static final String FLAG = "quimera_table_granted";

    private QuimeraGrant() {}

    /** Comprueba y concede la mesa una sola vez. Devuelve true si concedió algo (para sincronizar). */
    public static boolean check(ServerPlayer player, INenCapability cap) {
        if (!cap.isNenUnlocked() || cap.getLearnedHatsu().isEmpty()) return false;
        if (cap.getAbilityUsage(FLAG) > 0) return false;

        cap.incrementAbilityUsage(FLAG);
        ItemStack table = new ItemStack(ModBlocks.ALCHEMY_TABLE_ITEM.get());
        if (!player.getInventory().add(table)) player.drop(table, false);
        player.displayClientMessage(Component.translatable("quimera.myhunterxh.table_granted"), true);
        return true;
    }
}
