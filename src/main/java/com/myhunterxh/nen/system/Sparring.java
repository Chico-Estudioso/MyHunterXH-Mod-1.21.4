package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Registro de duelos de sparring (no letales) en curso. La logica de cada combate vive en
 * el mentor; este registro solo permite al manejador de dano saber si un jugador esta en
 * sparring (para limitar el dano y que nadie muera). Solo servidor, ambito de un servidor.
 */
public final class Sparring {

    private static final Set<UUID> SPARRING_PLAYERS = new HashSet<>();

    private Sparring() {}

    public static void add(UUID playerId) { SPARRING_PLAYERS.add(playerId); }
    public static void remove(UUID playerId) { SPARRING_PLAYERS.remove(playerId); }
    public static boolean isSparring(Player player) { return SPARRING_PLAYERS.contains(player.getUUID()); }

    /** Health a la que un combatiente se considera KO (fraccion de su vida maxima). */
    public static float koThreshold(LivingEntity entity) {
        return entity.getMaxHealth() * NenConfig.COMMON.sparKoHealthFraction.get().floatValue();
    }

    /**
     * Limita el dano entrante para que el combatiente nunca muera durante un sparring:
     * deja siempre al menos 1 de vida. Devuelve el dano permitido.
     */
    public static float clampNonLethal(LivingEntity entity, float amount) {
        float maxAllowed = Math.max(0.0F, entity.getHealth() - 1.0F);
        return Math.min(amount, maxAllowed);
    }
}
