package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.innate.InnateAbility;
import com.myhunterxh.nen.innate.InnateBuild;
import com.myhunterxh.nen.innate.InnateOath;
import com.myhunterxh.network.InnateChoicePacket;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * El eco: elegir la habilidad nata al renacer. A la izquierda los núcleos y quien la va a llevar; a la derecha sus tres
 * diales, sus contrapartes y los puntos que quedan. Es para siempre, así que el botón pide confirmarlo.
 */
public class InnateCreatorScreen extends NenScreen {

    private static final int W = 424;
    private static final int H = 246;
    private static final int SIDE = 118;
    private static final int CORE_H = 18;
    private static final int CORE_GAP = 2;
    private static final int DIAL_H = 24;

    private static final int GOLD = 0xFFFFD23C;
    private static final int BORDER = 0xFFB8860B;
    private static final int TEXT = 0xFFE4E4EE;
    private static final int DIM = 0xFF9A9AAC;
    private static final int OFF = 0xFF5A5668;
    private static final int CELL = 0xFF1A1622;
    private static final int CELL_ON = 0xFF2A2440;
    private static final int BAD = 0xFFFF6A5A;

    private InnateAbility ability = InnateAbility.DEVORADOR;
    private final int[] levels = new int[InnateAbility.DIALS];
    private final Set<InnateOath> oaths = EnumSet.noneOf(InnateOath.class);
    private ElementAffinity element = ElementAffinity.FUEGO;
    /** Puntos de más por el prestigio. */
    private int extra;
    private boolean confirming;
    private boolean sent;

    public InnateCreatorScreen() {
        super(Component.translatable("screen.myhunterxh.innate.title"));
        INenCapability cap = ClientNenData.localPlayer();
        if (cap != null) extra = cap.innate().extraPoints();
    }

    /** Con algo ya puesto, para enseñarla. */
    public InnateCreatorScreen(InnateBuild shown) {
        this();
        ability = shown.ability();
        element = shown.element();
        oaths.addAll(shown.oaths());
        System.arraycopy(shown.levels(), 0, levels, 0, levels.length);
    }

    private InnateBuild build() {
        return new InnateBuild(ability, levels.clone(), EnumSet.copyOf(oaths.isEmpty() ? EnumSet.noneOf(InnateOath.class) : oaths),
                ability == InnateAbility.ELEMENTO ? element : ElementAffinity.NONE);
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return Math.max(2, (this.height - H) / 2); }
    private int rx() { return left() + SIDE + 16; }
    private int rw() { return W - SIDE - 24; }
    private int coreY(int i) { return top() + 24 + i * (CORE_H + CORE_GAP); }
    private int dialY(int i) { return top() + 74 + i * DIAL_H; }
    private int oathX(int i) { return rx() + i % 2 * (rw() / 2 + 1); }
    private int oathY(int i) { return top() + 177 + i / 2 * 15; }
    private int oathW() { return rw() / 2 - 1; }
    private int elementX(int i) { return rx() + 62 + i * 18; }
    private int elementY() { return top() + 149; }

    private static Component tr(String key, Object... args) {
        return Component.translatable("screen.myhunterxh.innate." + key, args);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ── Dibujo ────────────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top();
        NenUI.cardPanel(g, l, t, W, H);
        g.drawCenteredString(this.font, this.title, l + W / 2, t + 7, GOLD);
        drawBackChip(g, l + 6, t + 4, mouseX, mouseY, tr("later").getString());

        InnateAbility pointed = null;
        for (InnateAbility a : InnateAbility.values()) if (core(g, a, l + 8, coreY(a.ordinal()), mouseX, mouseY)) pointed = a;
        self(g, l + 8, coreY(InnateAbility.values().length), t + H - 8, mouseX, mouseY);

        int x = rx(), w = rw();
        g.drawString(this.font, Component.translatable(ability.key()), x, t + 24, ability.color(), false);
        wrap(g, Component.translatable(ability.key() + ".desc"), x, t + 34, w, 2, TEXT);
        wrap(g, Component.translatable(ability.key() + ".use", Component.keybind("key.myhunterxh.innate")), x, t + 54, w, 2, DIM);
        for (int i = 0; i < InnateAbility.DIALS; i++) dial(g, i, mouseX, mouseY);
        if (ability == InnateAbility.ELEMENTO) elements(g, mouseX, mouseY);

        g.drawString(this.font, tr("oaths", oaths.size(), InnateBuild.MAX_OATHS), x, t + 166, GOLD, false);
        InnateOath hovered = null;
        for (InnateOath oath : InnateOath.values()) if (oath(g, oath, mouseX, mouseY)) hovered = oath;

        InnateBuild now = build();
        int by = t + H - 21;
        g.drawString(this.font, tr("points", now.left(extra), now.budget(extra)), x, by + 4, now.left(extra) < 0 ? BAD : now.left(extra) > 0 ? GOLD : TEXT, false);
        boolean over = in(mouseX, mouseY, x + w - 150, by, 150, 15);
        NenUI.button(g, this.font, tr(confirming ? "confirm" : "awaken"), x + w - 150, by, 150, 15, now.isValid(extra), over || confirming);

        if (pointed != null && pointed != ability) {
            g.renderTooltip(this.font, Component.translatable(pointed.key() + ".short"), mouseX, mouseY);
        }
        if (hovered != null) {
            g.renderTooltip(this.font, this.font.split(Component.translatable(hovered.key() + ".desc",
                    percent(hovered)), 170), mouseX, mouseY);
        }
    }

