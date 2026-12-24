package com.myhunterxh.client.hunt;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.hunt.game.CutGame;
import com.myhunterxh.hunt.game.MiniGame;
import com.myhunterxh.hunt.game.NeedleGame;
import com.myhunterxh.hunt.game.NodesGame;
import com.myhunterxh.hunt.game.PryGame;
import com.myhunterxh.hunt.game.PulseGame;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Cómo se dibuja cada minijuego dentro de su recuadro. Las reglas están en {@code hunt/game}; aquí no se decide nada. */
public abstract class GameView {

    protected static final int GOLD = 0xFFFFD23C, GOOD = 0xFF8FE6A0, BAD = 0xFFFF7A70, DIM = 0xFF9A9AAC, TEXT = 0xFFE4E4EE;

    public abstract void render(GuiGraphics g, Font font, int x, int y, boolean playing);

    public static GameView of(MiniGame game, PartKind part) {
        if (game instanceof CutGame c) return new Cut(c, tone(part));
        if (game instanceof PryGame p) return new Pry(p, tone(part));
        if (game instanceof NeedleGame n) return new Needle(n, tone(part));
        if (game instanceof PulseGame p) return new Pulse(p);
        return new Nodes((NodesGame) game);
    }

    /** Color de cada material. */
    private static int tone(PartKind part) {
        return switch (part) {
            case HIDE -> 0xFFB07C50;
            case SCALE -> 0xFF5AAA96;
            case FEATHER -> 0xFFC8D2E6;
            case SILK -> 0xFFDCDCF0;
            case CLAW, FANG, BONE, HORN -> 0xFFE6DCC0;
            case SHELL -> 0xFF8CAA64;
            case EYE -> 0xFF78C8F0;
            case GLAND -> 0xFF9BC85A;
            case INK -> 0xFF6478C8;
            case POUCH -> 0xFFC8965A;
            case BADGE -> 0xFFE8C24A;
            default -> 0xFFA078F0;
        };
    }

    /** Seguir la línea: lo cortado queda abierto y las desviaciones se ven en rojo. */
    private static final class Cut extends GameView {
        private final CutGame game;
        private final int tone;

        Cut(CutGame game, int tone) {
            this.game = game;
            this.tone = tone;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, boolean playing) {
            g.fillGradient(x + 6, y + 8, x + MiniGame.W - 6, y + MiniGame.H - 8, NenUI.lerp(tone, 0xFF000000, 0.45F), NenUI.lerp(tone, 0xFF000000, 0.62F));
            for (int i = 0; i < 34; i++) { // vetas del material
                int vx = x + 10 + i * 47 % (MiniGame.W - 26), vy = y + 12 + i * 29 % (MiniGame.H - 26);
                g.fill(vx, vy, vx + 7, vy + 1, NenUI.withAlpha(tone, 0x40));
            }
            for (int i = 1; i < game.points(); i++) {
                int ax = x + (int) Math.round(game.x(i - 1)), ay = y + (int) Math.round(game.y(i - 1));
                int bx = x + (int) Math.round(game.x(i)), by = y + (int) Math.round(game.y(i));
                if (i <= game.done()) {
                    int off = (int) Math.round(game.drift(i)), was = (int) Math.round(game.drift(i - 1));
                    int color = Math.abs(off) <= 3 ? GOOD : Math.abs(off) <= 7 ? GOLD : BAD;
                    NenUI.line(g, ax, ay + was - 1, bx, by + off - 1, 0xFF14080C);
                    NenUI.line(g, ax, ay + was, bx, by + off, color);
                    NenUI.line(g, ax, ay + was + 1, bx, by + off + 1, 0xFF14080C);
                } else if (i / 3 % 2 == 0) {
                    NenUI.line(g, ax, ay, bx, by, 0xFFF4EEDC);
                }
            }
            int tx = x + (int) Math.round(game.x(game.done())), ty = y + (int) Math.round(game.y(game.done()) + game.drift(game.done()));
            NenUI.glow(g, tx, ty, 9, 0xFFD23C, 110, 4);
            NenUI.disc(g, tx, ty, 3, GOLD);
            if (game.done() == 0) g.drawString(font, "▶", tx + 7, ty - 4, GOLD, true);
        }
    }

    /** Tensar y soltar en la franja. */
    private static final class Pry extends GameView {
        private final PryGame game;
        private final int tone;

