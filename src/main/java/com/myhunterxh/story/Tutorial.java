package com.myhunterxh.story;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Avisos de Gon de una sola vez, la primera que se usa algo. Lo ya dicho se guarda con el jugador. */
public final class Tutorial {

    private static final String SEEN = "myhunterxh_tutorial_";

    private Tutorial() {}

    /** Envía {@code msg}, un texto o una clave de {@code lang}, una sola vez por jugador y clave. True si lo acaba de decir. */
    public static boolean once(ServerPlayer player, String key, String msg) {
        if (player == null) return false;
        var saved = player.getPersistentData().getCompound(ServerPlayer.PERSISTED_NBT_TAG);
        if (saved.getBoolean(SEEN + key)) return false;
        saved.putBoolean(SEEN + key, true);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, saved);
        player.sendSystemMessage(msg.startsWith("tutorial.") ? Component.translatable(msg) : Component.literal(msg));
        return true;
    }
}
