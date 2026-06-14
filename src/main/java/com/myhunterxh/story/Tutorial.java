package com.myhunterxh.story;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;

/**
 * Avisos de Gon "una sola vez" (Fase 10.5+): cuando el jugador desbloquea/usa algo por primera
 * vez, Gon le orienta. Dedup transitorio por sesión de servidor (si reinicia, puede repetirse;
 * suficiente para una guía de aprendizaje).
 */
public final class Tutorial {

    private Tutorial() {}

    private static final Set<String> SEEN = new HashSet<>();

    /** Envía {@code msg} una sola vez por jugador y clave. */
    public static void once(ServerPlayer player, String key, String msg) {
        if (player == null) return;
        if (SEEN.add(player.getStringUUID() + "|" + key)) {
            player.sendSystemMessage(Component.literal(msg));
        }
    }
}