    private static String percent(InnateOath oath) {
        NenConfig c = NenConfig.COMMON;
        return String.valueOf(Math.round(100 * switch (oath) {
            case FRAGIL -> c.oathFragile.get();
            case AURA_LENTA -> c.oathSlowAura.get();
            case AL_LIMITE -> c.oathEdge.get();
            default -> 0.0;
        }));
    }

    private boolean core(GuiGraphics g, InnateAbility a, int x, int y, int mouseX, int mouseY) {
        boolean on = a == ability, hover = in(mouseX, mouseY, x, y, SIDE, CORE_H);
        g.fill(x, y, x + SIDE, y + CORE_H, on ? CELL_ON : CELL);
        g.fill(x, y, x + 2, y + CORE_H, on || hover ? a.color() : BORDER);
        g.pose().pushPose();
        g.pose().translate(x + 13, y + CORE_H / 2.0F, 0);
        g.pose().scale(0.7F, 0.7F, 1.0F);
        emblem(g, a, 0, 0, on);
        g.pose().popPose();
        NenUI.fitText(g, this.font, Component.translatable(a.key()), x + 25, y + 5, SIDE - 28, on ? a.color() : hover ? TEXT : DIM);
        return hover;
    }

    /** Un dibujo por núcleo: una boca que se cierra, un orbe, un latido, dos ojos, un libro, una puntada y un filo. */
    private static void emblem(GuiGraphics g, InnateAbility a, int cx, int cy, boolean on) {
        float time = on ? Util.getMillis() % 2000 / 2000.0F : 0.3F;
        int color = on ? a.color() : NenUI.withAlpha(a.color(), 130);
        if (on) NenUI.glow(g, cx, cy, 8, a.color(), 90, 4);
        switch (a) {
            case DEVORADOR -> {
                float bite = 0.06F + 0.09F * (float) Math.abs(Math.sin(time * Math.PI * 2));
                NenUI.arc(g, cx, cy, 10, 6, 0.25F + bite, 1.0F, color);
                NenUI.arc(g, cx, cy, 10, 6, 0.0F, 0.25F - bite, color);
            }
            case ELEMENTO -> {
                NenUI.disc(g, cx, cy, 5, color);
                NenUI.arc(g, cx, cy, 10, 2, time, Math.min(1.0F, time + 0.35F), color);
                if (time > 0.65F) NenUI.arc(g, cx, cy, 10, 2, 0.0F, time - 0.65F, color);
            }
            case PULSO -> {
                NenUI.ring(g, cx, cy, 4, 2, color);
                NenUI.ring(g, cx, cy, 11 - (int) (time * 7), 1, color);
            }
            case OJOS -> {
                int open = time > 0.92F ? 1 : 4;
                for (int side = -6; side <= 6; side += 12) {
                    for (int y = -open; y <= open; y++) {
                        int half = 5 - Math.abs(y);
                        g.fill(cx + side - half, cy + y, cx + side + half, cy + y + 1, color);
                    }
                    if (open > 1) g.fill(cx + side - 1, cy - 2, cx + side + 1, cy + 2, CELL);
                }
            }
            case LADRONA -> {
                g.fill(cx - 10, cy - 7, cx - 1, cy + 8, color);
                g.fill(cx + 1, cy - 7, cx + 10, cy + 8, color);
                // La hoja que pasa.
                int turn = Math.round(8 * (float) Math.cos(time * Math.PI));
                g.fill(Math.min(cx, cx + turn), cy - 5, Math.max(cx, cx + turn) + 1, cy + 6, CELL_ON);
            }
            case HILO -> {
                int sewn = on ? Math.round(time * 20) : 20;
                for (int i = 0; i < sewn; i++) {
                    int y = cy + Math.round(5 * (float) Math.sin(i * 0.63F));
                    g.fill(cx - 10 + i, y, cx - 9 + i, y + 2, color);
                }
                g.fill(cx - 10 + sewn, cy - 1, cx - 5 + sewn, cy, 0xFFE4E4EE);
            }
            case SANGRE -> {
                for (int i = 0; i < 15; i++) g.fill(cx - 7 + i, cy + 6 - i, cx - 4 + i, cy + 8 - i, color);
                g.fill(cx - 9, cy + 3, cx - 1, cy + 5, NenUI.withAlpha(color, 200));
                int shine = Math.round(time * 14);
                if (on) g.fill(cx - 7 + shine, cy + 6 - shine, cx - 5 + shine, cy + 8 - shine, 0xFFFFFFFF);
            }
        }
    }

