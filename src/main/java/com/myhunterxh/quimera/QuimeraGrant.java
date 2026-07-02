package com.myhunterxh.quimera;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Etapa formal de <b>desbloqueo del Árbol de Hatsus</b>. Tras el examen (Nen desbloqueado), aún NO
 * tienes el Árbol: hace falta algo más de progreso ({@link #HATSU_TREE_MIN_LEVEL}). Al alcanzarlo,
 * un mentor te avisa, se marca {@code hatsuTreeUnlocked} (que gatea la tecla H y el aprendizaje de
 * Hatsus) y se te entrega la <b>Mesa de Alquimia</b> (Ciencia Quimera).
 */
public final class QuimeraGrant {

    /** Nivel de Cazador mínimo (tras el examen) para desbloquear el Árbol de Hatsus. */
    public static final int HATSU_TREE_MIN_LEVEL = 3;

    private QuimeraGrant() {}

    /** Comprueba y aplica el desbloqueo una sola vez. Devuelve true si cambió algo (para sincronizar). */
    public static boolean check(ServerPlayer player, INenCapability cap) {
        if (!cap.isNenUnlocked() || cap.isHatsuTreeUnlocked()) return false;
        // Compatibilidad: quien ya progresó (aprendió Hatsus o abrió paraguas) se desbloquea igual.
        boolean grandfathered = !cap.getLearnedHatsu().isEmpty() || !cap.getUnlockedUmbrellas().isEmpty();
        if (!grandfathered && cap.getHunterLevel() < HATSU_TREE_MIN_LEVEL) return false;

        cap.setHatsuTreeUnlocked(true);
        // Aviso de mentor (en chat) + entrega de la Mesa de Alquimia.
        player.displayClientMessage(Component.translatable("hatsu.myhunterxh.tree_unlocked"), false);
        ItemStack table = new ItemStack(ModBlocks.ALCHEMY_TABLE_ITEM.get());
        if (!player.getInventory().add(table)) player.drop(table, false);
        player.displayClientMessage(Component.translatable("quimera.myhunterxh.table_granted"), true);
        return true;
    }
}
