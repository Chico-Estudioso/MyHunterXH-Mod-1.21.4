package com.myhunterxh.hunt.game;

import java.util.Arrays;

/**
 * Una partida jugada, movimiento a movimiento. El cliente solo manda dónde tenía el ratón y si apretaba; el servidor repite
 * la partida con eso y es él quien pone la nota.
 */
public final class Recording {

    public static final double STEP = 1.0 / 60.0;
    /** Ninguna partida dura tanto. */
    public static final int MAX = 60 * 20;
    private static final int EDGE = 16;

    private final MiniGame game;
    private int[] samples = new int[256];
    private int size;
    private boolean down;

    public Recording(MiniGame game) { this.game = game; }

    public MiniGame game() { return game; }

    /** Avanza un paso con el ratón en ese punto del recuadro. */
    public void step(double mouseX, double mouseY, boolean pressed) {
        feed(pack(mouseX, mouseY, pressed));
    }

    private void feed(int sample) {
        if (game.isOver() || size >= MAX) return;
        if (size == samples.length) samples = Arrays.copyOf(samples, size * 2);
        samples[size++] = sample;
        boolean now = (sample & 1) != 0;
        game.update(STEP, (sample >> 1 & 0xFFF) / 4.0 - EDGE, (sample >> 13 & 0x3FF) / 4.0 - EDGE);
        if (now && !down) game.press();
        else if (!now && down) game.release();
        down = now;
    }

    /** Redondeado a un cuarto de píxel: los dos lados juegan exactamente con lo mismo. */
    private static int pack(double x, double y, boolean pressed) {
        int px = (int) Math.round((Math.max(0, Math.min(MiniGame.W + 2 * EDGE, x + EDGE))) * 4);
        int py = (int) Math.round((Math.max(0, Math.min(MiniGame.H + 2 * EDGE, y + EDGE))) * 4);
        return (pressed ? 1 : 0) | px << 1 | py << 13;
    }

    public int[] samples() { return Arrays.copyOf(samples, size); }

    /** Repite una partida y devuelve su nota, de 0 a 100. */
    public static int replay(MiniGame game, int[] samples) {
        Recording r = new Recording(game);
        for (int s : samples) r.feed(s & 0x7FFFFF);
        return game.score();
    }
}
