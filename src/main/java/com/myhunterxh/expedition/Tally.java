package com.myhunterxh.expedition;

import com.myhunterxh.nameless.Honor;

/** Qué se hizo con la cuenta de Beyra al final del cuarto acto. Ninguna respuesta es la buena: cada una deja un título y unas frases. */
public enum Tally {
    /** Aún no se lo ha preguntado. */
    NONE(null),
    /** Los cuenta quien juega. */
    MINE(Honor.CUENTA),
    /** Que descansen. */
    REST(Honor.APAGO_LA_LUZ),
    /** Sigue ella, y se irá a verla. */
    HERS(Honor.QUIEN_VUELVE);

    public final Honor honor;

    Tally(Honor honor) { this.honor = honor; }

    static Tally byName(String name) {
        for (Tally t : values()) if (t.name().equals(name)) return t;
        return NONE;
    }
}
