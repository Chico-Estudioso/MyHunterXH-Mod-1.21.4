package com.myhunterxh.client.clash;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.hud.NenHudRenderer;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.hatsu.clash.Rhythm;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.ClashPacket;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** El choque en pantalla: el aviso de que toca soltar, el aro que se cierra, los compases, cómo va y cómo ha acabado. */
public final class ClashOverlay implements LayeredDraw.Layer {

    private static final int R = 13, FAR = 36, BAR = 132;
    private static final int GOOD = 0xFF7CFFB0, BAD = 0xFFFF5A4A;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        INenCapability cap = ClientNenData.localPlayer();
        if (mc.player == null || mc.level == null || mc.options.hideGui || cap == null) return;
        float part = delta.getGameTimeDeltaPartialTick(false);
        ClashPacket now = ClientClash.now();
        if (now == null) {
            if (ClientClash.readyFor() >= 0) ready(g, mc.font, ClientClash.readyFor() + part);
            return;
        }
        Entity foe = mc.level.getEntity(now.foe());
        Component name = foe == null ? Component.empty() : foe.getDisplayName();
        if (ClientClash.isOver()) {
            over(g, mc.font, now.state(), cap.auraColor(), ClientClash.endedFor() + part);
            return;
        }
        draw(g, mc, now, ClientClash.rhythm(), ClientClash.time() + part, cap.auraColor(), name, ClientClash.pressedFor(), ClientClash.pressedWell());
    }

    /** Soltar ahora haría chocar. */
    public static void ready(GuiGraphics g, Font font, float age) {
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        float beat = 0.5F + 0.5F * Mth.sin(age * 0.9F);
        NenUI.ring(g, cx, cy, R + Math.round(3 * beat), 2, NenUI.withAlpha(0xFFE08A, 150 + (int) (105 * beat)));
        NenUI.ring(g, cx, cy, R + 7, 1, NenUI.withAlpha(0xFFE08A, 90));
        big(g, font, Component.translatable("hud.myhunterxh.clash.ready"), cx, cy + 25, 1.5F, 0xFFFFE08A);
    }

    /** Un aro que se cierra sobre otro. {@code left}: lo que falta, de 1 a 0. */
    public static void ring(GuiGraphics g, int cx, int cy, float left, boolean now, int color) {
        if (now) NenUI.glow(g, cx, cy, R, color, 60, 3);
        NenUI.ring(g, cx, cy, R, 3, now ? 0xFFFFFFFF : NenUI.withAlpha(color, 255));
        if (left > 0.02F) NenUI.ring(g, cx, cy, R + Math.round(FAR * left), 2, NenUI.withAlpha(color, 90 + Math.round(165 * (1 - left))));
    }

    /** @param t ticks desde que empezó, según esta pantalla; {@code pressed}, los que hace que se ha pulsado, o -1 */
    public static void draw(GuiGraphics g, Minecraft mc, ClashPacket now, Rhythm rhythm, float t, int mine, Component foe, int pressed, boolean well) {
        Font font = mc.font;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2, theirs = now.color();
        int beat = 1;
        while (beat < rhythm.beats() && t > rhythm.at(beat) + Rhythm.MARGIN) beat++;
        boolean onBeat = rhythm.isOnBeat(t);
        float left = Mth.clamp((rhythm.at(beat) - t) / (beat == 1 ? Rhythm.LEAD : now.every()), 0, 1);
        ring(g, cx, cy, left, onBeat, mine);
        if (pressed >= 0 && pressed < 7) NenUI.ring(g, cx, cy, R + 2 + pressed * 2, 2, NenUI.withAlpha(well ? GOOD : BAD, 230 - pressed * 30));

        // Los compases, encima de la mira.
        int gap = 13, x0 = cx - gap * (rhythm.beats() - 1) / 2, y = cy - 62;
        for (int i = 1; i <= rhythm.beats(); i++) {
            int x = x0 + gap * (i - 1);
            boolean gone = t > rhythm.at(i) + Rhythm.MARGIN;
            NenUI.disc(g, x, y, 5, 0xB0100E18);
            if (rhythm.wasHit(i)) NenUI.disc(g, x, y, 4, 0xFF000000 | mine);
            else if (rhythm.wasMissed(i) || gone) NenUI.disc(g, x, y, 2, BAD);
            NenUI.ring(g, x, y, 5, 1, i == beat && !gone ? 0xFFFFFFFF : 0xFF6A6676);
        }

        // Cómo va: quien gana empuja la raya hacia el otro.
        int bx = cx - BAR / 2, by = cy + 45; // debajo queda el sitio de los avisos de Minecraft
        float share = Mth.clamp(0.5F + (now.mine() - now.theirs()) * 0.1F, 0.1F, 0.9F);
        int split = bx + Math.round(BAR * share);
        g.fill(bx - 2, by - 2, bx + BAR + 2, by + 8, 0xC0100E18);
        g.fillGradient(bx, by, split, by + 6, 0xFF000000 | mine, NenUI.withAlpha(mine, 150));
        g.fillGradient(split, by, bx + BAR, by + 6, 0xFF000000 | theirs, NenUI.withAlpha(theirs, 150));
        g.fill(split - 1, by - 3, split + 1, by + 9, 0xFFFFFFFF);
        String a = String.valueOf(now.mine()), b = String.valueOf(now.theirs());
        g.drawString(font, a, bx - 7 - font.width(a), by - 1, 0xFFFFFFFF, true);
        g.drawString(font, b, bx + BAR + 7, by - 1, 0xFFFFFFFF, true);
        g.drawString(font, Component.translatable("hud.myhunterxh.clash.you"), bx, by + 11, 0xFF000000 | mine, true);
        g.drawString(font, foe, bx + BAR - font.width(foe), by + 11, 0xFF000000 | theirs, true);

        if (t < rhythm.at(2)) {
            Component key = Component.translatable("hud.myhunterxh.clash.key", mc.options.keyAttack.getTranslatedKeyMessage());
            g.drawCenteredString(font, key, cx, cy + 24, onBeat ? 0xFFFFFFFF : 0xFFFFE08A);
        }
    }

    /** Cómo ha acabado. */
    public static void over(GuiGraphics g, Font font, ClashPacket.State how, int mine, float age) {
        float show = Mth.clamp((ClientClash.SHOWN - age) / 10, 0, 1);
        if (show <= 0.03F) return;
        int color = how == ClashPacket.State.WON ? mine : how == ClashPacket.State.LOST ? BAD : 0xFFD8D4E4, cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        if (age < 8) NenHudRenderer.edgeVignette(g, NenUI.withAlpha(color, (int) (120 * (1 - age / 8))), 60);
        if (age < 10) NenUI.ring(g, cx, cy, R + Math.round(age * 6), 2, NenUI.withAlpha(color, (int) (220 * (1 - age / 10))));
        String key = "hud.myhunterxh.clash." + how.name().toLowerCase(java.util.Locale.ROOT);
        big(g, font, Component.translatable(key), cx, cy + 25, 1.5F, (int) (255 * show) << 24 | color & 0xFFFFFF);
    }

    private static void big(GuiGraphics g, Font font, Component text, int cx, int y, float size, int color) {
        g.pose().pushPose();
        g.pose().translate(cx, y, 0);
        g.pose().scale(size, size, 1);
        g.drawCenteredString(font, text, 0, 0, color);
        g.pose().popPose();
    }
}
