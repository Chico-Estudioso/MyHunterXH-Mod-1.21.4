package com.myhunterxh.hunt.game;

/** Palanca: mantener para tensar y soltar en la franja verde. Son tres tirones; pasarse del todo parte la pieza. */
public final class PryGame extends MiniGame {

    public static final int PULLS = 3;
    /** A partir de esta tensión, se parte. */
    public static final double BREAK = 0.93;

    private final double[] center = new double[PULLS];
    private final double[] note = new double[PULLS];
    private final double half;
    private final double speed;
    private int pull;
    private double tension;
    /** Segundos de descanso entre tirones, para ver cómo ha salido. */
    private double rest;

    PryGame(long seed, double hard, double room) {
        super(seed, hard, room, 11.0);
        half = (0.090 - 0.022 * hard) * room;
        speed = 0.50 + 0.16 * hard;
        for (int i = 0; i < PULLS; i++) center[i] = between(0.46, 0.78);
    }

    @Override
    protected void tick(double dt) {
        if (rest > 0) {
            rest -= dt;
            if (rest <= 0) next();
            return;
        }
        // Al principio cuesta y luego se va solo: hay que soltar a tiempo.
        if (held) {
            tension += dt * speed * (0.55 + 0.9 * tension);
            if (tension >= BREAK) end(0);
        }
    }

    @Override
    public void release() {
        super.release();
        if (rest <= 0 && tension > 0.04 && !isOver()) {
            double off = Math.abs(tension - center[pull]);
            // En el centro de la franja, 100; en el borde, 80; fuera, cae deprisa.
            end(off <= half ? 100 - 20 * off / half : 80 - (off - half) * 330);
        }
    }

    private void end(double value) {
        note[pull] = Math.max(0, value);
        rest = 0.55;
    }

    private void next() {
        tension = 0;
        held = false; // hay que volver a apretar: así no se encadenan dos tirones con un clic
        if (++pull >= PULLS) {
            pull = PULLS - 1;
            finish();
        }
    }

    @Override
    public int score() {
        double sum = 0;
        for (double n : note) sum += n;
        return clamp(sum / PULLS);
    }

    @Override
    public int heading() {
        int played = pull + (rest > 0 || isOver() ? 1 : 0);
        if (played == 0) return 100;
        double sum = 0;
        for (int i = 0; i < played; i++) sum += note[i];
        return clamp(sum / played);
    }

    @Override public double[] ideal() { return new double[] {W / 2.0, H / 2.0, rest <= 0 && tension < center[pull] ? 1 : 0}; }

    public int pull() { return pull; }
    public double tension() { return tension; }
    public double center() { return center[pull]; }
    public double half() { return half; }
    public boolean resting() { return rest > 0; }
    public double note(int i) { return note[i]; }
}
