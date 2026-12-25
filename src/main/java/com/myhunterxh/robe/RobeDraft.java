package com.myhunterxh.robe;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Una túnica a medio pintar: las herramientas del taller y su deshacer. */
public final class RobeDraft {

    /** Pasos que se recuerdan. */
    private static final int MEMORY = 40;

    private byte[] pixels;
    private RobeCut cut;
    private boolean collar;
    private final List<RobeDesign.Placed> stickers = new ArrayList<>();
    private final Deque<RobeDesign> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private RobeDesign made;

    public RobeDraft(RobeDesign from) { set(from); }

    private void set(RobeDesign d) {
        pixels = d.pixels().clone();
        cut = d.cut();
        collar = d.collar();
        stickers.clear();
        stickers.addAll(d.stickers());
        made = d;
    }

    /** Cómo está ahora. El mismo objeto mientras no cambie nada. */
    public RobeDesign design() {
        if (made == null) made = new RobeDesign(pixels.clone(), cut, collar, stickers);
        return made;
    }

    // ── Deshacer ──────────────────────────────────────────────────────────────

    /** Antes de cada trazo o de cada cambio: a esto se vuelve al deshacer. */
    public void mark() {
        RobeDesign now = design();
        if (now.equals(undo.peek())) return;
        undo.push(now);
        if (undo.size() > MEMORY) undo.removeLast();
        redo.clear();
    }

    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean canRedo() { return !redo.isEmpty(); }
    public void undo() { step(undo, redo); }
    public void redo() { step(redo, undo); }

    private void step(Deque<RobeDesign> from, Deque<RobeDesign> to) {
        while (!from.isEmpty()) {
            RobeDesign now = design(), next = from.pop();
            if (next.equals(now)) continue; // un trazo que no pintó nada no cuenta como paso
            to.push(now);
            set(next);
            return;
        }
    }

    // ── Pintar ────────────────────────────────────────────────────────────────

    public byte get(RobeZone z, int x, int y) { return z.has(x, y) ? pixels[z.at(x, y)] : 0; }

    void put(RobeZone z, int x, int y, byte color) {
        if (!z.has(x, y) || pixels[z.at(x, y)] == color) return;
        pixels[z.at(x, y)] = color;
        made = null;
    }

    /** Un punto de {@code size} de lado, con su reflejo y en la otra manga si se pide. */
    public void dab(RobeZone z, int x, int y, int size, byte color, boolean mirror, boolean both) {
        int from = -(size / 2);
        for (int dy = from; dy < from + size; dy++) {
            for (int dx = from; dx < from + size; dx++) {
                int px = x + dx, py = y + dy;
                put(z, px, py, color);
                if (mirror && z.has(px, py)) put(z, z.mirror(px), py, color);
                if (both && z.twin() != null && z.has(px, py)) {
                    put(z.twin(), z.mirror(px), py, color); // la otra manga va del revés: lo de fuera, fuera
                    if (mirror) put(z.twin(), px, py, color);
                }
            }
        }
    }

    /** De un punto a otro sin saltos, aunque el ratón vaya rápido. */
    public void stroke(RobeZone z, int x0, int y0, int x1, int y1, int size, byte color, boolean mirror, boolean both) {
        int steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= steps; i++) {
            dab(z, x0 + Math.round((x1 - x0) * i / (float) steps), y0 + Math.round((y1 - y0) * i / (float) steps), size, color, mirror, both);
        }
    }

    /** Rellena la mancha del mismo color que toca ese punto. */
    public void fill(RobeZone z, int x, int y, byte color, boolean mirror, boolean both) {
        flood(z, x, y, color);
        if (mirror) flood(z, z.mirror(x), y, color);
        if (both && z.twin() != null) {
            flood(z.twin(), z.mirror(x), y, color);
            if (mirror) flood(z.twin(), x, y, color);
        }
    }

    private void flood(RobeZone z, int x, int y, byte color) {
        if (!z.has(x, y)) return;
        byte old = get(z, x, y);
        if (old == color) return;
        Deque<int[]> open = new ArrayDeque<>();
        open.push(new int[] {x, y});
        while (!open.isEmpty()) {
            int[] at = open.pop();
            int px = z == RobeZone.HOOD ? at[0] : Math.floorMod(at[0], z.w); // la tela da la vuelta al cuerpo
            if (!z.has(px, at[1]) || get(z, px, at[1]) != old) continue;
            put(z, px, at[1], color);
            open.push(new int[] {px + 1, at[1]});
            open.push(new int[] {px - 1, at[1]});
            open.push(new int[] {px, at[1] + 1});
            open.push(new int[] {px, at[1] - 1});
        }
    }

    /** Un motivo hecho, con dos colores, en toda la túnica. */
    public void apply(RobeMotif motif, byte base, byte drawing) {
        motif.paint(this, base, drawing);
    }

    public void setCut(RobeCut c) { cut = c; made = null; }
    public RobeCut cut() { return cut; }
    public void setCollar(boolean on) { collar = on; made = null; }
    public boolean collar() { return collar; }

    // ── Pegatinas ─────────────────────────────────────────────────────────────

    public List<RobeDesign.Placed> stickers() { return List.copyOf(stickers); }

    /** La pone, o la mueve si ya estaba. Falso si no cabe ninguna más. */
    public boolean stick(Sticker sticker, int x, int y) {
        RobeDesign.Placed next = RobeDesign.place(sticker, x, y);
        for (int i = 0; i < stickers.size(); i++) {
            if (stickers.get(i).sticker() != sticker) continue;
            if (!next.equals(stickers.set(i, next))) made = null;
            return true;
        }
        if (stickers.size() >= Sticker.MAX) return false;
        stickers.add(next);
        made = null;
        return true;
    }

    public void unstick(Sticker sticker) { if (stickers.removeIf(p -> p.sticker() == sticker)) made = null; }

    /** La de más arriba en ese punto de {@link RobeZone#BODY}, o null. */
    public RobeDesign.Placed stickerAt(int x, int y) {
        for (int i = stickers.size() - 1; i >= 0; i--) {
            RobeDesign.Placed p = stickers.get(i);
            if (Math.floorMod(x - p.x(), RobeZone.BODY.w) < Sticker.SIZE && y >= p.y() && y < p.y() + Sticker.SIZE) return p;
        }
        return null;
    }
}