        Pry(PryGame game, int tone) {
            this.game = game;
            this.tone = tone;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, boolean playing) {
            // La pieza se va inclinando con la tensión; a la izquierda, lo que la sujeta.
            double t = game.tension();
            int bx = x + 40, by = y + 112;
            g.fill(x, by, x + 128, y + MiniGame.H, 0xFF2A1E22);
            g.fill(x, by, x + 128, by + 2, 0xFF7A3C46);
            double lean = -1.32 + t * 0.95 + (t > 0.8 ? Math.sin(System.nanoTime() / 1.6E7) * 0.02 : 0);
            for (int i = 0; i < 62; i++) {
                double curve = lean + i * 0.006;
                int px = bx + (int) Math.round(Math.cos(curve) * i), py = by + (int) Math.round(Math.sin(curve) * i);
                int r = Math.max(1, 8 - i / 8);
                NenUI.disc(g, px, py, r, NenUI.lerp(tone, 0xFF3C2A20, 0.45F - i / 160.0F));
            }
            // Medidor: sube, y pasada la marca roja se parte.
            int mx = x + 152, my = y + 14, mw = 20, mh = 122;
            g.fill(mx - 1, my - 1, mx + mw + 1, my + mh + 1, 0xFF5A5468);
            g.fill(mx, my, mx + mw, my + mh, 0xFF16141E);
            int breakY = my + (int) Math.round(mh * (1 - PryGame.BREAK));
            g.fill(mx, my, mx + mw, breakY, 0xFF7A2226);
            int zoneTop = my + (int) Math.round(mh * (1 - game.center() - game.half())), zoneBottom = my + (int) Math.round(mh * (1 - game.center() + game.half()));
            g.fill(mx, zoneTop, mx + mw, zoneBottom, 0xFF2E6A3E);
            int mid = (zoneTop + zoneBottom) / 2;
            g.fill(mx, mid - 1, mx + mw, mid + 1, GOOD);
            int level = my + mh - (int) Math.round(mh * Math.min(1, t));
            g.fill(mx + 5, level, mx + mw - 5, my + mh, t >= PryGame.BREAK ? BAD : 0xFFFFBE5A);
            g.fill(mx - 4, level - 1, mx + mw + 4, level + 1, 0xFFFFFFFF);
            for (int i = 0; i < PryGame.PULLS; i++) {
                int cy = y + 34 + i * 36, cx = x + 204;
                boolean done = i < game.pull() || i == game.pull() && (game.resting() || game.isOver());
                int c = !done ? i == game.pull() ? GOLD : 0xFF4A4658 : game.note(i) >= 80 ? GOOD : game.note(i) >= 40 ? GOLD : BAD;
                NenUI.disc(g, cx, cy, 11, c);
                NenUI.disc(g, cx, cy, 9, 0xFF12101A);
                g.drawCenteredString(font, done ? String.valueOf(Math.round(game.note(i))) : String.valueOf(i + 1), cx + 1, cy - 4, c);
            }
        }
    }

    /** Mantener el pulso dentro de la banda que se mueve. */
    private static final class Needle extends GameView {
        private final NeedleGame game;
        private final int tone;

        Needle(NeedleGame game, int tone) {
            this.game = game;
            this.tone = tone;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, boolean playing) {
            int w = MiniGame.W - 26, at = (int) (w * NeedleGame.BEHIND / (NeedleGame.AHEAD + NeedleGame.BEHIND));
            for (int i = 0; i < w; i += 2) {
                double when = game.time() + (i - at) * (NeedleGame.AHEAD + NeedleGame.BEHIND) / w;
                int mid = y + (int) Math.round(game.band(when)), half = (int) Math.round(game.half()), core = (int) Math.round(game.half() * 0.55);
                int a = i < at ? 0x50 : 0x90;
                g.fill(x + i, mid - half, x + i + 2, mid + half, NenUI.withAlpha(tone, a / 2));
                g.fill(x + i, mid - core, x + i + 2, mid + core, NenUI.withAlpha(tone, a));
            }
            int ny = y + (int) Math.round(game.needle());
            double off = Math.abs(game.needle() - game.band(game.time()));
            int c = off <= game.half() * 0.55 ? GOOD : off <= game.half() ? GOLD : BAD;
            g.fill(x, ny, x + at - 4, ny + 1, 0xFFC8D0DC);
            g.fill(x, ny - 2, x + 34, ny + 3, 0xFF8C96AA);
            NenUI.glow(g, x + at, ny, 9, c, 120, 4);
            NenUI.disc(g, x + at, ny, 4, c);
            NenUI.disc(g, x + at, ny, 2, 0xFFFFFFFF);
            // El frasco.
            int fx = x + MiniGame.W - 20, fy = y + 18, fh = MiniGame.H - 36;
            g.fill(fx - 1, fy - 1, fx + 13, fy + fh + 1, 0xFFB4BED2);
            g.fill(fx, fy, fx + 12, fy + fh, 0xFF141220);
            int full = (int) Math.round(fh * game.filled());
            g.fill(fx, fy + fh - full, fx + 12, fy + fh, tone);
            g.fill(fx + 2, fy + 2, fx + 3, fy + fh - 2, 0x60FFFFFF);
        }
    }