    /** Quien la va a llevar, con la habilidad latiéndole dentro. */
    private void self(GuiGraphics g, int x, int y, int bottom, int mouseX, int mouseY) {
        g.fill(x, y, x + SIDE, bottom, 0xFF0A0A12);
        g.fillGradient(x, y + (bottom - y) / 3, x + SIDE, bottom, 0x00000000, NenUI.withAlpha(ability.color(), 70));
        g.fill(x, bottom - 1, x + SIDE, bottom, ability.color());
        float beat = 1.0F - Util.getMillis() % 1200 / 1200.0F;
        NenUI.glow(g, x + SIDE / 2, (y + bottom) / 2 - 4, 16 + (int) (6 * beat), ability.color(), (int) (40 + 70 * beat * beat), 6);
        NenUI.playerModel(g, x + SIDE / 2, bottom - 4, 34, mouseX, mouseY);
    }

    private void dial(GuiGraphics g, int i, int mouseX, int mouseY) {
        int x = rx(), y = dialY(i), right = x + rw();
        g.fill(x, y, right, y + DIAL_H - 2, CELL);
        g.drawString(this.font, Component.translatable(ability.dialKey(i)), x + 5, y + 2, GOLD, false);
        g.drawString(this.font, dialText(build(), i), x + 5, y + 12, TEXT, false);

        step(g, "-", right - 78, y + 5, levels[i] > 0, mouseX, mouseY);
        for (int n = 1; n <= InnateAbility.MAX_LEVEL; n++) {
            int px = right - 60 + (n - 1) * 13;
            g.fill(px, y + 6, px + 11, y + 16, n <= levels[i] ? ability.color() : 0xFF2C2838);
        }
        step(g, "+", right - 18, y + 5, canRaise(i), mouseX, mouseY);
    }

    /** Lo que hace el dial {@code i} con su cifra. */
    static Component dialText(InnateBuild build, int i) {
        InnateAbility ability = build.ability();
        double value = NenConfig.COMMON.innateDial(ability, i, build.levels()[i]);
        if (ability == InnateAbility.PULSO && i == 0) value /= 20.0; // el margen se configura en ticks y se lee en segundos
        return Component.translatable(ability.dialKey(i) + ".value", number(value));
    }

    private static String number(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.2f", v).replaceAll("0+$", "");
    }

    private boolean canRaise(int i) {
        return levels[i] < InnateAbility.MAX_LEVEL
                && build().left(extra) >= InnateBuild.cost(levels[i] + 1) - InnateBuild.cost(levels[i]);
    }

    private void step(GuiGraphics g, String sign, int x, int y, boolean active, int mouseX, int mouseY) {
        NenUI.button(g, this.font, Component.literal(sign), x, y, 13, 12, active, active && in(mouseX, mouseY, x, y, 13, 12));
    }

