package com.myhunterxh.nen;

/**
 * Apellido/clan del universo HxH que el jugador elige en la creación de personaje. Cada
 * clan otorga un bonus de atributo base de inicio (fijo) y una <b>pasiva</b> temática que
 * actúa de forma continua (combate, tick o al matar), coherentes con su familia en el anime.
 * El bonus de atributo se aplica una vez (modificadores permanentes en
 * {@link com.myhunterxh.nen.system.ClanAttributes}); la pasiva la gestiona
 * {@link com.myhunterxh.nen.system.ClanPassives} y no cambia con el tiempo.
 */
public enum HunterClan {
    NONE("none", Bonus.NONE, Passive.NONE),
    /** Zoldyck: asesinos resistentes a venenos, con vitalidad extra. */
    ZOLDYCK("zoldyck", Bonus.MAX_HEALTH, Passive.POISON_WARD),
    /** Freecs (Gon/Ging): exploradores ágiles, caen sin hacerse daño. */
    FREECS("freecs", Bonus.MOVE_SPEED, Passive.FEATHER_STEP),
    /** Nostrade: información y predicción; perciben a los enemigos cercanos. */
    NOSTRADE("nostrade", Bonus.LUCK, Passive.FORESIGHT),
    /** Krueger (Kurapika/Kurta): ojos escarlata; furia al estar al límite. */
    KRUEGER("krueger", Bonus.ATTACK_DAMAGE, Passive.SCARLET_RAGE),
    /** Lucilfer (Chrollo / Ryodan): roban el aura del enemigo al golpearlo con Nen. */
    LUCILFER("lucilfer", Bonus.BLOCK_REACH, Passive.AURA_THIEF),
    /** Hui Guo Rou (familia real de Kakin): nobleza acaudalada, Jenny extra al matar. */
    HUI_GUO_ROU("hui_guo_rou", Bonus.ARMOR, Passive.ROYAL_PURSE),
    /** Netero: maestros marciales, su aura fluye y se regenera más rápido. */
    NETERO("netero", Bonus.ATTACK_SPEED, Passive.MARTIAL_FLOW),
    /** Pariston: astucia política; aprende más rápido (XP de Cazador extra al matar). */
    PARISTON("pariston", Bonus.LUCK, Passive.CUNNING_MIND),
    /** Krueger... Biscuit (Krueger es Kurapika; Biscuit clan propio): recuperación. */
    KRUEGER_BISC("biscuit", Bonus.KNOCKBACK_RESIST, Passive.RECUPERATE);

    /** Tipos de bonus de atributo base que un clan puede otorgar. */
    public enum Bonus { NONE, MAX_HEALTH, MOVE_SPEED, ATTACK_DAMAGE, ARMOR, ATTACK_SPEED,
                        KNOCKBACK_RESIST, BLOCK_REACH, LUCK }

    /**
     * Pasiva temática del clan. Cada valor se interpreta en
     * {@link com.myhunterxh.nen.system.ClanPassives} en el punto de integración que le
     * corresponde (daño entrante, golpe de Nen, tick periódico o muerte de un objetivo).
     */
    public enum Passive {
        NONE,
        /** Zoldyck: inmunidad a veneno/marchitamiento y purga periódica. */
        POISON_WARD,
        /** Freecs: reduce drásticamente el daño por caída. */
        FEATHER_STEP,
        /** Nostrade: resalta a los hostiles cercanos (presciencia). */
        FORESIGHT,
        /** Krueger: +daño cuerpo a cuerpo al estar con poca vida. */
        SCARLET_RAGE,
        /** Lucilfer: drena aura del objetivo hacia el propio pool al golpearlo con Nen. */
        AURA_THIEF,
        /** Hui Guo Rou: Jenny extra al matar. */
        ROYAL_PURSE,
        /** Netero: regeneración de aura más rápida. */
        MARTIAL_FLOW,
        /** Pariston: XP de Cazador extra al matar. */
        CUNNING_MIND,
        /** Biscuit: curación pasiva lenta fuera de combate. */
        RECUPERATE
    }

    private final String serialName;
    private final Bonus bonus;
    private final Passive passive;

    HunterClan(String serialName, Bonus bonus, Passive passive) {
        this.serialName = serialName;
        this.bonus = bonus;
        this.passive = passive;
    }

    public String getSerialName() { return serialName; }
    public Bonus getBonus() { return bonus; }
    public Passive getPassive() { return passive; }
    public String getTranslationKey() { return "clan.myhunterxh." + serialName; }
    public String getBonusKey() { return "clan.myhunterxh." + serialName + ".bonus"; }

    public static HunterClan byName(String name) {
        if (name == null) return NONE;
        for (HunterClan c : values()) {
            if (c.serialName.equalsIgnoreCase(name) || c.name().equalsIgnoreCase(name)) return c;
        }
        return NONE;
    }

    /** Clanes elegibles en la creación (excluye NONE). */
    public static HunterClan[] selectable() {
        return new HunterClan[] {
                ZOLDYCK, FREECS, NOSTRADE, KRUEGER, LUCILFER,
                HUI_GUO_ROU, NETERO, PARISTON, KRUEGER_BISC
        };
    }
}
