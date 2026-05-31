package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.MafiaActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Pantalla de trabajos del Jefe Mafioso. Réplica del tablón de cazadores con tema
 * rojo: muestra el trabajo disponible según tu reputación con la mafia, el trabajo
 * activo con su progreso, y los botones Aceptar / Abandonar.
 */
public class MafiaMissionScreen extends Screen {

    private static final int PANEL_W = 280;
    private static final int PANEL_H = 200;
    private static final int MAFIA_RED = 0xFFFF4444;

    public MafiaMissionScreen() {
        super(Component.literal("Trabajos de la Mafia"));
    }

    private static boolean hasMafiaMission(INenCapability cap) {
        return cap != null && "mafia_caza".equals(cap.getMissionType());
    }

    private static boolean hasOtherMission(INenCapability cap) {
        return cap != null && cap.hasMission() && !"mafia_caza".equals(cap.getMissionType());
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int bottom = cy + PANEL_H / 2;

        INenCapability cap = ClientNenData.localPlayer();

        if (hasMafiaMission(cap)) {
            addRenderableWidget(Button.builder(Component.literal("Abandonar trabajo"), b -> {
                PacketDistributor.sendToServer(new MafiaActionPacket("cancel"));
                onClose();
            }).bounds(cx - 75, bottom - 52, 150, 20).build());
        } else if (!hasOtherMission(cap)) {
            addRenderableWidget(Button.builder(Component.literal("Aceptar trabajo"), b -> {
                PacketDistributor.sendToServer(new MafiaActionPacket("accept"));
                onClose();
            }).bounds(cx - 75, bottom - 52, 150, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(cx - 30, bottom - 24, 60, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        NenUI.screenBackdrop(g, this.width, this.height);

        int cx = this.width / 2;
        int cy = this.height / 2;
        int left = cx - PANEL_W / 2;
        int top = cy - PANEL_H / 2;

        NenUI.panel(g, left, top, PANEL_W, PANEL_H, NenUI.PANEL_BG, NenUI.GOLD_DARK);
        g.fill(left + 1, top + 1, left + PANEL_W - 1, top + 21, NenUI.withAlpha(MAFIA_RED & 0xFFFFFF, 0x55));
        g.drawCenteredString(this.font, "☠ Trabajos de la Mafia ☠", cx, top + 7, MAFIA_RED);

        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) {
            super.render(g, mouseX, mouseY, partial);
            return;
        }

        int y = top + 28;
        int repMafia = cap.getReputationMafia();
        g.drawString(this.font, "Reputación Mafia: " + repMafia, left + 10, y, 0xFFFFAAAA);
        y += 16;

        if (hasOtherMission(cap)) {
            g.drawString(this.font, "Termina tu misión actual antes de", left + 10, y, 0xFFCCCCCC);
            y += 12;
            g.drawString(this.font, "aceptar un trabajo de la mafia.", left + 10, y, 0xFFCCCCCC);
        } else if (hasMafiaMission(cap)) {
            int progress = cap.getMissionProgress();
            int required = cap.getMissionRequired();

            g.drawString(this.font, "Trabajo activo:", left + 10, y, 0xFFFFFFFF);
            y += 14;
            g.fill(left + 6, y, left + 8, y + 10, MAFIA_RED);
            g.drawString(this.font, "Eliminar " + required + "x " + cap.getMissionTarget(), left + 12, y, MAFIA_RED);
            y += 18;

            g.drawString(this.font, "Progreso: " + progress + " / " + required, left + 10, y, 0xFFFFFFFF);
            y += 12;
            int barW = PANEL_W - 40;
            int filledPx = required > 0 ? (int) ((float) progress / required * barW) : 0;
            g.fill(left + 20, y, left + 20 + barW, y + 8, 0xFF1A1A1A);
            g.fillGradient(left + 20, y, left + 20 + filledPx, y + 8,
                    NenUI.withAlpha(MAFIA_RED & 0xFFFFFF, 0xCC), MAFIA_RED);
        } else {
            g.drawString(this.font, "Trabajos disponibles:", left + 10, y, 0xFFCCCCCC);
            y += 14;
            g.fill(left + 6, y, left + 8, y + 10, MAFIA_RED);
            g.drawString(this.font, "§7Objetivo: §r" + targetPreview(repMafia), left + 12, y, 0xFFCCCCCC);
            y += 18;
            g.drawString(this.font, "Paga: oro + jenny, sin XP de Cazador.", left + 10, y, 0xFF888899);
            y += 12;
            g.drawString(this.font, "Más reputación con la mafia = mejor paga.", left + 10, y, 0xFF777788);
        }

        super.render(g, mouseX, mouseY, partial);
    }

    private static String targetPreview(int repMafia) {
        NenConfig c = NenConfig.COMMON;
        if (repMafia > c.mafiaRepThresholdHigh.get()) return "cazador_elite x2";
        if (repMafia > c.mafiaRepThresholdMid.get()) return "cazador_experimentado x3";
        return "cazador_novel / delincuente_nen x4";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
