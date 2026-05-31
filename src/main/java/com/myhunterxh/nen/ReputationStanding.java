package com.myhunterxh.nen;

import com.myhunterxh.common.config.NenConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Rango social del jugador segun su reputacion con la Asociacion de Cazadores.
 * Los umbrales viven en {@link NenConfig} (seccion reputation). Se usa tanto en
 * el servidor (avisos al cruzar un umbral) como en el cliente (etiqueta del tablon).
 */
public final class ReputationStanding {

    public enum Standing { DESCONOCIDO, RECONOCIDO, RESPETADO, LEYENDA }

    private ReputationStanding() {}

    /** Rango social derivado de la reputacion con la Asociacion. */
    public static Standing of(int assocRep) {
        NenConfig c = NenConfig.COMMON;
        if (assocRep >= c.repStandingLegend.get()) return Standing.LEYENDA;
        if (assocRep >= c.repStandingRespected.get()) return Standing.RESPETADO;
        if (assocRep >= c.repStandingRecognized.get()) return Standing.RECONOCIDO;
        return Standing.DESCONOCIDO;
    }

    public static String label(Standing s) {
        return switch (s) {
            case LEYENDA -> "Leyenda";
            case RESPETADO -> "Respetado";
            case RECONOCIDO -> "Reconocido";
            default -> "Desconocido";
        };
    }

    /** Color ARGB para mostrar la etiqueta del rango social. */
    public static int color(Standing s) {
        return switch (s) {
            case LEYENDA -> 0xFFFFD700;
            case RESPETADO -> 0xFF55FF55;
            case RECONOCIDO -> 0xFF55FFFF;
            default -> 0xFF999999;
        };
    }

    /** Avisa al jugador si su rango social con la Asociacion ha subido. */
    public static void announceIfChanged(ServerPlayer player, int oldRep, int newRep) {
        Standing before = of(oldRep);
        Standing after = of(newRep);
        if (after.ordinal() > before.ordinal()) {
            player.displayClientMessage(Component.literal(
                    "§6La Asociacion de Cazadores ahora te considera: §f" + label(after)), false);
        }
    }
}
