package com.myhunterxh.hatsu.custom;

import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.expedition.Vow;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Cuándo se abre el <b>Creador de Hatsus</b> y cuántos huecos tiene: al vencer a <b>uno</b> de los tres primeros jefes de
 * Greed Island, y con 1 hueco, 2 desde el nivel 8 y 3 desde el 16. Al renacer se cierra hasta volver a vencer a uno.
 */
public final class HatsuCreatorUnlock {

    /** De cuántos jefes, contando desde el primero, vale vencer a cualquiera. */
    private static final int FIRST_BOSSES = 3;

    private HatsuCreatorUnlock() {}

    public static boolean isUnlocked(INenCapability cap) {
        if (cap == null) return false;
        if (cap.expedition().vow() != Vow.NONE) return true; // con el voto es lo que hay, y cumplirlo lo deja abierto
        for (BossDef boss : Bosses.ordered().subList(0, FIRST_BOSSES)) {
            if (cap.hasDefeatedBoss(boss.id())) return true;
        }
        // Quien creó un Hatsu cuando el Creador estaba siempre abierto lo sigue teniendo.
        return !cap.getCustomHatsus().isEmpty() && !cap.innate().isReborn();
    }

    /** Huecos de Hatsu propio (0 si el Creador está cerrado). */
    public static int slotsFor(INenCapability cap) {
        if (!isUnlocked(cap)) return 0;
        if (cap.expedition().vow() != Vow.NONE) return 3;
        int lvl = cap.getHunterLevel();
        return 1 + (lvl >= 8 ? 1 : 0) + (lvl >= 16 ? 1 : 0);
    }

    /** Pone los huecos al día. True si han cambiado (para sincronizar). */
    public static boolean update(ServerPlayer player, INenCapability cap) {
        int want = slotsFor(cap), have = cap.getCustomHatsuSlots();
        if (want == have) return false;
        cap.setCustomHatsuSlots(want);
        if (want > have) {
            player.displayClientMessage(Component.translatable(have == 0
                    ? "hatsu.myhunterxh.custom.creator_open" : "hatsu.myhunterxh.custom.slot_unlocked"), false);
            if (have == 0) player.playNotifySound(ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 0.7F, 1.3F);
        }
        return true;
    }
}
