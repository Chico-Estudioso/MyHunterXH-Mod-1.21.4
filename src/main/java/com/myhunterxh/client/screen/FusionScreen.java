package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.fusion.FusionBar;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.fusion.FusionState;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.fusion.Skill;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** La ficha de tu pareja: qué hace cada ataque, con qué se usa y qué armonía pide. Se abre agachándose y pulsando la tecla de fundirse. */
public class FusionScreen extends PickScreen {

    private static final int STAGE_H = 84;

    /** Una fila. {@code slot} es la casilla de la barra, o -1 si no va en ella. */
    private record Line(String kind, String key, String icon, int slot) {}

    private final Pair pair;
    private final List<Line> lines = new ArrayList<>();

    public FusionScreen(Pair pair) {
        super(Component.translatable(pair.key()));
        this.pair = pair;
        for (int i = 0; i < pair.skills.size(); i++) {
            Skill s = pair.skills.get(i);
            lines.add(new Line(i == Pair.POWER ? "power" : i == Pair.FINISH ? "finish" : "attack", s.key(), s.id(), i));
        }
        lines.add(new Line("move", pair.moveKey(), "mover_" + pair.id, -1));
        lines.add(new Line("all", "fusion.myhunterxh.rafaga", "rafaga", -1));
        lines.add(new Line("all", Pair.HANDS.key(), Pair.HANDS.id(), Pair.GRAB));
        lines.add(new Line("all", "fusion.myhunterxh.rebote", "", -1));
    }

    /** Para las fotos. */
    public FusionScreen at(int i) {
        select(i);
        return this;
    }

    private static Component tr(String key, Object... args) { return Component.translatable("screen.myhunterxh.fusion." + key, args); }

    private int harmony() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? 0 : cap.fusion().harmony(pair);
    }

    @Override protected int count() { return lines.size(); }
    @Override protected int headH() { return HEAD + 18; }
    @Override protected int rowH() { return 22; }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        int color = 0xFF000000 | pair.color, harmony = harmony();
        g.drawString(this.font, tr("harmony"), x, y + 2, DIM, false);
        int from = x + this.font.width(tr("harmony")) + 6, wide = 120;
        bar(g, from, y + 4, wide, 5, harmony / 100.0F, color);
        for (int slot : new int[] {0, Pair.POWER, 2, Pair.FINISH}) {
            int at = from + wide * FusionState.needs(slot) / 100;
            g.fill(at - 1, y + 2, at, y + 11, harmony >= FusionState.needs(slot) ? 0xFFFFFFFF : OFF);
        }
        g.drawString(this.font, String.valueOf(harmony), from + wide + 6, y + 2, color, false);
        Component lasts = tr("lasts", FusionState.length(harmony) / 20, NenConfig.COMMON.fusionWait.get() / 60);
        g.drawString(this.font, lasts, x + w - this.font.width(lasts), y + 2, DIM, false);
    }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        Line line = lines.get(i);
        boolean open = line.slot < 0 || FusionState.opens(line.slot, harmony());
        cell(g, x, y, w, h, on, hover, open ? 0xFF000000 | pair.color : OFF);
        if (!line.icon.isEmpty()) icon(g, line.icon, x + 5, y + (h - 16) / 2, 16);
        String key = line.slot >= 0 ? String.valueOf(line.slot + 1) : "";
        g.drawString(this.font, key, x + w - 8 - this.font.width(key), y + h / 2 - 4, open ? GOLD : OFF, false);
        NenUI.fitText(g, this.font, Component.translatable(line.key), x + 26, y + h / 2 - 4, w - 44, !open ? OFF : on ? GOLD : TEXT);
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        Line line = lines.get(i);
        stage(g, x, y, w, STAGE_H, pair.color);
        int cx = x + w / 2, cy = y + STAGE_H / 2;
        float beat = (float) Math.sin(Util.getMillis() / 420.0);
        NenUI.glow(g, cx, cy, 34 + Math.round(3 * beat), pair.color, 110, 9);
        if (!line.icon.isEmpty()) icon(g, line.icon, cx - 24, cy - 24 + Math.round(2 * beat), 48);
        else for (int n = 0; n < 3; n++) NenUI.ring(g, cx, cy, 10 + n * 8 + Math.round(beat * n), 2, NenUI.withAlpha(pair.color, 255 - n * 70));
        int ty = y + STAGE_H + 7;
        g.drawString(this.font, Component.translatable(line.key), x, ty, 0xFF000000 | NenUI.lerp(0xFF000000 | pair.color, 0xFFFFFFFF, 0.25F), false);
        Component kind = tr("kind." + line.kind);
        g.drawString(this.font, kind, x + w - this.font.width(kind), ty, DIM, false);
        ty = lines(g, Component.translatable(line.key + ".desc"), x, ty + 13, w, 7, TEXT) + 4;
        if (line.slot < 0) return;
        if (!FusionState.opens(line.slot, harmony())) {
            lines(g, tr("needs", FusionState.needs(line.slot)), x, ty, w, 1, BAD);
        } else if (line.slot == Pair.FINISH) {
            lines(g, tr("once"), x, ty, w, 2, DIM);
        } else {
            Skill s = pair.skill(line.slot);
            Component rest = tr("rest", Math.max(1, Math.round(s.seconds() * NenConfig.COMMON.fusionRest.get())));
            lines(g, s.hold() > 0 ? rest.copy().append(" · ").append(tr("hold")) : rest, x, ty, w, 1, DIM);
        }
    }

    private static void icon(GuiGraphics g, String id, int x, int y, int side) {
        g.blit(RenderType::guiTextured, FusionBar.icon(id), x, y, 0, 0, side, side, side, side);
    }
}