    /** Pulsar cuando el aro llega al núcleo. */
    private static final class Pulse extends GameView {
        private final PulseGame game;

        Pulse(PulseGame game) { this.game = game; }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, boolean playing) {
            int cx = x + MiniGame.W / 2, cy = y + 66, core = (int) PulseGame.CORE;
            double ring = game.ring(), near = Math.abs(ring - PulseGame.CORE);
            NenUI.glow(g, cx, cy, core + 16, 0xA078F0, near < 6 ? 130 : 70, 8);
            NenUI.disc(g, cx, cy, core, 0xFF3A2468);
            NenUI.disc(g, cx, cy, core - 6, 0xFF7C5AD2);
            NenUI.disc(g, cx, cy, core - 12, 0xFFE0D0FF);
            NenUI.ring(g, cx, cy, core + 1, 2, 0xFFE0D0FF);
            if (!game.resting() && ring > 1) NenUI.ring(g, cx, cy, (int) Math.round(ring) + 1, 2, near < 4 ? GOOD : near < 12 ? GOLD : 0xFF9A8CD2);
            if (game.resting()) {
                double n = game.note(game.beat());
                g.drawCenteredString(font, Component.translatable(n >= 90 ? "hunt.myhunterxh.beat.perfect" : n >= 60 ? "hunt.myhunterxh.beat.good"
                        : n > 0 ? "hunt.myhunterxh.beat.poor" : "hunt.myhunterxh.beat.miss"), cx, cy + 36, n >= 90 ? GOOD : n >= 60 ? GOLD : BAD);
            }
            for (int i = 0; i < PulseGame.BEATS; i++) {
                double n = game.note(i);
                int c = n < 0 ? i == game.beat() ? GOLD : 0xFF4A4658 : n >= 80 ? GOOD : n >= 45 ? GOLD : BAD, px = cx + (i - 2) * 24;
                NenUI.disc(g, px, y + 136, 6, c);
                if (n < 0) NenUI.disc(g, px, y + 136, 4, 0xFF12101A);
            }
        }
    }

    /** Ver el orden en que se encienden los nodos y cerrarlos igual. */
    private static final class Nodes extends GameView {
        private final NodesGame game;

        Nodes(NodesGame game) { this.game = game; }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, boolean playing) {
            int cx = x + MiniGame.W / 2, aura = NenUI.withAlpha(0x8C64E6, (int) (110 * game.fading()));
            NenUI.glow(g, cx, y + 66, 58, 0x8C64E6, (int) (60 * game.fading()), 8);
            NenUI.disc(g, cx, y + 26, 13, aura);
            g.fill(cx - 14, y + 40, cx + 14, y + 84, aura);
            g.fill(cx - 33, y + 42, cx - 16, y + 52, aura);
            g.fill(cx + 16, y + 42, cx + 33, y + 52, aura);
            g.fill(cx - 33, y + 52, cx - 23, y + 82, aura);
            g.fill(cx + 23, y + 52, cx + 33, y + 82, aura);
            g.fill(cx - 14, y + 86, cx - 3, y + 134, aura);
            g.fill(cx + 3, y + 86, cx + 14, y + 134, aura);
            int showing = playing ? game.showing() : -1;
            for (int i = 0; i < game.count(); i++) {
                int nx = x + (int) Math.round(game.x(i)), ny = y + (int) Math.round(game.y(i));
                boolean closed = i < game.closed(), lit = i == showing;
                int c = closed ? GOOD : lit ? 0xFFFFFFFF : game.missed() ? BAD : 0xFFB496F0;
                if (lit) NenUI.glow(g, nx, ny, 16, 0xFFFFFF, 150, 5);
                NenUI.disc(g, nx, ny, 7, c);
                NenUI.disc(g, nx, ny, closed ? 3 : 5, closed ? 0xFF12101A : lit ? 0xFFE0D0FF : 0xFF3A2468);
                if (lit || closed) g.drawCenteredString(font, String.valueOf(i + 1), nx + 1, ny - 4, lit ? 0xFF1A1030 : GOOD);
            }
            Component say = Component.translatable(game.playing() ? "hunt.myhunterxh.nodes.now" : "hunt.myhunterxh.nodes.watch");
            g.drawString(font, say, x + 6, y + 6, game.playing() ? GOLD : DIM, false);
        }
    }
}
