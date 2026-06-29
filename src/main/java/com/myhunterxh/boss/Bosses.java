package com.myhunterxh.boss;

import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.nen.capability.INenCapability;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registro ordenado de los jefes de Greed Island (la progresión de antagonistas canónicos). El
 * orden define la dificultad creciente; las cartas invocan al primer jefe aún no derrotado.
 */
public final class Bosses {

    private Bosses() {}

    private static final Map<String, BossDef> BY_ID = new LinkedHashMap<>();
    private static final List<BossDef> ORDER;

    static {
        //                       id            tipo               hpMult normAtk  xp   jenny empHp empAtk empXp empJenny
        register(new BossDef("illumi",     ModEntities.ILLUMI,     0.60,  5.0,  200,  300,  1.4, 12.0,  600,  900));
        register(new BossDef("hisoka",     ModEntities.HISOKA,     0.65,  6.0,  300,  450,  1.5, 14.0,  900, 1350));
        register(new BossDef("razor",      ModEntities.RAZOR,      0.70,  6.0,  400,  600,  1.6, 14.0, 1200, 1800));
        register(new BossDef("pouf",       ModEntities.POUF,       0.70,  6.0,  500,  750,  1.6, 14.0, 1500, 2250));
        register(new BossDef("uvogin",     ModEntities.UVOGIN,     0.75,  8.0,  600,  900,  1.8, 18.0, 1800, 2700));
        register(new BossDef("neferpitou", ModEntities.NEFERPITOU, 0.80,  8.0,  800, 1200,  2.0, 18.0, 2400, 3600));
        register(new BossDef("meruem",     ModEntities.MERUEM,     0.85, 11.0, 1200, 2000,  2.5, 26.0, 3600, 6000));
        ORDER = List.copyOf(BY_ID.values());
    }

    private static void register(BossDef def) {
        BY_ID.put(def.id(), def);
    }

    public static BossDef byId(String id) {
        return BY_ID.get(id);
    }

    public static List<BossDef> ordered() {
        return ORDER;
    }

    /** Primer jefe de la progresión que el jugador aún no ha derrotado, o {@code null} si están todos. */
    public static BossDef firstUndefeated(INenCapability cap) {
        for (BossDef def : ORDER) {
            if (!cap.hasDefeatedBoss(def.id())) return def;
        }
        return null;
    }

    /** True si el jugador ha derrotado a todos los jefes (hito hacia la Pórpora Dimensión). */
    public static boolean allDefeated(INenCapability cap) {
        for (BossDef def : ORDER) {
            if (!cap.hasDefeatedBoss(def.id())) return false;
        }
        return true;
    }
}
