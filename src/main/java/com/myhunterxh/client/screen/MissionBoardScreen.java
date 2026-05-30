package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.MissionActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Pantalla del tablón de misiones. Muestra las misiones disponibles por rango,
 * la misión activa con su progreso y los botones Aceptar / Entregar / Cancelar.
 */
public class MissionBoardScreen extends Screen {

    private static final int PANEL_W = 280;
    private static final int PANEL_H = 220;

    public MissionBoardScreen() {
        super(Component.literal("Tablón de Misiones"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int left = cx - PANEL_W / 2;
        int bottom = cy + PANEL_H / 2;

        INenCapability cap = ClientNenData.localPlayer();
        boolean hasMission = cap != null && cap.hasMission();

        if (!hasMission) {
            // Aceptar asigna una misión aleatoria según el rango.
            addRenderableWidget(Button.builder(
                    Component.literal("Aceptar misión"),
                    b -> {
                        PacketDistributor.sendToServer(new MissionActionPacket("accept"));
                        onClose();
                    }).bounds(left + 20, bottom - 52, 100, 20).build());
        } else {
            String type = cap.getMissionType();

            // Entregar: disponible en entrega/exploración; en caza solo informa.
            addRenderableWidget(Button.builder(
                    Component.literal("Entregar"),
                    b -> {
                        PacketDistributor.sendToServer(new MissionActionPacket("submit"));
                        onClose();
                    }).bounds(left + 20, bottom - 52, 80, 20).build());

            // En misiones de caza (y élite), entregar es informativo (se resuelve al matar).
            if ("caza".equals(type) || "caza_elite".equals(type)) {
                this.children().stream()
                        .filter(w -> w instanceof Button b && b.getMessage().getString().equals("Entregar"))
                        .forEach(w -> ((Button) w).active = false);
            }

            addRenderableWidget(Button.builder(
                    Component.literal("Cancelar misión"),
                    b -> {
                        PacketDistributor.sendToServer(new MissionActionPacket("cancel"));
                        onClose();
                    }).bounds(left + 110, bottom - 52, 100, 20).build());
        }

        addRenderableWidget(Button.builder(
                Component.literal("Cerrar"),
                b -> onClose()).bounds(cx - 30, bottom - 24, 60, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g, mouseX, mouseY, partial);

        int cx = this.width / 2;
        int cy = this.height / 2;
        int left = cx - PANEL_W / 2;
        int top  = cy - PANEL_H / 2;
        int right  = left + PANEL_W;
        int bottom = top + PANEL_H;

        // Fondo del panel.
        g.fill(left, top, right, bottom, 0xDD1A1A2E);
        g.fill(left, top, right, top + 2, 0xFFFFD700);
        g.fill(left, bottom - 2, right, bottom, 0xFFFFD700);
        g.fill(left, top, left + 2, bottom, 0xFFFFD700);
        g.fill(right - 2, top, right, bottom, 0xFFFFD700);

        g.drawCenteredString(this.font, "Tablón de Misiones", cx, top + 8, 0xFFFFD700);

        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) {
            super.render(g, mouseX, mouseY, partial);
            return;
        }

        int t = Missions.tier(cap);
        int y = top + 26;

        if (!cap.hasMission()) {
            g.drawString(this.font, "Misiones disponibles para tu rango:", left + 10, y, 0xFFFFFFFF);
            y += 14;
            g.drawString(this.font, missionPreview("caza", t), left + 16, y, 0xFFFFAA00);
            y += 12;
            g.drawString(this.font, missionPreview("entrega", t), left + 16, y, 0xFF55FFFF);
            y += 12;
            g.drawString(this.font, missionPreview("exploracion", t), left + 16, y, 0xFF55FF55);
            y += 12;
            if (cap.getReputationAssociation() >= 100) {
                g.drawString(this.font, "§b[ÉLITE] " + missionPreview("caza_elite", t), left + 16, y, 0xFF55FFFF);
            } else {
                g.drawString(this.font, "§7[ÉLITE] Requiere Rep. Asociación ≥ 100", left + 16, y, 0xFF666666);
            }
            y += 16;
            g.drawString(this.font, "Pulsa 'Aceptar misión' para obtener una aleatoria.", left + 10, y, 0xFFAAAAAA);
        } else {
            String type = cap.getMissionType();
            int progress = cap.getMissionProgress();
            int required = cap.getMissionRequired();

            g.drawString(this.font, "Misión activa:", left + 10, y, 0xFFFFFFFF);
            y += 14;

            int mColor = switch (type) {
                case "caza"       -> 0xFFFFAA00;
                case "caza_elite" -> 0xFF55FFFF;
                case "entrega"    -> 0xFF55FFFF;
                default           -> 0xFF55FF55;
            };
            g.drawString(this.font, Missions.describeActive(cap), left + 16, y, mColor);
            y += 20;

            // Barra de progreso para misiones de caza (normal y élite).
            if ("caza".equals(type) || "caza_elite".equals(type)) {
                g.drawString(this.font, "Progreso: " + progress + " / " + required, left + 10, y, 0xFFFFFFFF);
                y += 12;
                int barW = PANEL_W - 40;
                int filled = required > 0 ? (int) ((float) progress / required * barW) : 0;
                g.fill(left + 20, y, left + 20 + barW, y + 8, 0xFF444444);
                int barColor = "caza_elite".equals(type) ? 0xFF55FFFF : 0xFFFFAA00;
                g.fill(left + 20, y, left + 20 + filled, y + 8, barColor);
                y += 14;
            } else if ("entrega".equals(type)) {
                g.drawString(this.font, "Lleva los materiales a este Puesto y pulsa Entregar.",
                        left + 10, y, 0xFFAAAAAA);
                y += 12;
            } else {
                g.drawString(this.font, "Llega a otro Puesto de Cazadores y pulsa Entregar.",
                        left + 10, y, 0xFFAAAAAA);
                y += 12;
            }

            if (cap.isMissionGivesFragment()) {
                g.drawString(this.font, "★ Esta misión otorga un fragmento de estrella ("
                        + cap.getStarFragments() + "/5)", left + 10, y, 0xFFFFFF55);
            }
        }

        super.render(g, mouseX, mouseY, partial);
    }

    private static String missionPreview(String type, int t) {
        return switch (type) {
            case "caza" -> {
                String enemy = t >= 2 ? "cazador_renegado x3 ★" : t == 1 ? "delincuente_nen x4" : "maton_callejero x5";
                yield "Caza: Eliminar " + enemy;
            }
            case "caza_elite" -> "Caza Élite: mercenario_elite x3 (o guardia_real x2 si rep≥200)";
            case "entrega" -> "Entrega: " + (8 + t * 4) + "x lingote de hierro";
            default -> "Exploración: Llegar a otro Puesto";
        };
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
