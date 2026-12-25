package com.myhunterxh.hatsu.custom;

import com.myhunterxh.nen.capability.INenCapability;

import java.util.EnumSet;
import java.util.Set;

/**
 * Lo que sabe quien crea: su nivel de Cazador, lo que le han enseñado las Calamidades y los puntos que se ha ganado. De aquí
 * salen los límites de {@link HatsuDraft} y de {@link HatsuBalance}.
 */
public record Craft(int level, Set<Teaching> taught, int prize) {

    /** Quien no ha salido todavía al Continente, a nivel 0. */
    public static final Craft NOVICE = new Craft(0, Set.of(), 0);

    /** Puntos que se ahorran por cada Calamidad superada, y por cumplir el voto del tercer acto. */
    public static final int POINTS = 3, VOW_POINTS = 4;
    /** Lo que sube el tope de daño con cada una de las cinco de dentro. */
    private static final int DAMAGE = 2;

    public static Craft of(INenCapability cap) {
        if (cap == null) return NOVICE;
        EnumSet<Teaching> taught = EnumSet.noneOf(Teaching.class);
        for (Teaching t : Teaching.values()) if (cap.expedition().hasBreath(t.realm)) taught.add(t);
        return new Craft(cap.getHunterLevel(), taught, cap.expedition().vow().isKept() ? VOW_POINTS : 0);
    }

    /** {@code null}: lo sabe todo el mundo. */
    public boolean knows(Teaching t) { return t == null || taught.contains(t); }

    /** Puntos que no hay que pagar con contrapartes. */
    public int gift() { return POINTS * taught.size() + prize; }

    /** Hasta cuántos puntos de ventajas caben. */
    public double budget() { return 8.0 + Math.max(0, level) * 1.5 + gift(); } // 8 a nivel 0, 23 a 10, 53 a 30

    /** Hasta dónde llega un ajuste. */
    public double most(HatsuDial dial) { return dial == HatsuDial.DAMAGE ? dial.max + DAMAGE * taught.stream().filter(t -> !t.isOuter()).count() : dial.max; }
}
