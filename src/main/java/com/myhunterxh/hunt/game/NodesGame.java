package com.myhunterxh.hunt.game;

import java.util.ArrayList;
import java.util.List;

/** Nodos: ver en qué orden se encienden y cerrarlos en ese orden antes de que el aura se disipe. */
public final class NodesGame extends MiniGame {

    /** Dónde puede haber un nodo: sobre la silueta de una persona. */
    private static final int[][] SPOTS = {{0, 20}, {-16, 46}, {16, 46}, {0, 58}, {-27, 70}, {27, 70}, {-9, 88}, {9, 88}, {-9, 118}, {9, 118}};
    public static final double SIZE = 7;

    private final int[] order;
    private final double each;
    private int closed;
    private int wrong;
    private double flash;

    private NodesGame(long seed, double hard, double room, int count, double each) {
        super(seed, hard, room, count * each + 0.3 + (2.2 + count * 0.75) * room);
        this.each = each;
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < SPOTS.length; i++) free.add(i);
        order = new int[count];
        for (int i = 0; i < count; i++) order[i] = free.remove(random.nextInt(free.size()));
    }

    static NodesGame create(long seed, double hard, double room) {
        return new NodesGame(seed, hard, room, 4 + (int) Math.round(3 * hard), 0.52 - 0.14 * hard);
    }

    public int count() { return order.length; }
    public double x(int i) { return W / 2.0 + SPOTS[order[i]][0]; }
    public double y(int i) { return 6 + SPOTS[order[i]][1]; }
    public int closed() { return closed; }
    /** El que se está encendiendo ahora, o -1 si ya toca cerrarlos. */
    public int showing() { return time < order.length * each ? (int) (time / each) : -1; }
    public boolean playing() { return time >= order.length * each + 0.3; }
    public boolean missed() { return flash > 0; }
    /** Lo que queda de aura, de 0 a 1. */
    public double fading() {
        double from = order.length * each + 0.3;
        return time < from ? 1 : Math.max(0, 1 - (time - from) / (limit - from));
    }

    @Override protected void tick(double dt) { flash = Math.max(0, flash - dt); }

    @Override
    public void press() {
        super.press();
        if (!playing() || isOver()) return;
        for (int i = closed; i < order.length; i++) {
            if (Math.hypot(mx - x(i), my - y(i)) > SIZE + 2) continue;
            if (i == closed) {
                if (++closed == order.length) finish();
            } else {
                wrong++;
                flash = 0.35;
            }
            return;
        }
    }

    @Override public int score() { return clamp(100.0 * closed / order.length - wrong * 22); }
    @Override public int heading() { return clamp(100 - wrong * 22); }

    @Override
    public double[] ideal() {
        int next = Math.min(order.length - 1, closed);
        return new double[] {x(next), y(next), playing() ? 1 : 0};
    }
}
