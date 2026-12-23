package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.ReputationStanding;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.MissionActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Tablón de misiones. Mismo estilo nítido que el Árbol de Hatsu ({@code renderBackground} +
 * panel {@code g.fill} + texto sin sombra + clics por zona, SIN widgets {@code Button} ni
 * {@code fillGradient}).
 */
public class MissionBoardScreen extends NenScreen {

    private static final int W = 280;
    private static final int H = 220;
    private static final int PANEL_BG = 0xF20C0A12;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int HEADER_BG = 0xFF181020;
    private static final int CELL_BG = 0xFF181423;
    private static final int CELL_SEL = 0xFF332811;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCED0DE;
    private static final int DIM = 0xFF6E6E80;

    public MissionBoardScreen() {
        super(Component.literal("Tablón de Misiones"));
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
        boolean hasMission = cap != null && cap.hasMission();
        if (!hasMission) {
            out.add(new Btn("Caza", "accept:caza", l + 8, b - 80, 84, 20, true));
            out.add(new Btn("Entrega", "accept:entrega", l + 98, b - 80, 84, 20, true));
            out.add(new Btn("Exploración", "accept:exploracion", l + 188, b - 80, 84, 20, true));
            if (cap != null && Missions.eliteUnlocked(cap)) {
                out.add(new Btn("★ Élite", "accept:caza_elite", l + 98, b - 56, 84, 20, true));
            }
        } else {
            String type = cap.getMissionType();
            boolean killType = "caza".equals(type) || "caza_elite".equals(type);
            out.add(new Btn("Entregar", "submit", l + 20, b - 52, 80, 20, !killType));
            out.add(new Btn("Cancelar misión", "cancel", l + 110, b - 52, 100, 20, true));
        }
        out.add(new Btn("Cerrar", "close", left() + W / 2 - 30, b - 24, 60, 20, true));
        return out;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Btn b : actions()) {
            if (b.enabled() && mx >= b.x() && mx < b.x() + b.w() && my >= b.y() && my < b.y() + b.h()) {
                if ("close".equals(b.action())) { onClose(); }
                else { PacketDistributor.sendToServer(new MissionActionPacket(b.action())); onClose(); }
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
        g.fill(l, t + 19, r, t + 20, GOLD);
        g.drawCenteredString(font, "✦ Tablón de Misiones ✦", cx, t + 6, GOLD);

        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) { drawActions(g, mouseX, mouseY); return; }

        int tier = Missions.tier(cap);
        int y = t + 26;

        ReputationStanding.Standing standing = ReputationStanding.of(cap.getReputationAssociation());
        s(g, "Asociación: ", l + 10, y, 0xFFAAAAAA);
        s(g, ReputationStanding.label(standing) + " (" + cap.getReputationAssociation() + ")",
                l + 10 + font.width("Asociación: "), y, ReputationStanding.color(standing));
        // Fragmentos de estrella: viven aquí, que es donde se ganan (antes estaban en la Tarjeta).
        int fragments = Math.max(0, Math.min(5, cap.getStarFragments()));
        String stars = "★".repeat(fragments) + "§8" + "☆".repeat(5 - fragments);
        s(g, stars, l + W - 10 - font.width(stars), y, GOLD);
        y += 14;

        if (!cap.hasMission()) {
            s(g, "Misiones disponibles para tu rango:", l + 10, y, 0xFFCCCCCC); y += 14;
            row(g, l, y, "Caza", missionPreview("caza", tier), 0xFFFFAA00); y += 14;
            row(g, l, y, "Entrega", missionPreview("entrega", tier), 0xFF55FFFF); y += 14;
            row(g, l, y, "Exploración", missionPreview("exploracion", tier), 0xFF55FF55); y += 14;
            int eliteReq = NenConfig.COMMON.missionEliteRepRequirement.get();
            if (Missions.eliteUnlocked(cap)) {
                row(g, l, y, "ÉLITE", missionPreview("caza_elite", tier), 0xFFCC88FF);
            } else {
                g.fill(l + 6, y, l + 8, y + 10, 0xFF444444);
                s(g, "§7[ÉLITE] Requiere Rep. Asociación ≥ " + eliteReq, l + 12, y, 0xFF555566);
            }
            y += 18;
            s(g, "Elige el tipo de misión en los botones de abajo.", l + 10, y, 0xFF777788);
        } else {
            String type = cap.getMissionType();
            int progress = cap.getMissionProgress(), required = cap.getMissionRequired();
            s(g, "Misión activa:", l + 10, y, 0xFFFFFFFF); y += 14;
            int mColor = switch (type) {
                case "caza" -> 0xFFFFAA00;
                case "caza_elite" -> 0xFFCC88FF;
                case "mafia_caza" -> 0xFFFF4444;
                case "entrega" -> 0xFF55FFFF;
                default -> 0xFF55FF55;
            };
            g.fill(l + 6, y, l + 8, y + 10, mColor);
            s(g, Missions.describeActive(cap), l + 12, y, mColor); y += 20;

            if ("caza".equals(type) || "caza_elite".equals(type) || "mafia_caza".equals(type)) {
                s(g, "Progreso: " + progress + " / " + required, l + 10, y, 0xFFFFFFFF); y += 12;
                int barW = W - 40, filled = required > 0 ? (int) ((float) progress / required * barW) : 0;
                g.fill(l + 20, y, l + 20 + barW, y + 8, 0xFF1A1A1A);
                g.fill(l + 20, y, l + 20 + filled, y + 8, mColor); y += 14;
            } else if ("entrega".equals(type)) {
                s(g, "Lleva los materiales a este Puesto y pulsa Entregar.", l + 10, y, 0xFF888899);
            } else {
                s(g, "Llega a otro Puesto de Cazadores y pulsa Entregar.", l + 10, y, 0xFF888899);
            }

            if (cap.isMissionGivesFragment()) {
                y += 14;
                s(g, "★ Esta misión otorga un fragmento de estrella (" + cap.getStarFragments() + "/5)",
                        l + 10, y, GOLD);
            }
        }

        drawActions(g, mouseX, mouseY);
    }

