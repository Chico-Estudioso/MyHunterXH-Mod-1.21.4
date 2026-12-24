package com.myhunterxh.hunt.game;

/** Latido: pulsar cuando el aro llega al núcleo. Cinco golpes, cada vez más deprisa. */
public final class PulseGame extends MiniGame {

    public static final int BEATS = 5;
    public static final double CORE = 20, FAR = 62;

    private final double[] note = new double[BEATS];
    private final double[] length = new double[BEATS];
    private final double tolerance;
    private int beat;
    private double clock;
    /** Lo que queda enseñando cómo ha salido el último. */
    private double rest = 0.4;

    PulseGame(long seed, double hard, double room) {
        super(seed, hard, room, 14.0);
        tolerance = 2.6 * room;
        for (int i = 0; i < BEATS; i++) length[i] = (1.45 - 0.45 * hard - 0.10 * i) * between(0.9, 1.1);
    }

    /** Radio del aro ahora mismo. Si se deja pasar, sigue encogiendo. */
    public double ring() { return FAR + (CORE - FAR) * clock / length[beat]; }

    @Override
    protected void tick(double dt) {
        if (rest > 0) {
            rest -= dt;
            if (rest <= 0 && clock > 0) next();
            return;
        }
        clock += dt;
        if (ring() < CORE - 11) end(0);
    }

    @Override
    public void press() {
        super.press();
        if (rest > 0 || isOver()) return;
        if (ring() > CORE + 30) return; // un clic nervioso muy pronto no cuenta
        double off = Math.abs(ring() - CORE);
        end(off <= tolerance ? 100 : 100 - (off - tolerance) * 6.5);
    }

    private void end(double value) {
        note[beat] = Math.max(0, value);
        rest = 0.38;
    }

    private void next() {
        clock = 0;
        if (++beat >= BEATS) {
            beat = BEATS - 1;
            finish();
        }
    }

    private int played() { return beat + (rest > 0 && clock > 0 || isOver() ? 1 : 0); }

    @Override
    public int score() {
        double sum = 0;
        for (double n : note) sum += n;
        return clamp(sum / BEATS);
    }

    @Override
    public int heading() {
        if (played() == 0) return 100;
        double sum = 0;
        for (int i = 0; i < played(); i++) sum += note[i];
        return clamp(sum / played());
    }

    /** Aprieta solo en el momento justo. */
    @Override public double[] ideal() { return new double[] {W / 2.0, H / 2.0, rest <= 0 && ring() <= CORE + 0.8 ? 1 : 0}; }

    public int beat() { return beat; }
    /** Nota de un golpe ya dado, o -1. */
    public double note(int i) { return i < played() ? note[i] : -1; }
    public boolean resting() { return rest > 0 && clock > 0; }
}
