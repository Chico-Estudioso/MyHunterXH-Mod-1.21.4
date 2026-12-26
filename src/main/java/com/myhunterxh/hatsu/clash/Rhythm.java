package com.myhunterxh.hatsu.clash;

/**
 * El compás de un choque: en qué ticks hay que pulsar y cuántos puntos se llevan. Una pulsación a tiempo suma uno y una a destiempo lo
 * quita, así que machacar no sirve. Sin clases de Minecraft: la llevan igual el servidor, que decide, y la pantalla, que contesta al momento.
 */
public final class Rhythm {

    /** Ticks de margen a cada lado del compás, y los que hay hasta el primero. */
    public static final int MARGIN = 3, LEAD = 18;

    private final int lead, every, beats;
    private int last, hits, misses, score;

    public Rhythm(int lead, int every, int beats) {
        this.lead = lead;
        this.every = Math.max(2 * MARGIN + 1, every); // más juntos, una pulsación valdría para dos
        this.beats = Math.max(1, beats);
    }

    public int beats() { return beats; }
    public int score() { return score; }
    /** El tick del compás {@code beat}, desde 1. */
    public int at(int beat) { return lead + (beat - 1) * every; }
    /** El primer tick en el que ya no cuenta nada. */
    public int end() { return at(beats) + MARGIN + 1; }
    /** El compás más cercano a ese tick. */
    public int nearest(double t) { return (int) Math.max(1, Math.min(beats, Math.round((t - lead) / every) + 1)); }
    /** ¿Se puede pulsar ya? */
    public boolean isOnBeat(double t) { return Math.abs(t - at(nearest(t))) <= MARGIN; }
    /** Puntos con los que se empieza. */
    public void give(int points) { score += points; }
    public boolean wasHit(int beat) { return (hits >> beat & 1) != 0; }
    public boolean wasMissed(int beat) { return (misses >> beat & 1) != 0; }

    /** Pulsa en ese tick. True si suma. Antes de que empiece y después de que acabe no cuenta para nada. */
    public boolean press(int t) {
        if (t < at(1) - MARGIN || t >= end()) return false;
        int n = nearest(t);
        if (n != last && isOnBeat(t)) {
            last = n;
            hits |= 1 << n;
            score++;
            return true;
        }
        if (!wasHit(n)) misses |= 1 << n;
        score = Math.max(0, score - 1);
        return false;
    }

    /** Quien no pulsa de verdad acierta {@code of} de los {@code beats}, repartidos y siempre con el último. ¿Es este uno? */
    public static boolean falls(int beat, int of, int beats) {
        return beat >= 1 && beat <= beats && beat * of / beats > (beat - 1) * of / beats;
    }
}
