package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.MafiaActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Trabajos del Jefe Mafioso. Mismo estilo nítido que el Árbol de Hatsu ({@code renderBackground}
 * + panel {@code g.fill} + texto sin sombra + clics por zona, SIN widgets {@code Button} ni
 * {@code fillGradient}).
 */
public class MafiaMissionScreen extends NenScreen {

    private static final int W = 280;
    private static final int H = 200;
    private static final int PANEL_BG = 0xF20C0A12;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int HEADER_BG = 0xFF181020;
    private static final int CELL_BG = 0xFF181423;
    private static final int CELL_SEL = 0xFF3A1414;
    private static final int TEXT = 0xFFCED0DE;
    private static final int DIM = 0xFF6E6E80;
    private static final int MAFIA_RED = 0xFFFF4444;

    public MafiaMissionScreen() {
        super(Component.literal("Trabajos de la Mafia"));
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private void s(GuiGraphics g, String text, int x, int y, int color) { g.drawString(this.font, text, x, y, color, false); }

    private static boolean hasMafiaMission(INenCapability cap) {
        return cap != null && "mafia_caza".equals(cap.getMissionType());
    }
    private static boolean hasOtherMission(INenCapability cap) {
        return cap != null && cap.hasMission() && !"mafia_caza".equals(cap.getMissionType());
    }

    private record Btn(String label, String action, int x, int y, int w, int h) {}

    private List<Btn> actions() {
        List<Btn> out = new ArrayList<>();
        int cx = left() + W / 2, b = top() + H;
        INenCapability cap = ClientNenData.localPlayer();
        if (hasMafiaMission(cap)) {
            out.add(new Btn("Abandonar trabajo", "cancel", cx - 75, b - 52, 150, 20));
        } else if (!hasOtherMission(cap)) {
            out.add(new Btn("Aceptar trabajo", "accept", cx - 75, b - 52, 150, 20));
        }
        out.add(new Btn("Cerrar", "close", cx - 30, b - 24, 60, 20));
        return out;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Btn b : actions()) {
            if (mx >= b.x() && mx < b.x() + b.w() && my >= b.y() && my < b.y() + b.h()) {
                if ("close".equals(b.action())) { onClose(); }
                else { PacketDistributor.sendToServer(new MafiaActionPacket(b.action())); onClose(); }
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        int l = left(), t = top(), r = l + W, cx = l + W / 2;

        g.fill(l - 1, t - 1, r + 1, t + H + 1, PANEL_BORDER);
        g.fill(l, t, r, t + H, PANEL_BG);
        g.fill(l, t, r, t + 19, HEADER_BG);
        g.fill(l, t + 19, r, t + 20, MAFIA_RED);
        g.drawCenteredString(font, "☠ Trabajos de la Mafia ☠", cx, t + 6, MAFIA_RED);

        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) { drawActions(g, mouseX, mouseY); return; }

        int y = t + 28;
        int repMafia = cap.getReputationMafia();
        s(g, "Reputación Mafia: " + repMafia, l + 10, y, 0xFFFFAAAA); y += 16;

        if (hasOtherMission(cap)) {
            s(g, "Termina tu misión actual antes de", l + 10, y, 0xFFCCCCCC); y += 12;
            s(g, "aceptar un trabajo de la mafia.", l + 10, y, 0xFFCCCCCC);
        } else if (hasMafiaMission(cap)) {
            int progress = cap.getMissionProgress(), required = cap.getMissionRequired();
            s(g, "Trabajo activo:", l + 10, y, 0xFFFFFFFF); y += 14;
            g.fill(l + 6, y, l + 8, y + 10, MAFIA_RED);
            s(g, "Eliminar " + required + "x " + MissionBoardScreen.foe(cap.getMissionTarget()), l + 12, y, MAFIA_RED); y += 18;
            s(g, "Progreso: " + progress + " / " + required, l + 10, y, 0xFFFFFFFF); y += 12;
            int barW = W - 40, filled = required > 0 ? (int) ((float) progress / required * barW) : 0;
            g.fill(l + 20, y, l + 20 + barW, y + 8, 0xFF1A1A1A);
            g.fill(l + 20, y, l + 20 + filled, y + 8, MAFIA_RED);
        } else {
            s(g, "Trabajos disponibles:", l + 10, y, 0xFFCCCCCC); y += 14;
            g.fill(l + 6, y, l + 8, y + 10, MAFIA_RED);
            s(g, "§7Objetivo: §r" + targetPreview(repMafia), l + 12, y, 0xFFCCCCCC); y += 18;
            s(g, "Paga: oro + jenny, sin XP de Cazador.", l + 10, y, 0xFF888899); y += 12;
            s(g, "Cuanta más reputación con la mafia, mejor paga.", l + 10, y, 0xFF777788);
        }

        drawActions(g, mouseX, mouseY);
    }

    private static String targetPreview(int repMafia) {
        NenConfig c = NenConfig.COMMON;
        if (repMafia > c.mafiaRepThresholdHigh.get()) return MissionBoardScreen.foe("cazador_elite") + " x2";
        if (repMafia > c.mafiaRepThresholdMid.get()) return MissionBoardScreen.foe("cazador_experimentado") + " x3";
        return MissionBoardScreen.foe("cazador_novel") + " o " + MissionBoardScreen.foe("delincuente_nen") + " x4";
    }

    private void drawActions(GuiGraphics g, int mouseX, int mouseY) {
        for (Btn b : actions()) {
            boolean hover = mouseX >= b.x() && mouseX < b.x() + b.w() && mouseY >= b.y() && mouseY < b.y() + b.h();
            g.fill(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), hover ? CELL_SEL : CELL_BG);
            g.fill(b.x(), b.y(), b.x() + b.w(), b.y() + 1, hover ? MAFIA_RED : PANEL_BORDER);
            g.drawCenteredString(font, b.label(), b.x() + b.w() / 2, b.y() + (b.h() - 8) / 2, hover ? MAFIA_RED : TEXT);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
