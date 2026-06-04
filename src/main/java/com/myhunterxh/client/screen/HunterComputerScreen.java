package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.HunterComputerActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Ordenador de Cazador: contratos categorizados (Cazarrecompensas, Recolección, Exploración,
 * Eliminación masiva). Mismo estilo visual que {@link MissionBoardScreen}. Si hay un contrato
 * activo, muestra su progreso y los botones Entregar/Cancelar; si no, los cuatro botones de
 * categoría. La recompensa principal es XP de Cazador.
 */
public class HunterComputerScreen extends Screen {

    private static final int PANEL_W = 300;
    private static final int PANEL_H = 230;
    private static final int CYAN = 0xFF55CCFF;

    public HunterComputerScreen() {
        super(Component.translatable("gui.myhunterxh.hunter_computer.title"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int left = cx - PANEL_W / 2;
        int bottom = cy + PANEL_H / 2;

        INenCapability cap = ClientNenData.localPlayer();
        boolean hasContract = cap != null && cap.hasMission();

        if (!hasContract) {
            addCategory("Cazarrecompensas", "BOUNTY", left + 10, bottom - 84, 134);
            addCategory("Recolección", "GATHER", left + 156, bottom - 84, 134);
            addCategory("Exploración", "EXPLORE", left + 10, bottom - 58, 134);
            addCategory("Eliminación masiva", "MASS", left + 156, bottom - 58, 134);
        } else {
            String type = cap.getMissionType();
            boolean killType = "caza".equals(type) || "caza_elite".equals(type)
                    || "exterminio".equals(type) || "mafia_caza".equals(type);
            Button submit = Button.builder(Component.literal("Entregar"), b -> {
                PacketDistributor.sendToServer(new HunterComputerActionPacket("submit"));
                onClose();
            }).bounds(left + 30, bottom - 56, 100, 20).build();
            submit.active = !killType; // las de matar se completan solas al matar
            addRenderableWidget(submit);
            addRenderableWidget(Button.builder(Component.literal("Cancelar"), b -> {
                PacketDistributor.sendToServer(new HunterComputerActionPacket("cancel"));
                onClose();
            }).bounds(left + 160, bottom - 56, 100, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(cx - 30, bottom - 26, 60, 20).build());
    }

    private void addCategory(String label, String cat, int x, int y, int w) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            PacketDistributor.sendToServer(new HunterComputerActionPacket("accept:" + cat));
            onClose();
        }).bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        NenUI.screenBackdrop(g, this.width, this.height);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int left = cx - PANEL_W / 2;
        int top = cy - PANEL_H / 2;

        NenUI.screenPanel(g, left, top, PANEL_W, PANEL_H, NenUI.GOLD_DARK);
        g.fill(left + 1, top + 1, left + PANEL_W - 1, top + 21, NenUI.withAlpha(CYAN & 0xFFFFFF, 0x55));
        g.drawCenteredString(font, "⌗ ORDENADOR DE CAZADOR ⌗", cx, top + 7, CYAN);

        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) { super.render(g, mouseX, mouseY, partial); return; }

        int y = top + 28;
        if (cap.hasMission()) {
            g.drawString(font, "Contrato activo:", left + 12, y, 0xFFFFFFFF);
            y += 14;
            g.fill(left + 8, y, left + 10, y + 10, CYAN);
            g.drawString(font, Missions.describeActive(cap), left + 14, y, CYAN);
            y += 16;
            if (!"exploracion".equals(cap.getMissionType())) {
                int prog = cap.getMissionProgress();
                int req = cap.getMissionRequired();
                g.drawString(font, "Progreso: §f" + prog + " / " + req, left + 12, y, 0xFFCCCCCC);
                y += 12;
                int barW = PANEL_W - 40;
                int filled = req > 0 ? (int) ((float) prog / req * barW) : 0;
                g.fill(left + 20, y, left + 20 + barW, y + 8, 0xFF1A1A1A);
                g.fillGradient(left + 20, y, left + 20 + filled, y + 8,
                        NenUI.withAlpha(CYAN & 0xFFFFFF, 0xCC), CYAN);
                y += 14;
            }
            g.drawString(font, "§7Recompensa principal: §eXP de Cazador", left + 12, y, 0xFFAAAAAA);
        } else {
            g.drawString(font, "Contratos disponibles:", left + 12, y, 0xFFCCCCCC);
            y += 13;
            g.drawString(font, "§7• §fCazarrecompensas: eliminar un objetivo", left + 14, y, 0xFFAAAAAA); y += 11;
            g.drawString(font, "§7• §fRecolección: reunir ítems del mod", left + 14, y, 0xFFAAAAAA); y += 11;
            g.drawString(font, "§7• §fExploración: viajar lejos del puesto", left + 14, y, 0xFFAAAAAA); y += 11;
            g.drawString(font, "§7• §fEliminación masiva: matar X de un mob", left + 14, y, 0xFFAAAAAA); y += 13;
            g.drawString(font, "§eRecompensa principal: XP de Cazador.", left + 12, y, 0xFFFFD37F); y += 11;
            if (cap.getHunterRole() == com.myhunterxh.nen.HunterRole.BOUNTY) {
                g.drawString(font, "§6◎ Cazarrecompensas: bonus de recompensa activo", left + 12, y, 0xFFFFAA55);
            }
        }

        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
