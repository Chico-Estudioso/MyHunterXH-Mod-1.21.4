package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.technique.GyoHandler;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;

/**
 * HUD del aura: barra en la esquina inferior izquierda (encima de la barra de comida),
 * con el color del tipo de Nen, el texto "Aura: X / Y" y un indicador de tecnica.
 */
public final class NenHudRenderer implements LayeredDraw.Layer {

    private static final int BAR_WIDTH = 81;
    private static final int BAR_HEIGHT = 9;

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null || !cap.isNenUnlocked()) return;

        int screenW = graphics.guiWidth();
        int screenH = graphics.guiHeight();

        int x = 10;
        int y = screenH - 50;

        NenType type = cap.getNenType();
        int typeColor = 0xFF000000 | type.getColor();
        float ratio = cap.getMaxAura() > 0 ? cap.getCurrentAura() / cap.getMaxAura() : 0.0F;
        ratio = Math.max(0.0F, Math.min(1.0F, ratio));

        // Fondo gris oscuro semitransparente.
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0x99202020);

        // Relleno del color del tipo. Si hay Colapso, parpadea en rojo.
        boolean collapsing = cap.getCollapseLockout() > 0;
        int fillColor = typeColor;
        if (collapsing && (mc.player.tickCount / 5) % 2 == 0) {
            fillColor = 0xFFFF0000;
        }
        int filled = (int) (BAR_WIDTH * ratio);
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + BAR_HEIGHT, fillColor);
        }

        // Texto "Aura: X / Y".
        String auraText = String.format("Aura: %.0f / %.0f", cap.getCurrentAura(), cap.getMaxAura());
        graphics.drawString(mc.font, Component.literal(auraText), x, y - 10, type.getColor());

        // Indicador de tecnica activa.
        String tech = cap.getActiveTechnique().getHudLabel();
        graphics.drawString(mc.font, Component.literal(tech), x + BAR_WIDTH + 6, y, type.getColor());

        // Circulo pulsante si el aura esta activa.
        if (cap.isNenActivated()) {
            boolean on = (mc.player.tickCount / 10) % 2 == 0;
            if (on) {
                graphics.fill(x + BAR_WIDTH + 2, y + 1, x + BAR_WIDTH + 6, y + 5, typeColor);
            }
        }

        // Barra de Ren: duracion (color del tipo) mientras activo; cooldown (gris) en espera.
        int ry = y + BAR_HEIGHT + 3;
        int renH = 4;
        if (cap.getRenActiveTicks() > 0) {
            int max = Math.max(1, NenConfig.COMMON.renDurationTicks.get());
            float r = Math.min(1.0F, cap.getRenActiveTicks() / (float) max);
            graphics.fill(x, ry, x + BAR_WIDTH, ry + renH, 0x99202020);
            graphics.fill(x, ry, x + (int) (BAR_WIDTH * r), ry + renH, typeColor);
            graphics.drawString(mc.font, Component.literal("REN"), x + BAR_WIDTH + 6, ry - 2, type.getColor());
        } else if (cap.getRenCooldownTicks() > 0) {
            int max = Math.max(1, NenConfig.COMMON.renCooldownTicks.get());
            float r = Math.min(1.0F, cap.getRenCooldownTicks() / (float) max);
            int secs = (cap.getRenCooldownTicks() + 19) / 20;
            graphics.fill(x, ry, x + BAR_WIDTH, ry + renH, 0x99202020);
            graphics.fill(x, ry, x + (int) (BAR_WIDTH * r), ry + renH, 0xFF888888);
            graphics.drawString(mc.font, Component.literal("REN " + secs + "s"), x + BAR_WIDTH + 6, ry - 2, 0xFFAAAAAA);
        }

        // "ZETSU" parpadeante mientras la tecnica esta activa.
        if (cap.getActiveTechnique() == NenTechnique.ZETSU && (mc.player.tickCount / 8) % 2 == 0) {
            graphics.drawString(mc.font, Component.literal("ZETSU"), x, ry + renH + 3, 0xFFFFFFFF);
        }

        // Indicador de En activo (percepcion de aura).
        if (cap.isEnActive()) {
            graphics.drawString(mc.font, Component.literal("EN"), x + BAR_WIDTH + 6, y + 10, type.getColor());
        }

        // Gyo: vineta de color del tipo en los bordes de la pantalla mientras esta activo.
        if (GyoHandler.isActive(cap)) {
            int col = type.getColor();
            int strong = 0x55000000 | col;
            int fade = col; // alfa 0
            int band = 38;
            graphics.fillGradient(0, 0, screenW, band, strong, fade);
            graphics.fillGradient(0, screenH - band, screenW, screenH, fade, strong);
            graphics.fill(0, 0, 8, screenH, 0x44000000 | col);
            graphics.fill(screenW - 8, 0, screenW, screenH, 0x44000000 | col);
        }
    }
}
