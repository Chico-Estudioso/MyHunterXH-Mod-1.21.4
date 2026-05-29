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
 * HUD del aura: barra en la esquina inferior izquierda con el color del tipo de Nen,
 * texto de aura, tecnica activa y barras de cooldown para cada tecnica (Ren, Ko, Ken,
 * Gyo, Zetsu, En).
 */
public final class NenHudRenderer implements LayeredDraw.Layer {

    private static final int BAR_W = 100;
    private static final int BAR_H = 11;
    private static final int SMALL_H = 5;
    private static final int GAP = 3;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null || !cap.isNenUnlocked()) return;

        int screenH = g.guiHeight();
        int x = 10;
        // Empezamos desde abajo; calcula cuantas filas dibujamos para subir el bloque.
        int rowsBelow = countRows(cap);
        int baseY = screenH - 49 - rowsBelow * (SMALL_H + GAP);

        NenType type = cap.getNenType();
        int typeColor = 0xFF000000 | type.getColor();
        float ratio = cap.getMaxAura() > 0 ? cap.getCurrentAura() / cap.getMaxAura() : 0.0F;
        ratio = Math.max(0.0F, Math.min(1.0F, ratio));

        // --- Barra de aura principal ---
        g.fill(x, baseY, x + BAR_W, baseY + BAR_H, 0x99202020);
        boolean collapsing = cap.getCollapseLockout() > 0;
        int fillColor = typeColor;
        if (collapsing && (mc.player.tickCount / 5) % 2 == 0) fillColor = 0xFFFF0000;
        int filled = (int) (BAR_W * ratio);
        if (filled > 0) g.fill(x, baseY, x + filled, baseY + BAR_H, fillColor);

        // Texto aura encima de la barra
        String auraText = String.format("Aura: %.0f / %.0f", cap.getCurrentAura(), cap.getMaxAura());
        g.drawString(mc.font, Component.literal(auraText), x, baseY - 10, type.getColor());

        // Tecnica activa a la derecha de la barra
        String tech = cap.getActiveTechnique().getHudLabel();
        g.drawString(mc.font, Component.literal(tech), x + BAR_W + 6, baseY + 1, type.getColor());

        // Punto pulsante si el aura esta activa
        if (cap.isNenActivated()) {
            boolean on = (mc.player.tickCount / 10) % 2 == 0;
            if (on) g.fill(x + BAR_W + 2, baseY + 3, x + BAR_W + 6, baseY + 7, typeColor);
        }

        int ry = baseY + BAR_H + GAP;

        // --- Ren: duracion o cooldown ---
        if (cap.getRenActiveTicks() > 0) {
            ry = drawBar(g, mc, x, ry, "REN", cap.getRenActiveTicks(),
                    NenConfig.COMMON.renDurationTicks.get(), typeColor, type.getColor(), false);
        } else if (cap.getRenCooldownTicks() > 0) {
            ry = drawBar(g, mc, x, ry, "REN", cap.getRenCooldownTicks(),
                    NenConfig.COMMON.renCooldownTicks.get(), 0xFF888888, 0xFFAAAAAA, true);
        }

        // --- Ko: cooldown (armado se indica en action bar) ---
        if (cap.getKoCooldownTicks() > 0) {
            ry = drawBar(g, mc, x, ry, "KO", cap.getKoCooldownTicks(),
                    NenConfig.COMMON.koCooldownTicks.get(), 0xFF888888, 0xFFAAAAAA, true);
        } else if (cap.isKoArmed()) {
            // Ko armado: barra llena dorada
            g.fill(x, ry, x + BAR_W, ry + SMALL_H, 0x99202020);
            g.fill(x, ry, x + BAR_W, ry + SMALL_H, 0xFFFFAA00);
            g.drawString(mc.font, Component.literal("KO ★"), x + BAR_W + 6, ry - 2, 0xFFFFAA00);
            ry += SMALL_H + GAP;
        }

        // --- Ken: activo (drena aura) ---
        if (cap.getActiveTechnique() == NenTechnique.KEN) {
            // Muestra cuanta aura queda como indicador de duracion sostenida
            g.fill(x, ry, x + BAR_W, ry + SMALL_H, 0x99202020);
            int kenFill = (int) (BAR_W * ratio);
            if (kenFill > 0) g.fill(x, ry, x + kenFill, ry + SMALL_H, 0xFF44AAFF);
            g.drawString(mc.font, Component.literal("KEN"), x + BAR_W + 6, ry - 2, 0xFF44AAFF);
            ry += SMALL_H + GAP;
        }

        // --- Gyo: duracion activa o cooldown ---
        if (cap.getGyoActiveTicks() > 0) {
            ry = drawBar(g, mc, x, ry, "GYO", cap.getGyoActiveTicks(),
                    NenConfig.COMMON.gyoDurationTicks.get(), typeColor, type.getColor(), false);
        } else if (cap.getGyoCooldownTicks() > 0) {
            ry = drawBar(g, mc, x, ry, "GYO", cap.getGyoCooldownTicks(),
                    NenConfig.COMMON.gyoCooldownTicks.get(), 0xFF888888, 0xFFAAAAAA, true);
        }

        // --- Zetsu parpadeante ---
        if (cap.getActiveTechnique() == NenTechnique.ZETSU && (mc.player.tickCount / 8) % 2 == 0) {
            g.drawString(mc.font, Component.literal("ZETSU"), x, ry, 0xFFFFFFFF);
            ry += mc.font.lineHeight + GAP;
        }

        // --- En activo ---
        if (cap.isEnActive()) {
            g.drawString(mc.font, Component.literal("EN ●"), x + BAR_W + 6, baseY + BAR_H + 1, type.getColor());
        }

        // --- Imbue: barra de duración del aura en el item ---
        if (mc.player != null && mc.level != null) {
            net.minecraft.world.item.ItemStack held = mc.player.getMainHandItem();
            long gt = mc.level.getGameTime();
            if (com.myhunterxh.items.NenImbuedItem.isImbued(held, gt)) {
                long remaining = com.myhunterxh.items.NenImbuedItem.remainingTicks(held, gt);
                long total = com.myhunterxh.common.config.NenConfig.COMMON.imbueDurationTicks.get();
                int imbueColor = 0xFF000000 | com.myhunterxh.items.NenImbuedItem.imbuedType(held).getColor();
                ry = drawBar(g, mc, x, ry, "NEN✦", (int) remaining, (int) total, imbueColor, 0xFF222222, false);
            }
        }

        // --- Gyo: vineta de color del tipo en los bordes de la pantalla ---
        if (GyoHandler.isActive(cap)) {
            int screenW = g.guiWidth();
            int col = type.getColor();
            int strong = 0x55000000 | col;
            int fade = col;
            int band = 38;
            g.fillGradient(0, 0, screenW, band, strong, fade);
            g.fillGradient(0, screenH - band, screenW, screenH, fade, strong);
            g.fill(0, 0, 8, screenH, 0x44000000 | col);
            g.fill(screenW - 8, 0, screenW, screenH, 0x44000000 | col);
        }
    }

    /**
     * Dibuja una barra secundaria (SMALL_H px de alto) con etiqueta a la derecha.
     * Devuelve la nueva Y despues de la barra.
     */
    private static int drawBar(GuiGraphics g, Minecraft mc,
                                int x, int y,
                                String label, int current, int max,
                                int barColor, int labelColor, boolean showSecs) {
        float r = max > 0 ? Math.min(1.0F, current / (float) max) : 0.0F;
        g.fill(x, y, x + BAR_W, y + SMALL_H, 0x99202020);
        int w = (int) (BAR_W * r);
        if (w > 0) g.fill(x, y, x + w, y + SMALL_H, barColor);
        String lbl = showSecs ? label + " " + ((current + 19) / 20) + "s" : label;
        g.drawString(mc.font, Component.literal(lbl), x + BAR_W + 6, y - 2, labelColor);
        return y + SMALL_H + GAP;
    }

    /** Cuenta cuantas barras secundarias se van a dibujar para calcular el offset vertical. */
    private static int countRows(INenCapability cap) {
        int rows = 0;
        if (cap.getRenActiveTicks() > 0 || cap.getRenCooldownTicks() > 0) rows++;
        if (cap.getKoCooldownTicks() > 0 || cap.isKoArmed()) rows++;
        if (cap.getActiveTechnique() == NenTechnique.KEN) rows++;
        if (cap.getGyoActiveTicks() > 0 || cap.getGyoCooldownTicks() > 0) rows++;
        if (cap.getActiveTechnique() == NenTechnique.ZETSU) rows++;
        return rows;
    }
}
