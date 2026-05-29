package com.myhunterxh.hatsu;

import com.myhunterxh.nen.HunterRank;

/**
 * Rango requerido de un mentor para poder entrenar con el. Cada rango exige un
 * minimo de rango de Cazador del jugador.
 */
public enum MentorRank {
    PRINCIPIANTE("principiante", HunterRank.HUNTER),
    AVANZADO("avanzado", HunterRank.STAR_2),
    MAESTRO("maestro", HunterRank.STAR_3);

    private final String serialName;
    private final HunterRank minHunterRank;

    MentorRank(String serialName, HunterRank minHunterRank) {
        this.serialName = serialName;
        this.minHunterRank = minHunterRank;
    }

    public String getSerialName() {
        return serialName;
    }

    public HunterRank getMinHunterRank() {
        return minHunterRank;
    }

    public String getTranslationKey() {
        return "mentor.myhunterxh.rank." + serialName;
    }

    /** True si un Cazador con {@code rank} puede entrenar con un mentor de este rango. */
    public boolean canTrain(HunterRank rank) {
        return rank.ordinal() >= minHunterRank.ordinal();
    }
}
