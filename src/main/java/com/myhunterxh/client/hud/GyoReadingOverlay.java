package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.RivalSheet;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.HunterAttributes;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;

/**
 * Con Gyo activo, junto a la mira: nombre y vida del rival, su hexágono con el tuyo encima y el veredicto. Lo que
 * no lees por falta de Percepción sale como «?».
 */
public final class GyoReadingOverlay implements LayeredDraw.Layer {

    private static final int W = 104;
    private static final int H = 104;
    private static final int R = 24;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) return;
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null || cap.getGyoActiveTicks() <= 0) return;
        RivalSheet foe = ClientNenData.reading();
        if (foe == null) return;

        Font font = mc.font;
        int x = g.guiWidth() / 2 + 36;
        int y = g.guiHeight() / 2 - H / 2;
        int foeColor = foe.type() == null ? 0xFFFF4650 : 0xFF000000 | foe.type().getColor();
        g.fill(x, y, x + W, y + H, 0xB00C0A12);
        g.fill(x, y, x + W, y + 1, foeColor);

        g.drawString(font, font.plainSubstrByWidth(foe.name().getString(), W - 8), x + 4, y + 4, 0xFFFFFFFF, false);
        // Vida: a partir de Percepción 30.
        g.fill(x + 4, y + 14, x + W - 4, y + 18, 0xFF2A1218);
        if (foe.health() >= 0 && foe.maxHealth() > 0) {
            int w = Math.round((W - 8) * Math.min(1.0F, foe.health() / foe.maxHealth()));
            g.fill(x + 4, y + 14, x + 4 + w, y + 18, 0xFFE0563C);
            String hp = (int) Math.ceil(foe.health()) + "/" + (int) Math.ceil(foe.maxHealth());
            g.drawString(font, hp, x + W - 4 - font.width(hp), y + 20, 0xFFB0B0C0, false);
        } else {
            g.drawCenteredString(font, "?", x + W / 2, y + 12, 0xFF9A9AAA);
        }

        int cx = x + W / 2;
        int cy = y + 60;
        NenUI.radarGrid(g, cx, cy, R, 2, 0xFF46425C, 0xFF322F44);
        NenUI.radarShape(g, cx, cy, R, foe.values(), 0x66FF4650, 0xFFFF4650);
        NenUI.radarShape(g, cx, cy, R, HunterAttributes.values(cap), 0x3364C8FF, 0xFF64C8FF);
        for (HunterAttribute a : HunterAttribute.values()) {
            int i = a.ordinal();
            String label = foe.values()[i] < 0 ? "?" : Component.translatable(a.key() + ".short").getString();
            int lx = NenUI.radarVertexX(cx, i, R + 4);
            int ly = NenUI.radarVertexY(cy, i, R + 4);
            int tx = i == 0 || i == 3 ? lx - font.width(label) / 2 : i < 3 ? lx : lx - font.width(label);
            int ty = i == 0 ? ly - 7 : i == 3 ? ly : ly - 4;
            g.drawString(font, label, tx, ty, foe.values()[i] < 0 ? 0xFF7A7A8E : 0xFFCED0DE, false);
        }
        g.drawCenteredString(font, Component.translatable(foe.verdict().key()), cx, y + H - 10, foe.verdict().getColor());
    }
}
