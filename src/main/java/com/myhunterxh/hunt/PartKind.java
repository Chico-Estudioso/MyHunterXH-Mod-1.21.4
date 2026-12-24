package com.myhunterxh.hunt;

import com.myhunterxh.hunt.game.HarvestGame;

import java.util.EnumSet;
import java.util.Set;

import static com.myhunterxh.hunt.Wound.AURA;
import static com.myhunterxh.hunt.Wound.BLADE;
import static com.myhunterxh.hunt.Wound.BLUNT;
import static com.myhunterxh.hunt.Wound.FIRE;
import static com.myhunterxh.hunt.Wound.POINT;
import static com.myhunterxh.hunt.game.HarvestGame.CORTE;
import static com.myhunterxh.hunt.game.HarvestGame.AGUJA;
import static com.myhunterxh.hunt.game.HarvestGame.LATIDO;
import static com.myhunterxh.hunt.game.HarvestGame.NODOS;
import static com.myhunterxh.hunt.game.HarvestGame.PALANCA;

/** Las partes que se pueden sacar de una presa: con qué minijuego y qué heridas las estropean. */
public enum PartKind {
    HIDE("hide", CORTE, BLADE, FIRE),
    SCALE("scale", CORTE, BLADE, FIRE),
    FEATHER("feather", CORTE, BLADE, FIRE),
    SILK("silk", CORTE, BLADE, FIRE),
    CLAW("claw", PALANCA, FIRE),
    HORN("horn", PALANCA, FIRE),
    SHELL("shell", PALANCA, FIRE, BLUNT),
    FANG("fang", PALANCA, BLUNT),
    BONE("bone", PALANCA, BLUNT),
    EYE("eye", AGUJA, POINT, FIRE),
    GLAND("gland", AGUJA, POINT, FIRE),
    INK("ink", AGUJA, POINT, FIRE),
    CORE("core", LATIDO, AURA),
    // De las personas con Nen: se les registra, no se les corta nada.
    RESIDUE("residue", NODOS, AURA),
    POUCH("pouch", PALANCA, FIRE),
    BADGE("badge", CORTE, BLADE, FIRE);

    /** Lo que se estropea el aura de quien te vio venir: baja un grado aunque el pulso sea perfecto. */
    private static final double SEEN = 0.45;

    public final String id;
    public final HarvestGame game;
    public final Set<Wound> spoiledBy;

    PartKind(String id, HarvestGame game, Wound first, Wound... rest) {
        this.id = id;
        this.game = game;
        this.spoiledBy = EnumSet.of(first, rest);
    }

    public String key() { return "part.myhunterxh." + id; }

    /** Vale para una receta que pide esta parte. En lugar de plumas sirve piel: ninguna presa grande tiene plumas todavía. */
    public boolean accepts(PartKind other) { return this == other || this == FEATHER && other == HIDE; }

    /**
     * Qué parte del daño ha caído donde no debía, de 0 a 1. A lo que lleva aura lo estropea además que te vieran venir: sale
     * mejor si el primer golpe llegó desde Zetsu.
     */
    public double spoiled(float[] wounds, boolean unseen) {
        double all = 0, bad = 0;
        for (Wound w : Wound.values()) {
            all += wounds[w.ordinal()];
            if (spoiledBy.contains(w)) bad += wounds[w.ordinal()];
        }
        double part = all <= 0 ? 0 : bad / all;
        return spoiledBy.contains(AURA) && !unseen ? Math.max(part, SEEN) : part;
    }

    public static PartKind byId(String id) {
        for (PartKind k : values()) if (k.id.equals(id)) return k;
        return null;
    }
}