    private void elements(GuiGraphics g, int mouseX, int mouseY) {
        int y = elementY();
        g.drawString(this.font, tr("element"), rx(), y + 2, GOLD, false);
        for (int i = 0; i < InnateBuild.ELEMENTS.size(); i++) {
            ElementAffinity e = InnateBuild.ELEMENTS.get(i);
            int x = elementX(i);
            boolean on = e == element, hover = in(mouseX, mouseY, x, y, 16, 12);
            g.fill(x - 1, y - 1, x + 17, y + 13, on ? 0xFFFFFFFF : hover ? GOLD : 0xFF2C2838);
            g.fill(x, y, x + 16, y + 12, 0xFF000000 | e.getColor());
        }
        g.drawString(this.font, element.getDisplayName(), elementX(InnateBuild.ELEMENTS.size()) + 3, y + 2,
                0xFF000000 | element.getColor(), false);
    }

    private boolean oath(GuiGraphics g, InnateOath oath, int mouseX, int mouseY) {
        int i = oath.ordinal(), x = oathX(i), y = oathY(i), w = oathW();
        boolean on = oaths.contains(oath), hover = in(mouseX, mouseY, x, y, w, 13);
        boolean can = on || oaths.size() < InnateBuild.MAX_OATHS;
        g.fill(x, y, x + w, y + 13, on ? 0xFF3A1A22 : hover && can ? CELL_ON : CELL);
        g.fill(x, y, x + 2, y + 13, on ? BAD : BORDER);
        g.drawString(this.font, Component.translatable(oath.key()), x + 6, y + 3, on ? TEXT : can ? DIM : OFF, false);
        String points = "+" + oath.points();
        g.drawString(this.font, points, x + w - 4 - this.font.width(points), y + 3, on || can ? GOLD : OFF, false);
        return hover;
    }

    private void wrap(GuiGraphics g, Component text, int x, int y, int w, int max, int color) {
        List<FormattedCharSequence> lines = this.font.split(text, w);
        for (int i = 0; i < Math.min(max, lines.size()); i++) g.drawString(this.font, lines.get(i), x, y + i * 10, color, false);
    }

    // ── Entrada ───────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left(), t = top();
        if (inBackChip(mx, my, l + 6, t + 4, tr("later").getString())) {
            onClose();
            return true;
        }
        if (in(mx, my, rx() + rw() - 150, t + H - 21, 150, 15)) {
            if (build().isValid(extra) && confirming) send(build());
            else confirming = build().isValid(extra);
            return true;
        }
        confirming = false; // cualquier cambio vuelve a pedir confirmación
        for (InnateAbility a : InnateAbility.values()) {
            if (in(mx, my, l + 8, coreY(a.ordinal()), SIDE, CORE_H)) {
                if (a != ability) java.util.Arrays.fill(levels, 0);
                ability = a;
                return true;
            }
        }
        for (int i = 0; i < levels.length; i++) {
            int right = rx() + rw(), y = dialY(i) + 5;
            if (levels[i] > 0 && in(mx, my, right - 78, y, 13, 12)) { levels[i]--; return true; }
            if (canRaise(i) && in(mx, my, right - 18, y, 13, 12)) { levels[i]++; return true; }
        }
        if (ability == InnateAbility.ELEMENTO) {
            for (int i = 0; i < InnateBuild.ELEMENTS.size(); i++) {
                if (in(mx, my, elementX(i), elementY(), 16, 12)) {
                    element = InnateBuild.ELEMENTS.get(i);
                    return true;
                }
            }
        }
        for (InnateOath oath : InnateOath.values()) {
            if (!in(mx, my, oathX(oath.ordinal()), oathY(oath.ordinal()), oathW(), 13)) continue;
            // Quitarla puede dejar los puntos en negativo: se ve en rojo y no deja despertar hasta bajar un dial.
            if (!oaths.remove(oath) && oaths.size() < InnateBuild.MAX_OATHS) oaths.add(oath);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private void send(InnateBuild chosen) {
        if (!sent) {
            sent = true;
            PacketDistributor.sendToServer(InnateChoicePacket.of(chosen));
        }
        super.onClose();
    }

    /** Cerrar es dejarlo para más tarde: se vuelve a abrir desde la Tarjeta o al entrar en la partida. */
    @Override
    public void onClose() { send(null); }

    @Override
    public boolean isPauseScreen() { return false; }
}
