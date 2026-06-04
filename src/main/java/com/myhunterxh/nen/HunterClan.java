package com.myhunterxh.nen;

/**
 * Apellido/clan del universo HxH que el jugador elige en la creación de personaje. Cada
 * clan otorga un bonus de atributo base de inicio, coherente con su familia en el anime.
 * El bonus se aplica una vez (modificadores permanentes en
 * {@link com.myhunterxh.nen.system.ClanAttributes}) y no cambia con el tiempo.
 */
public enum HunterClan {
    NONE("none", Bonus.NONE),
    /** Zoldyck: asesinos resistentes a venenos, con vitalidad extra. */
    ZOLDYCK("zoldyck", Bonus.MAX_HEALTH),
    /** Freecs (Gon/Ging): exploradores ágiles. */
    FREECS("freecs", Bonus.MOVE_SPEED),
    /** Nostrade: poder e influencia; suerte (botín). */
    NOSTRADE("nostrade", Bonus.LUCK),
    /** Krueger (Kurapika/Kurta): voluntad férrea, golpes contundentes. */
    KRUEGER("krueger", Bonus.ATTACK_DAMAGE),
    /** Lucilfer (Chrollo / Ryodan): líderes versátiles, alcance ampliado. */
    LUCILFER("lucilfer", Bonus.BLOCK_REACH),
    /** Hui Guo Rou (familia real de Kakin): nobleza acaudalada, armadura. */
    HUI_GUO_ROU("hui_guo_rou", Bonus.ARMOR),
    /** Netero: maestros marciales, vida y daño equilibrados. */
    NETERO("netero", Bonus.ATTACK_SPEED),
    /** Pariston: astucia política; suerte. */
    PARISTON("pariston", Bonus.LUCK),
    /** Krueger... Biscuit (Krueger es Kurapika; Biscuit clan propio): resistencia. */
    KRUEGER_BISC("biscuit", Bonus.KNOCKBACK_RESIST);

    /** Tipos de bonus de atributo base que un clan puede otorgar. */
    public enum Bonus { NONE, MAX_HEALTH, MOVE_SPEED, ATTACK_DAMAGE, ARMOR, ATTACK_SPEED,
                        KNOCKBACK_RESIST, BLOCK_REACH, LUCK }

    private final String serialName;
    private final Bonus bonus;

    HunterClan(String serialName, Bonus bonus) {
        this.serialName = serialName;
        this.bonus = bonus;
    }

    public String getSerialName() { return serialName; }
    public Bonus getBonus() { return bonus; }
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
