package com.myhunterxh.nen.mau;

import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Desbloqueo de las Maus (触) <b>nuevas</b> (las diseñadas aparte). Es el <b>gancho</b> que llama
 * a {@link INenCapability#unlockMau(String)}.
 *
 * <p><b>Placeholder inicial</b>: de momento concede las Maus de ejemplo en cuanto tienes el Nen
 * desbloqueado, para que el sistema y la GUI sean demostrables. El <b>gating real por eventos
 * concretos</b> (hitos, gacha, etc.) se cableará más adelante — basta cambiar esta comprobación.
 */
public final class MauUnlocks {

    /** Maus nuevas que se conceden como ejemplo. */
    private static final String[] EXAMPLE_MAUS = { "aura_nova", "vacuum_step" };

    private MauUnlocks() {}

    /** Comprueba y concede desbloqueos. Devuelve true si cambió algo (para sincronizar). */
    public static boolean check(ServerPlayer player, INenCapability cap) {
        if (!cap.isNenUnlocked()) return false;
        boolean changed = false;
        for (String id : EXAMPLE_MAUS) {
            if (MauRegistry.exists(id) && !cap.getUnlockedMaus().contains(id)) {
                cap.unlockMau(id);
                player.displayClientMessage(
                        Component.translatable("mau.myhunterxh.unlocked",
                                Component.translatable("mau.myhunterxh." + id)), true);
                changed = true;
            }
        }
        return changed;
    }
}
