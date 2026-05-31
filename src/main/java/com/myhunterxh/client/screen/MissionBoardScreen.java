package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.ReputationStanding;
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
            // El jugador elige el tipo de misión (en vez de una aleatoria).
            addTypeButton("Caza", "caza", left + 8, bottom - 80, 84);
            addTypeButton("Entrega", "entrega", left + 98, bottom - 80, 84);
            addTypeButton("Exploración", "exploracion", left + 188, bottom - 80, 84);

            int rep = cap != null ? cap.getReputationAssociation() : 0;
            if (rep >= NenConfig.COMMON.missionEliteRepRequirement.get()) {
                addTypeButton("★ Élite", "caza_elite", left + 98, bottom - 56, 84);
            }
        } else {
            String type = cap.getMissionType();

            addRenderableWidget(Button.builder(
                    Component.literal("Entregar"),
                    b -> {
                        PacketDistributor.sendToServer(new MissionActionPacket("submit"));
                        onClose();
                    }).bounds(left + 20, bottom - 52, 80, 20).build());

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

    private void addTypeButton(String label, String type, int x, int y, int w) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            PacketDistributor.sendToServer(new MissionActionPacket("accept:" + type));
            onClose();
        }).bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        NenUI.screenBackdrop(g, this.width, this.height);

        int cx = this.width / 2;
        int cy = this.height / 2;
        int left = cx - PANEL_W / 2;
        int top  = cy - PANEL_H / 2;
        int right = left + PANEL_W;

        NenUI.panel(g, left, top, PANEL_W, PANEL_H, NenUI.PANEL_BG, NenUI.GOLD_DARK);
        NenUI.headerBanner(g, left + 1, top + 1, PANEL_W - 2, 20);
        g.drawCenteredString(this.font, "✦ Tablón de Misiones ✦", cx, top + 7, NenUI.GOLD);

        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) {
            super.render(g, mouseX, mouseY, partial);
            return;
        }

        int t = Missions.tier(cap);
        int y = top + 26;

        // Rango social con la Asociación de Cazadores.
        ReputationStanding.Standing standing = ReputationStanding.of(cap.getReputationAssociation());
        g.drawString(this.font, "Asociación: ", left + 10, y, 0xFFAAAAAA);
        g.drawString(this.font,
                ReputationStanding.label(standing) + " (" + cap.getReputationAssociation() + ")",
                left + 10 + this.font.width("Asociación: "), y, ReputationStanding.color(standing));
        y += 14;

        if (!cap.hasMission()) {
            g.drawString(this.font, "Misiones disponibles para tu rango:", left + 10, y, 0xFFCCCCCC);
            y += 14;

            // Filas de misiones con acento de tipo
            missionRow(g, left, y, PANEL_W, "Caza", missionPreview("caza", t), 0xFFFFAA00);
            y += 14;
            missionRow(g, left, y, PANEL_W, "Entrega", missionPreview("entrega", t), 0xFF55FFFF);
            y += 14;
            missionRow(g, left, y, PANEL_W, "Exploración", missionPreview("exploracion", t), 0xFF55FF55);
            y += 14;

            int eliteReq = NenConfig.COMMON.missionEliteRepRequirement.get();
            if (cap.getReputationAssociation() >= eliteReq) {
                missionRow(g, left, y, PANEL_W, "ÉLITE", missionPreview("caza_elite", t), 0xFFCC88FF);
            } else {
                g.fill(left + 6, y, left + 8, y + 10, 0xFF444444);
                g.drawString(this.font, "§7[ÉLITE] Requiere Rep. Asociación ≥ " + eliteReq, left + 12, y, 0xFF555566);
            }
            y += 18;
            g.drawString(this.font, "Elige el tipo de misión en los botones de abajo.",
                    left + 10, y, 0xFF777788);
        } else {
            String type = cap.getMissionType();
            int progress = cap.getMissionProgress();
            int required = cap.getMissionRequired();

            g.drawString(this.font, "Misión activa:", left + 10, y, 0xFFFFFFFF);
            y += 14;

            int mColor = switch (type) {
                case "caza"       -> 0xFFFFAA00;
                case "caza_elite" -> 0xFFCC88FF;
                case "mafia_caza" -> 0xFFFF4444;
                case "entrega"    -> 0xFF55FFFF;
                default           -> 0xFF55FF55;
            };
            // Acento de color de misión
            g.fill(left + 6, y, left + 8, y + 10, mColor);
            g.drawString(this.font, Missions.describeActive(cap), left + 12, y, mColor);
            y += 20;

            if ("caza".equals(type) || "caza_elite".equals(type) || "mafia_caza".equals(type)) {
                g.drawString(this.font, "Progreso: " + progress + " / " + required, left + 10, y, 0xFFFFFFFF);
                y += 12;
                int barW = PANEL_W - 40;
                int filledPx = required > 0 ? (int) ((float) progress / required * barW) : 0;
                g.fill(left + 20, y, left + 20 + barW, y + 8, 0xFF1A1A1A);
                g.fillGradient(left + 20, y, left + 20 + filledPx, y + 8,
                        NenUI.withAlpha(mColor & 0xFFFFFF, 0xCC), mColor);
                NenUI.ring(g, left + 20 + barW / 2, y + 4, barW / 2 + 1, 1,
                        NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x33));
                y += 14;
            } else if ("entrega".equals(type)) {
                g.drawString(this.font, "Lleva los materiales a este Puesto y pulsa Entregar.",
                        left + 10, y, 0xFF888899);
            } else {
                g.drawString(this.font, "Llega a otro Puesto de Cazadores y pulsa Entregar.",
                        left + 10, y, 0xFF888899);
            }

            if (cap.isMissionGivesFragment()) {
                y += 14;
                g.drawString(this.font, "★ Esta misión otorga un fragmento de estrella ("
                        + cap.getStarFragments() + "/5)", left + 10, y, NenUI.GOLD);
            }
        }

        super.render(g, mouseX, mouseY, partial);
    }

    private void missionRow(GuiGraphics g, int left, int y, int w, String tag, String desc, int color) {
        g.fill(left + 6, y, left + 8, y + 10, color);
        g.drawString(this.font, "§7[" + tag + "] §r" + desc, left + 12, y, 0xFFCCCCCC);
    }

    private static String missionPreview(String type, int t) {
        return switch (type) {
            case "caza" -> {
                String enemy = t >= 2 ? "cazador_renegado x3 ★" : t == 1 ? "delincuente_nen x4" : "maton_callejero x5";
                yield "Eliminar " + enemy;
            }
            case "caza_elite" -> "mercenario_elite x3 (o guardia_real x2 si rep≥"
                    + NenConfig.COMMON.missionEliteRepRequirementHigh.get() + ")";
            case "entrega"    -> (8 + t * 4) + "x lingote de hierro";
            default           -> "Llegar a otro Puesto";
        };
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
