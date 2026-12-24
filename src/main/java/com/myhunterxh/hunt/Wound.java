package com.myhunterxh.hunt;

/** De qué manera se le ha quitado la vida a una presa: decide qué partes salen estropeadas. */
public enum Wound {
    BLADE("filo", 0x96C8FF), BLUNT("golpe", 0xFFBE5A), POINT("punta", 0xB4E68C), FIRE("fuego", 0xFF6E50), AURA("aura", 0xC88CFF),
    /** Lo que hace un arma de caza: no estropea nada. */
    CLEAN("limpio", 0x8FE6A0);

    public static final int COUNT = values().length;

    public final String id;
    public final int color;

    Wound(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String key() { return "wound.myhunterxh." + id; }
}
