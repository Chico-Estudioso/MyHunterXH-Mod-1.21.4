package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.NenClientGameEvents;
import com.myhunterxh.nen.QuickUse;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * La forma de casi todas las pantallas de elegir algo: una lista (o rejilla) a la izquierda y, a la derecha, la ficha en grande
 * de lo que tienes elegido. Aquí viven la rueda, las flechas del teclado, la barra y el botón de volver.
 */
public abstract class PickScreen extends NenScreen {

    protected static final int W = 440;
    protected static final int H = 245;
    protected static final int GAP = 3;

    protected int sel;
    protected int scroll;

    protected PickScreen(Component title) {
        super(title);
    }

    // ── Lo que dice cada pantalla ─────────────────────────────────────────────

    protected abstract int count();

    protected abstract void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover);

    protected abstract void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY);

    /** Lo que va entre el título y la lista: pestañas, saldo... Su sitio lo reserva {@link #headH()}. */
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {}

    protected boolean headClick(double mx, double my) { return false; }

    /** Al pinchar una fila; elegirla ya está hecho. {@code again}: ya lo estaba. */
    protected void picked(int i, int button, boolean again) {}

    protected int headH() { return HEAD; }
    protected int footH() { return 8; }
    protected int listW() { return 170; }
    protected int rowH() { return 20; }
    protected int cols() { return 1; }

    /** El gesto que se puede apagar desde aquí, o null. Su interruptor va arriba a la derecha. */
    protected QuickUse quick() { return null; }

    protected String backLabel() { return closeLabel(); }
    protected void back() { onClose(); }

    // ── Medidas ───────────────────────────────────────────────────────────────

    protected int left() { return (this.width - W) / 2; }
    protected int top() { return (this.height - H) / 2; }
    protected int listX() { return left() + 8; }
    protected int listY() { return top() + headH(); }
    protected int bodyH() { return H - headH() - footH(); }
    protected int detailX() { return listX() + listW() + 12; }
    protected int detailW() { return left() + W - 8 - detailX(); }

    private int cellW() { return (listW() + GAP) / cols() - GAP; }
    private int visible() { return Math.max(1, (bodyH() + GAP) / rowH()); }
    private int total() { return (count() + cols() - 1) / cols(); }
    private int maxScroll() { return Math.max(0, total() - visible()); }

    private int at(double mx, double my) {
        for (int i = scroll * cols(); i < Math.min(count(), (scroll + visible()) * cols()); i++) {
            if (hit(mx, my, cellX(i), cellY(i), cellW(), rowH() - GAP)) return i;
        }
        return -1;
    }

    private int cellX(int i) { return listX() + i % cols() * (cellW() + GAP); }
    private int cellY(int i) { return listY() + (i / cols() - scroll) * rowH(); }

    /** Elige una fila y la deja a la vista. */
    protected void select(int i) {
        sel = Math.max(0, Math.min(count() - 1, i));
        int line = sel / cols();
        scroll = Math.max(0, Math.min(maxScroll(), Math.max(line - visible() + 1, Math.min(scroll, line))));
    }

    // ── El interruptor ────────────────────────────────────────────────────────

    private static final int PILL = 22;

    private boolean isOff() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap != null && quick().isOff(cap);
    }

    private Component state() { return Component.translatable("quick.myhunterxh." + (isOff() ? "off" : "on")); }
    private int pillX() { return left() + W - 8 - PILL; }

    protected boolean overSwitch(double mx, double my) {
        int text = quick() == null ? 0 : this.font.width(state()) + 5;
        return quick() != null && hit(mx, my, pillX() - text, top() + 4, PILL + text, 12);
    }

    private void drawSwitch(GuiGraphics g, int mouseX, int mouseY) {
        boolean off = isOff(), hover = overSwitch(mouseX, mouseY);
        int x = pillX(), y = top() + 5, color = off ? OFF : GOOD;
        g.drawString(this.font, state(), x - 5 - this.font.width(state()), y + 1, hover ? TEXT : off ? BAD : GOOD, false);
        g.fill(x + 1, y, x + PILL - 1, y + 10, hover ? 0xFF3A3450 : 0xFF24202E);
        g.fill(x, y + 1, x + PILL, y + 9, hover ? 0xFF3A3450 : 0xFF24202E);
        int k = off ? x + 1 : x + PILL - 10;
        g.fill(k + 1, y + 1, k + 8, y + 9, color);
        g.fill(k, y + 2, k + 9, y + 8, color);
    }

    // ── Dibujo y entrada ──────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        if (sel >= count()) sel = Math.max(0, count() - 1);
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        int l = left(), t = top();
        frame(g, l, t, W, H, this.title, backLabel(), mouseX, mouseY);
        head(g, l + 8, t + HEAD, W - 16, mouseX, mouseY);
        if (quick() != null) drawSwitch(g, mouseX, mouseY);
        int over = at(mouseX, mouseY);
        for (int i = scroll * cols(); i < Math.min(count(), (scroll + visible()) * cols()); i++) {
            row(g, i, cellX(i), cellY(i), cellW(), rowH() - GAP, i == sel, i == over);
        }
        if (maxScroll() > 0) {
            int x = listX() + listW() + 3, track = visible() * rowH() - GAP, thumb = Math.max(14, track * visible() / total());
            g.fill(x, listY(), x + 2, listY() + track, 0xFF24242E);
            int ty = listY() + (track - thumb) * scroll / maxScroll();
            g.fill(x, ty, x + 2, ty + thumb, GOLD);
        }
        if (count() > 0) detail(g, sel, detailX(), listY(), detailW(), bodyH(), mouseX, mouseY);
        drawActs(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partial);
        late(g, over, mouseX, mouseY);
        if (overSwitch(mouseX, mouseY)) g.renderTooltip(this.font, this.font.split(Component.translatable("quick.myhunterxh." + quick().id + ".what"), 200), mouseX, mouseY);
    }

    /** Lo que va por encima de todo: los letreros que salen con el ratón. */
    protected void late(GuiGraphics g, int over, int mouseX, int mouseY) {}

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, backLabel())) {
            back();
            return true;
        }
        if (overSwitch(mx, my)) {
            click();
            NenClientGameEvents.flip(quick());
            return true;
        }
        if (headClick(mx, my)) return true;
        int i = at(mx, my);
        if (i >= 0) {
            click();
            boolean again = sel == i;
            sel = i;
            picked(i, button, again);
            return true;
        }
        return press(mx, my) || super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(dy)));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int step = switch (key) {
            case GLFW.GLFW_KEY_DOWN -> cols();
            case GLFW.GLFW_KEY_UP -> -cols();
            case GLFW.GLFW_KEY_RIGHT -> cols() > 1 ? 1 : 0;
            case GLFW.GLFW_KEY_LEFT -> cols() > 1 ? -1 : 0;
            default -> 0;
        };
        if (step != 0 && count() > 0) {
            if (sel + step >= 0 && sel + step < count()) select(sel + step);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