    private void row(GuiGraphics g, int l, int y, String tag, String desc, int color) {
        g.fill(l + 6, y, l + 8, y + 10, color);
        s(g, "§7[" + tag + "] §r" + desc, l + 12, y, 0xFFCCCCCC);
    }

    private static String missionPreview(String type, int t) {
        return switch (type) {
            case "caza" -> "Eliminar " + (t >= 2 ? foe("cazador_renegado") + " x3 ★" : t == 1 ? foe("delincuente_nen") + " x4"
                    : foe("maton_callejero") + " x5");
            case "caza_elite" -> "mercenario_elite x3 (o guardia_real x2 si rep≥"
                    + NenConfig.COMMON.missionEliteRepRequirementHigh.get() + ")";
            case "entrega" -> (8 + t * 4) + "x lingote de hierro";
            default -> "Llegar a otro Puesto";
        };
    }

    private void drawActions(GuiGraphics g, int mouseX, int mouseY) {
        for (Btn b : actions()) {
            boolean hover = b.enabled() && mouseX >= b.x() && mouseX < b.x() + b.w()
                    && mouseY >= b.y() && mouseY < b.y() + b.h();
            int bg = !b.enabled() ? 0xFF14121A : (hover ? CELL_SEL : CELL_BG);
            g.fill(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), bg);
            g.fill(b.x(), b.y(), b.x() + b.w(), b.y() + 1, hover ? GOLD : PANEL_BORDER);
            g.drawCenteredString(font, b.label(), b.x() + b.w() / 2, b.y() + (b.h() - 8) / 2,
                    !b.enabled() ? DIM : (hover ? GOLD : TEXT));
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    /** Nombre visible de un enemigo del mod. */
    static String foe(String id) {
        return Component.translatable("entity.myhunterxh." + id).getString();
    }
}
