package com.myhunterxh.prestige;

import com.myhunterxh.nameless.Honor;
import com.myhunterxh.nameless.Tint;
import com.myhunterxh.nen.capability.INenCapability;

import java.util.Locale;

/** Lo que deja cada renacer además del mineral: cómo se te ve y dos comodidades. Nada de esto pega más fuerte. */
public enum Keepsake {
    VOLVIO(Slot.TITLE, 1, Honor.VOLVIO.id),
    RESCOLDO(Slot.AURA, 1, Tint.RESCOLDO.id),
    BRAZOS(Slot.REST, 2),
    ESPALDA(Slot.REST, 3),
    SUELO(Slot.REST, 3),
    ASCUAS(Slot.TRAIL, 4),
    /** Dos usos de Shu a la vez en cada herramienta de trabajo. Se elige en su pantalla. */
    DOS_USOS(Slot.OTHER, 4),
    CINCO_VIDAS(Slot.TITLE, 5, Honor.CINCO_VIDAS.id),
    AURORA(Slot.AURA, 5, Tint.AURORA.id),
    RELAMPAGO(Slot.TRAIL, 5),
    /** El nombre de los Hatsus propios se ve al lanzarlos. */
    FIRMA(Slot.OTHER, 5);

    /** Dónde va puesto. De cada sitio se lleva uno; lo de {@link #OTHER} se enciende por separado. */
    public enum Slot { TITLE, AURA, REST, TRAIL, OTHER }

    public final Slot slot;
    /** Cuántas veces hay que haber renacido. */
    public final int rebirths;
    public final String id;

    Keepsake(Slot slot, int rebirths) {
        this.slot = slot;
        this.rebirths = rebirths;
        this.id = name().toLowerCase(Locale.ROOT);
    }

    Keepsake(Slot slot, int rebirths, String id) {
        this.slot = slot;
        this.rebirths = rebirths;
        this.id = id;
    }

    public String key() {
        return switch (slot) {
            case TITLE, AURA -> "nameless.myhunterxh." + id;
            default -> "keepsake.myhunterxh." + id;
        };
    }

    public boolean isOwned(INenCapability cap) { return cap.innate().rebirths() >= rebirths; }

    public boolean isWorn(INenCapability cap) {
        return switch (slot) {
            case TITLE -> cap.nameless().title().equals(id);
            case AURA -> cap.nameless().tint().equals(id);
            default -> isOwned(cap) && cap.prestige().wears(this);
        };
    }

    public static Keepsake byId(String id) {
        for (Keepsake k : values()) if (k.id.equals(id)) return k;
        return null;
    }
}
