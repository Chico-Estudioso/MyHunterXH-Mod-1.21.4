package com.myhunterxh.hunt.game;

import java.util.Random;

/**
 * Una partida de minijuego, sin nada de dibujo ni de Minecraft: así la CI juega cada uno con un jugador inventado. Las
 * medidas son píxeles de interfaz dentro de un recuadro de {@link #W}×{@link #H}, y el tiempo va en segundos.
 */
public abstract class MiniGame {

    public static final int W = 236, H = 150;

    protected final Random random;
    protected final double hard;
    protected final double room;
    protected final double limit;
    protected double time;
    protected double mx, my;
    protected boolean held;
    private boolean over;

    protected MiniGame(long seed, double hard, double room, double limit) {
        this.random = new Random(seed);
        this.hard = hard;
        this.room = room;
        this.limit = limit;
    }

    /** Avanza la partida con el ratón donde está ahora. */
    public final void update(double dt, double mouseX, double mouseY) {
        mx = mouseX;
        my = mouseY;
        if (over) return;
        // A trozos cortos: un tirón de imagen no puede saltarse medio juego.
        for (double left = Math.min(dt, 0.25); left > 0 && !over; left -= 0.01) {
            double step = Math.min(left, 0.01);
            time += step;
            tick(step);
            if (time >= limit) over = true;
        }
    }

    protected abstract void tick(double dt);

    /** Al pulsar el clic o el espacio. */
    public void press() { held = true; }

    public void release() { held = false; }

    protected final void finish() { over = true; }

    public final boolean isOver() { return over; }

    public final double timeLeft() { return Math.max(0, limit - time); }

    public final double timePart() { return timeLeft() / limit; }

    /** La nota hasta ahora, de 0 a 100. Lo que no se llega a hacer cuenta como mal hecho. */
    public abstract int score();

    /** La nota a la que apunta si sigue así: es la que se enseña mientras se juega. */
    public int heading() { return score(); }

    /** Lo que haría alguien que juega perfecto: dónde pone el ratón y si aprieta. Para las pruebas y las fotos. */
    public abstract double[] ideal();

    protected static int clamp(double v) { return (int) Math.round(Math.max(0, Math.min(100, v))); }

    protected double between(double a, double b) { return a + (b - a) * random.nextDouble(); }
}
