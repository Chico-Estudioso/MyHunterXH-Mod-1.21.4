package com.myhunterxh.hunt.game;

/** Corte: seguir la línea con el clic apretado, sin salirse. Soltar para, pero el tiempo corre. */
public final class CutGame extends MiniGame {

    private static final int POINTS = 120;
    /** Lo lejos que puede quedar el ratón de la punta del cuchillo para que siga cortando. */
    private static final double REACH = 16;

    private final double[] xs = new double[POINTS], ys = new double[POINTS];
    private final double[] drift = new double[POINTS];
    private final double tolerance;
    private int done;
    private double errors;

    CutGame(long seed, double hard, double room) {
        super(seed, hard, room, 9.0);
        tolerance = 2.2 * room;
        double a1 = between(16, 26) + 12 * hard, a2 = between(6, 12) + 10 * hard;
        double f1 = between(1.0, 1.5) + 0.5 * hard, f2 = between(2.2, 3.0) + 0.9 * hard;
        double p1 = between(0, Math.PI * 2), p2 = between(0, Math.PI * 2);
        for (int i = 0; i < POINTS; i++) {
            double t = i / (POINTS - 1.0);
            double edge = Math.min(1, Math.min(t, 1 - t) * 6); // empieza y acaba suave
            xs[i] = 14 + t * (W - 28);
            ys[i] = H / 2.0 + edge * (a1 * Math.sin(f1 * Math.PI * 2 * t + p1) + a2 * Math.sin(f2 * Math.PI * 2 * t + p2));
            ys[i] = Math.max(14, Math.min(H - 14, ys[i]));
        }
    }

    @Override
    protected void tick(double dt) {
        if (!held || Math.hypot(mx - xs[done], my - ys[done]) > REACH) return;
        // Avanza hasta el punto de la línea que queda más cerca del ratón, sin poder saltarse un trozo.
        int best = done;
        double near = Math.hypot(mx - xs[done], my - ys[done]);
        for (int i = done + 1; i < Math.min(POINTS, done + 12); i++) {
            double d = Math.hypot(mx - xs[i], my - ys[i]);
            if (d < near) {
                near = d;
                best = i;
            }
        }
        double side = my - ys[best];
        for (int i = done + 1; i <= best; i++) {
            drift[i] = side;
            errors += Math.max(0, near - tolerance);
        }
        done = best;
        if (done >= POINTS - 2) {
            done = POINTS - 1;
            finish();
        }
    }

    private double clean() { return done == 0 ? 100 : 100 - errors / done * 13; }

    @Override public int score() { return clamp(clean() * done / (POINTS - 1)); }
    @Override public int heading() { return clamp(clean()); }

    @Override
    public double[] ideal() {
        int next = Math.min(POINTS - 1, done + 2);
        return new double[] {xs[next], ys[next], 1};
    }

    public int points() { return POINTS; }
    public int done() { return done; }
    public double x(int i) { return xs[i]; }
    public double y(int i) { return ys[i]; }
    /** Cuánto se ha desviado el corte en ese punto. */
    public double drift(int i) { return drift[i]; }
}
