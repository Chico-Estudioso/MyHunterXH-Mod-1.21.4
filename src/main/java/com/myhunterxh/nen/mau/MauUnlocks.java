package com.myhunterxh.nen.mau;

import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Desbloqueo de las Maus (触) <b>nuevas</b> (las diseñadas aparte). Es el <b>gancho</b> que llama
 * a {@link INenCapability#unlockMau(String)}.
 *
 * <p>La Mau <b>por defecto de tu tipo</b> ya está disponible al conseguir el Nen; las Maus
 * <b>nuevas</b> se conceden al <b>desbloquear el Árbol de Hatsus</b> (mismo hito que la Mesa de
 * Alquimia).
 */
public final class MauUnlocks {

    /** Maus nuevas que se conceden al desbloquear el Árbol de Hatsus. */
    private static final String[] EXAMPLE_MAUS = { "aura_nova", "vacuum_step" };

    private MauUnlocks() {}

    /** Comprueba y concede desbloqueos. Devuelve true si cambió algo (para sincronizar). */
    public static boolean check(ServerPlayer player, INenCapability cap) {
        if (!cap.isNenUnlocked() || !cap.isHatsuTreeUnlocked()) return false;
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
        // Provisional (hasta que la Ciencia Quimera lo conceda formalmente): desbloquea el Mau
        // <b>Quimera</b> (el "default mejorado") de TU propio tipo, para poder probarlo ya.
        String quimera = cap.getNenType().getSerialName() + "_quimera";
        if (MauRegistry.exists(quimera) && !cap.getUnlockedMaus().contains(quimera)) {
            cap.unlockMau(quimera);
            player.displayClientMessage(
                    Component.translatable("mau.myhunterxh.unlocked",
                            Component.translatable("mau.myhunterxh." + quimera)), true);
            changed = true;
        }
        return changed;
    }
}
