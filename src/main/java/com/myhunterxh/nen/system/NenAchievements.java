package com.myhunterxh.nen.system;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.function.ToIntFunction;

/**
 * Logros de Nen (Fase 8, Capa D): hitos que se rastrean solos a partir de metricas del
 * jugador (nivel, record de Ren, victorias de sparring, XP de meditacion, etc.) y otorgan
 * XP de Cazador al cumplirse, una sola vez. La comprobacion se hace en servidor una vez
 * por segundo; los completados se guardan en la capability.
 */
public enum NenAchievements {

    NIVEL_10("nivel_10", "Aprendiz Aventajado", "Alcanza el nivel 10 de Cazador",
            10, 50, INenCapability::getHunterLevel),
    NIVEL_25("nivel_25", "Cazador Hecho", "Alcanza el nivel 25 de Cazador",
            25, 150, INenCapability::getHunterLevel),
    NIVEL_50("nivel_50", "Veterano del Nen", "Alcanza el nivel 50 de Cazador",
            50, 400, INenCapability::getHunterLevel),
    REN_30("ren_30s", "Ren Firme", "Aguanta el Ren 30 segundos seguidos",
            600, 120, INenCapability::getRenRecordTicks, Unit.SECONDS),
    REN_60("ren_60s", "Ren de Hierro", "Aguanta el Ren 60 segundos seguidos",
            1200, 300, INenCapability::getRenRecordTicks, Unit.SECONDS),
    SPAR_5("spar_5", "Alumno Aplicado", "Gana 5 sparrings con mentores",
            5, 100, INenCapability::getSparWins),
    SPAR_25("spar_25", "Maestro del Combate", "Gana 25 sparrings con mentores",
            25, 400, INenCapability::getSparWins),
    MEDIT_500("medit_500", "Mente en Calma", "Acumula 500 de XP meditando",
            500, 100, INenCapability::getMeditationXpTotal),
    MEDIT_2000("medit_2000", "Iluminado", "Acumula 2000 de XP meditando",
            2000, 350, INenCapability::getMeditationXpTotal),
    HATSU_3("hatsu_3", "Repertorio Hatsu", "Aprende 3 técnicas Hatsu",
            3, 150, c -> c.getLearnedHatsu().size()),
    CONTRATOS_10("contratos_10", "Cazador de Contratos", "Completa 10 misiones del tablón",
            10, 200, INenCapability::getMissionsCompleted);

    /** Como se muestra el progreso de la metrica: como recuento o como segundos (ticks/20). */
    public enum Unit { COUNT, SECONDS }

    public final String id;
    public final String title;
    public final String description;
    public final int threshold;
    public final int xpReward;
    private final ToIntFunction<INenCapability> metric;
    private final Unit unit;

    NenAchievements(String id, String title, String description,
                    int threshold, int xpReward, ToIntFunction<INenCapability> metric) {
        this(id, title, description, threshold, xpReward, metric, Unit.COUNT);
    }

    NenAchievements(String id, String title, String description,
                    int threshold, int xpReward, ToIntFunction<INenCapability> metric, Unit unit) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.threshold = threshold;
        this.xpReward = xpReward;
        this.metric = metric;
        this.unit = unit;
    }

    /** Formatea un valor de la metrica para mostrarlo (segundos para los de Ren). */
    public String format(int value) {
        return unit == Unit.SECONDS ? (value / 20) + "s" : Integer.toString(value);
    }

    /** Valor actual de la metrica del logro para este jugador (limitado al umbral). */
    public int progress(INenCapability cap) {
        return Math.min(metric.applyAsInt(cap), threshold);
    }

    public boolean met(INenCapability cap) {
        return metric.applyAsInt(cap) >= threshold;
    }

    /** Comprueba y concede los logros recien cumplidos. True si se completo alguno. */
    public static boolean check(ServerPlayer player, INenCapability cap) {
        boolean any = false;
        for (NenAchievements a : values()) {
            if (cap.isAchievementCompleted(a.id)) continue;
            if (a.met(cap) && cap.addCompletedAchievement(a.id)) {
                cap.addHunterXP(a.xpReward);
                NenProgression.recalculate(cap);
                player.displayClientMessage(Component.literal(
                        "§6✦ Logro de Nen: §e" + a.title + " §7(+" + a.xpReward + " XP)"), false);
                player.level().playSound(null, player.blockPosition(),
                        ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 0.7F, 1.0F);
                any = true;
            }
        }
        return any;
    }
}
