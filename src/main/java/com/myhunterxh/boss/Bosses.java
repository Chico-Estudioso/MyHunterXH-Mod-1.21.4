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
        register(new BossDef("illumi", ModEntities.ILLUMI, 1.0, 1.0, 200, 300));
        register(new BossDef("hisoka", ModEntities.HISOKA, 1.1, 1.1, 300, 450));
        register(new BossDef("razor", ModEntities.RAZOR, 1.2, 1.1, 400, 600));
        register(new BossDef("pouf", ModEntities.POUF, 1.2, 1.2, 500, 750));
        register(new BossDef("uvogin", ModEntities.UVOGIN, 1.3, 1.2, 600, 900));
        register(new BossDef("neferpitou", ModEntities.NEFERPITOU, 1.4, 1.3, 800, 1200));
        register(new BossDef("meruem", ModEntities.MERUEM, 1.6, 1.4, 1200, 2000));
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
