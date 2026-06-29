package com.myhunterxh.card;

import net.minecraft.server.level.ServerPlayer;

/**
 * Efecto enchufable de una carta de utilidad: se ejecuta cuando el jugador la usa (desde el Libro).
 * Devuelve true si se aplicó (y por tanto la carta debe consumirse), false si no se pudo.
 */
@FunctionalInterface
public interface CardEffect {
    boolean apply(ServerPlayer player);
}
