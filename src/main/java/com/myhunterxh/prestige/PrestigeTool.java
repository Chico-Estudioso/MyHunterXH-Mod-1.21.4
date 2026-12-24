package com.myhunterxh.prestige;

import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.PartKind;

/**
 * Los diez objetos del Equipo del Cazador, dos por mineral. No ocupan sitio y funcionan siempre; hacerlos pide el mineral y
 * piezas de caza de cierta letra.
 */
public enum PrestigeTool {
    ZURRON("zurron", Mineral.ECOLITA, 6, PartKind.HIDE, 2, Grade.C, true),
    BALIZA("baliza", Mineral.ECOLITA, 6, PartKind.BONE, 2, Grade.C, false),
    FAJA("faja", Mineral.BRASALMA, 6, PartKind.HIDE, 2, Grade.B, true),
    FRAGUA("fragua", Mineral.BRASALMA, 6, PartKind.CORE, 1, Grade.B, true),
    MEMORIA("memoria", Mineral.PURPURITA, 8, PartKind.RESIDUE, 2, Grade.A, false),
    OJO("ojo", Mineral.PURPURITA, 8, PartKind.EYE, 2, Grade.A, true),
    BOLSILLO("bolsillo", Mineral.VACUITA, 8, PartKind.CORE, 2, Grade.A, false),
    BOTAS("botas", Mineral.VACUITA, 8, PartKind.SILK, 2, Grade.A, true),
    SELLO("sello", Mineral.ALBORITA, 10, PartKind.CORE, 2, Grade.S, false),
    MANO("mano", Mineral.ALBORITA, 10, PartKind.RESIDUE, 2, Grade.S, false);

    public final String id;
    public final Mineral mineral;
    public final int amount;
    public final PartKind part;
    public final int parts;
    public final Grade grade;
    /** Se puede apagar: lo que hace solo no siempre viene bien. */
    public final boolean canSwitch;

    PrestigeTool(String id, Mineral mineral, int amount, PartKind part, int parts, Grade grade, boolean canSwitch) {
        this.id = id;
        this.mineral = mineral;
        this.amount = amount;
        this.part = part;
        this.parts = parts;
        this.grade = grade;
        this.canSwitch = canSwitch;
    }

    public String key() { return "gear.myhunterxh." + id; }

    public static PrestigeTool byId(String id) {
        for (PrestigeTool t : values()) if (t.id.equals(id)) return t;
        return null;
    }
}
