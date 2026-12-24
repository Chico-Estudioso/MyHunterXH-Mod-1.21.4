package com.myhunterxh.hunt.game;

/** Aguja: mantener el pulso dentro de una banda que se mueve. Apretar sube y soltar baja. */
public final class NeedleGame extends MiniGame {

    /** Cuánto se ve por delante y por detrás de la aguja, en segundos. */
    public static final double AHEAD = 1.5, BEHIND = 1.5;
    private static final double START = 0.8;

    private final double a1, a2, f1, f2, p1, p2;
    private final double half;
    private double y = H / 2.0;
    private double speed;
    private double inside;
    private double counted;

    NeedleGame(long seed, double hard, double room) {
        super(seed, hard, room, 7.0);
        half = (18 - 4 * hard) * room;
        a1 = between(18, 26) + 5 * hard;
        a2 = between(5, 8) + 2 * hard;
        f1 = between(0.18, 0.25) + 0.05 * hard;
        f2 = between(0.40, 0.52) + 0.08 * hard;
        p1 = between(0, Math.PI * 2);
        p2 = between(0, Math.PI * 2);
        y = band(0);
    }

    /** Centro de la banda en ese momento. */
    public double band(double at) {
        return H / 2.0 + a1 * Math.sin(Math.PI * 2 * f1 * at + p1) + a2 * Math.sin(Math.PI * 2 * f2 * at + p2);
    }

    @Override
    protected void tick(double dt) {
        speed += (held ? -230 : 200) * dt;
        speed *= Math.pow(0.12, dt); // se frena sola: si no, no habría quien la parase
        y = Math.max(6, Math.min(H - 6, y + speed * dt));
        if (y <= 6 || y >= H - 6) speed = 0;
        if (time < START) return; // un momento para cogerle el pulso
        counted += dt;
        double off = Math.abs(y - band(time));
        inside += dt * (off <= half * 0.55 ? 1 : off <= half ? 0.75 : 0);
    }

    @Override public int score() { return clamp(inside / (limit - START) * 103); }
    @Override public int heading() { return counted < 0.2 ? 100 : clamp(inside / counted * 103); }

    @Override
    public double[] ideal() {
        double soon = y + speed * 0.16;
        return new double[] {W / 2.0, H / 2.0, soon > band(time + 0.16) ? 1 : 0};
    }

    public double time() { return time; }
    public double needle() { return y; }
    public double half() { return half; }
    /** Lo que lleva lleno el frasco, de 0 a 1. */
    public double filled() { return Math.min(1, inside / (limit - START)); }
}
