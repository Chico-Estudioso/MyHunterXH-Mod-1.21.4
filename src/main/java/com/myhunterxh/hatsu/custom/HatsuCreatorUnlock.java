package com.myhunterxh.hatsu.custom;

import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Desbloqueo del <b>Creador de Hatsus</b> y de sus slots. El Creador se abre tras vencer a los <b>3
 * primeros jefes de Greed Island</b> (illumi, hisoka, razor). Los slots de Hatsu propio crecen con el
 * nivel de Cazador: 1 al desbloquear, 2 a nivel 8, 3 a nivel 16.
 */
public final class HatsuCreatorUnlock {

    private HatsuCreatorUnlock() {}

    public static boolean isUnlocked(INenCapability cap) {
        return cap != null
                && cap.hasDefeatedBoss("illumi")
                && cap.hasDefeatedBoss("hisoka")
                && cap.hasDefeatedBoss("razor");
    }

    /** Slots de Hatsu propio disponibles (0 si el Creador no está desbloqueado). */
    public static int slotsFor(INenCapability cap) {
        if (!isUnlocked(cap)) return 0;
        int lvl = cap.getHunterLevel();
        return 1 + (lvl >= 8 ? 1 : 0) + (lvl >= 16 ? 1 : 0);
    }

    /** Ajusta los slots según desbloqueo/nivel. Devuelve true si cambió (para sincronizar). */
    public static boolean update(ServerPlayer player, INenCapability cap) {
        // El primer hueco está siempre abierto. Sin este mínimo se avisaba al cliente en cada pasada, sin que cambiara nada.
        int want = Math.max(1, slotsFor(cap));
        int have = cap.getCustomHatsuSlots();
        if (want == have) return false;
        cap.setCustomHatsuSlots(want);
        if (want > have) {
            player.displayClientMessage(Component.translatable("hatsu.myhunterxh.custom.slot_unlocked"), false);
        }
        return true;
    }
}
