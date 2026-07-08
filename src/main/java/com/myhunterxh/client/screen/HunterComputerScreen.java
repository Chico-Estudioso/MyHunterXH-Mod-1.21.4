package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.HunterComputerActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Ordenador de Cazador: contratos categorizados. Mismo estilo nítido que el Árbol de Hatsu
 * ({@code renderBackground} + panel {@code g.fill} + texto sin sombra + clics por zona con
 * {@code mouseClicked}, SIN widgets {@code Button} ni {@code fillGradient}).
 */
public class HunterComputerScreen extends NenScreen {

    private static final int W = 300;
    private static final int H = 230;
    private static final int PANEL_BG = 0xF20C0A12;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int HEADER_BG = 0xFF181020;
    private static final int CELL_BG = 0xFF181423;
    private static final int CELL_SEL = 0xFF332811;
    private static final int TEXT = 0xFFCED0DE;
    private static final int DIM = 0xFF6E6E80;
    private static final int CYAN = 0xFF55CCFF;

    public HunterComputerScreen() {
        super(Component.translatable("gui.myhunterxh.hunter_computer.title"));
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private void s(GuiGraphics g, String text, int x, int y, int color) { g.drawString(this.font, text, x, y, color, false); }
    private void s(GuiGraphics g, Component text, int x, int y, int color) { g.drawString(this.font, text, x, y, color, false); }

    private record Btn(String label, String action, int x, int y, int w, int h, boolean enabled) {}

    private List<Btn> actions() {
        List<Btn> out = new ArrayList<>();
        int l = left(), b = top() + H;
        INenCapability cap = ClientNenData.localPlayer();
        boolean hasContract = cap != null && cap.hasMission();
        if (!hasContract) {
            out.add(new Btn("Cazarrecompensas", "accept:BOUNTY", l + 10, b - 84, 134, 20, true));
            out.add(new Btn("Recolección", "accept:GATHER", l + 156, b - 84, 134, 20, true));
            out.add(new Btn("Exploración", "accept:EXPLORE", l + 10, b - 58, 134, 20, true));
            out.add(new Btn("Eliminación masiva", "accept:MASS", l + 156, b - 58, 134, 20, true));
        } else {
            String type = cap.getMissionType();
            boolean killType = "caza".equals(type) || "caza_elite".equals(type)
                    || "exterminio".equals(type) || "mafia_caza".equals(type);
            out.add(new Btn("Entregar", "submit", l + 30, b - 56, 100, 20, !killType));
            out.add(new Btn("Cancelar", "cancel", l + 160, b - 56, 100, 20, true));
        }
        out.add(new Btn("Cerrar", "close", left() + W / 2 - 30, b - 26, 60, 20, true));
        return out;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Btn b : actions()) {
            if (b.enabled() && mx >= b.x() && mx < b.x() + b.w() && my >= b.y() && my < b.y() + b.h()) {
                if ("close".equals(b.action())) { onClose(); }
                else { PacketDistributor.sendToServer(new HunterComputerActionPacket(b.action())); onClose(); }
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
        g.fill(l, t + 19, r, t + 20, CYAN);
        g.drawCenteredString(font, "⌗ ORDENADOR DE CAZADOR ⌗", cx, t + 6, CYAN);

        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) { drawActions(g, mouseX, mouseY); return; }

        int y = t + 28;
        if (cap.hasMission()) {
            s(g, "Contrato activo:", l + 12, y, 0xFFFFFFFF); y += 14;
            g.fill(l + 8, y, l + 10, y + 10, CYAN);
            s(g, Missions.describeActive(cap), l + 14, y, CYAN); y += 16;
            if (!"exploracion".equals(cap.getMissionType())) {
                int prog = cap.getMissionProgress(), req = cap.getMissionRequired();
                s(g, "Progreso: §f" + prog + " / " + req, l + 12, y, 0xFFCCCCCC); y += 12;
                int barW = W - 40, filled = req > 0 ? (int) ((float) prog / req * barW) : 0;
                g.fill(l + 20, y, l + 20 + barW, y + 8, 0xFF1A1A1A);
                g.fill(l + 20, y, l + 20 + filled, y + 8, CYAN); y += 14;
            }
            s(g, "§7Recompensa principal: §eXP de Cazador", l + 12, y, 0xFFAAAAAA);
        } else {
            s(g, "Contratos disponibles:", l + 12, y, 0xFFCCCCCC); y += 13;
            s(g, "§7• §fCazarrecompensas: eliminar un objetivo", l + 14, y, 0xFFAAAAAA); y += 11;
            s(g, "§7• §fRecolección: reunir ítems del mod", l + 14, y, 0xFFAAAAAA); y += 11;
            s(g, "§7• §fExploración: viajar lejos del puesto", l + 14, y, 0xFFAAAAAA); y += 11;
            s(g, "§7• §fEliminación masiva: matar X de un mob", l + 14, y, 0xFFAAAAAA); y += 13;
            s(g, "§eRecompensa principal: XP de Cazador.", l + 12, y, 0xFFFFD37F); y += 11;
            if (cap.getHunterRole() == HunterRole.BOUNTY) {
                s(g, "§6◎ Cazarrecompensas: bonus de recompensa activo", l + 12, y, 0xFFFFAA55);
            }
        }

        drawActions(g, mouseX, mouseY);
    }

    private void drawActions(GuiGraphics g, int mouseX, int mouseY) {
        for (Btn b : actions()) {
            boolean hover = b.enabled() && mouseX >= b.x() && mouseX < b.x() + b.w()
                    && mouseY >= b.y() && mouseY < b.y() + b.h();
            int bg = !b.enabled() ? 0xFF14121A : (hover ? CELL_SEL : CELL_BG);
            g.fill(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), bg);
            g.fill(b.x(), b.y(), b.x() + b.w(), b.y() + 1, hover ? CYAN : PANEL_BORDER);
            g.drawCenteredString(font, b.label(), b.x() + b.w() / 2, b.y() + (b.h() - 8) / 2,
                    !b.enabled() ? DIM : (hover ? CYAN : TEXT));
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
