package com.myhunterxh.nen;

/**
 * Rango de Cazador, calculado a partir del XP total acumulado.
 * NONE = sin Nen (no ha pasado el examen).
 */
public enum HunterRank {
    NONE("none", 0, "Sin rango"),
    HUNTER("hunter", 0, "Cazador"),
    STAR_1("star_1", 500, "Cazador ★1"),
    STAR_2("star_2", 2000, "Cazador ★2"),
    STAR_3("star_3", 6000, "Cazador ★3"),
    STAR_4("star_4", 15000, "Cazador ★4"),
    STAR_5("star_5", 40000, "Cazador Elite ★5");

    private final String serialName;
    private final int xpThreshold;
    private final String displayName;

    HunterRank(String serialName, int xpThreshold, String displayName) {
        this.serialName = serialName;
        this.xpThreshold = xpThreshold;
        this.displayName = displayName;
    }

    public String getSerialName() {
        return serialName;
    }

    public int getXpThreshold() {
        return xpThreshold;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getTranslationKey() {
        return "nen.myhunterxh.rank." + serialName;
    }

    /**
     * Calcula el rango a partir del XP. Si {@code unlocked} es false el rango es NONE.
     * El rango HUNTER (0 estrellas) solo se obtiene tras superar el examen.
     */
    public static HunterRank fromXp(int xp, boolean unlocked) {
        if (!unlocked) return NONE;
        HunterRank result = HUNTER;
        for (HunterRank rank : values()) {
            if (rank == NONE) continue;
            if (xp >= rank.xpThreshold) {
                result = rank;
            }
        }
        return result;
    }

    public static HunterRank byName(String name) {
        if (name == null) return NONE;
        for (HunterRank rank : values()) {
            if (rank.serialName.equalsIgnoreCase(name) || rank.name().equalsIgnoreCase(name)) {
                return rank;
            }
        }
        return NONE;
    }

    /** XP necesario para alcanzar el siguiente rango, o -1 si ya es el maximo. */
    public int xpToNext() {
        HunterRank[] all = values();
        int next = ordinal() + 1;
        if (next >= all.length) return -1;
        return all[next].xpThreshold;
    }

    public boolean unlocksSpecialization() {
        return this == STAR_2;
    }

    public boolean unlocksSubSpecialization() {
        return this == STAR_3;
    }
}
