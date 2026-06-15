package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.PhoneActionPacket;
import com.myhunterxh.phone.PhoneContacts;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Teléfono de Cazador (Fase 10.4). Pestañas: Contactos (llamar/duelo), GPS (localizar con
 * cooldown + brújula), Contratos (progreso activo), Tarjeta digital y Contactos de jugadores.
 * Mismo estilo nítido del Árbol de Hatsu (renderBackground + g.fill + texto sin sombra + clics
 * por zona, sin widgets Button ni fillGradient).
 */
public class HunterPhoneScreen extends Screen {

    private static final int W = 320;
    private static final int H = 240;
    private static final int PANEL_BG = 0xF20C0A12;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int HEADER_BG = 0xFF101824;
    private static final int CELL_BG = 0xFF161B26;
    private static final int CELL_SEL = 0xFF26303F;
    private static final int CYAN = 0xFF55CCFF;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCED0DE;
    private static final int DIM = 0xFF6E6E80;

    private static final String[] TAB_NAMES = {"Contactos", "GPS", "Contratos", "Tarjeta", "Jugadores"};

    private final Set<String> unlocked = new HashSet<>();
    private final List<String> playerContacts = new ArrayList<>();
    private int tab = 0;

    private final List<String> mentorContacts = new ArrayList<>();

    public HunterPhoneScreen(String unlockedCsv, String playerCsv, String mentorCsv) {
        super(Component.literal("Teléfono de Cazador"));
        if (unlockedCsv != null && !unlockedCsv.isEmpty()) {
            for (String s : unlockedCsv.split(",")) if (!s.isBlank()) unlocked.add(s.trim());
        }
        if (playerCsv != null && !playerCsv.isEmpty()) {
            for (String s : playerCsv.split(",")) if (!s.isBlank()) playerContacts.add(s.trim());
        }
        if (mentorCsv != null && !mentorCsv.isEmpty()) {
            for (String s : mentorCsv.split(",")) if (!s.isBlank()) mentorContacts.add(s.trim());
        }
    }

    private static String cap1(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
    private static String mentorId(String entry) { int i = entry.indexOf(':'); return i < 0 ? entry : entry.substring(0, i); }
    private static int mentorLoy(String entry) {
        int i = entry.indexOf(':');
        if (i < 0) return 0;
        try { return Integer.parseInt(entry.substring(i + 1)); } catch (NumberFormatException e) { return 0; }
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private void s(GuiGraphics g, String t, int x, int y, int c) { g.drawString(this.font, t, x, y, c, false); }

    private record Hit(String action, int x, int y, int w, int h, boolean enabled) {}

    /** Construye las zonas clicables del frame actual (pestañas + acciones de la pestaña). */
    private List<Hit> hits() {
        List<Hit> out = new ArrayList<>();
        int l = left(), t = top();
        // Pestañas
        int tabW = (W - 4) / TAB_NAMES.length;
        for (int i = 0; i < TAB_NAMES.length; i++) {
            out.add(new Hit("tab:" + i, l + 2 + i * tabW, t + 22, tabW - 2, 16, true));
        }
        int bx = l + 12, by = t + 46;
        switch (tab) {
            case 0 -> { // Contactos
                for (PhoneContacts.Contact c : PhoneContacts.Contact.values()) {
                    boolean on = unlocked.contains(c.id);
                    int rowY = by;
                    if (c.duel) {
                        out.add(new Hit("send:duel:" + c.id, l + W - 90, rowY, 78, 16, on));
                    } else {
                        out.add(new Hit("send:call:" + c.id, l + W - 90, rowY, 78, 16, on));
                    }
                    by += 26;
                }
                for (String mid : mentorContacts) {
                    String id = mentorId(mid);
                    out.add(new Hit("send:mentor_call:" + id, l + W - 150, by, 70, 16, true));
                    out.add(new Hit("send:mentor_intro:" + id, l + W - 76, by, 70, 16, true));
                    by += 22;
                }
            }
            case 1 -> { // GPS
                String[][] g = gpsRows();
                for (String[] row : g) {
                    out.add(new Hit("send:gps:" + row[0], l + W - 86, by, 74, 16, true));
                    by += 22;
                }
                out.add(new Hit("gpscancel", bx, t + H - 40, 120, 16, ClientNenData.gpsTarget() != null));
            }
            case 4 -> { // Jugadores
                int py = by + 14;
                for (String name : playerContacts) {
                    out.add(new Hit("msg:" + name, bx, py, W - 24, 14, true));
                    py += 16;
                }
            }
            default -> { /* Contratos / Tarjeta: solo lectura */ }
        }
        out.add(new Hit("close", l + W / 2 - 30, t + H - 20, 60, 16, true));
        return out;
    }

    private static String[][] gpsRows() {
        return new String[][]{
                {"village", "Localizar aldea"},
                {"home", "Volver a casa (cama)"},
                {"post", "Puesto de Cazadores"},
                {"mafia", "Guarida de la Mafia"},
                {"special", "Estructura especial"},
        };
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Hit h : hits()) {
            if (!h.enabled()) continue;
            if (mx >= h.x() && mx < h.x() + h.w() && my >= h.y() && my < h.y() + h.h()) {
                String a = h.action();
                if (a.startsWith("tab:")) {
                    tab = Integer.parseInt(a.substring(4));
                } else if (a.startsWith("send:")) {
                    PacketDistributor.sendToServer(new PhoneActionPacket(a.substring(5)));
                    onClose();
                } else if (a.startsWith("msg:")) {
                    var conn = net.minecraft.client.Minecraft.getInstance().getConnection();
                    if (conn != null) conn.sendCommand("msg " + a.substring(4));
                    onClose();
                } else if (a.equals("gpscancel")) {
                    ClientNenData.clearGpsTarget();
                } else if (a.equals("close")) {
                    onClose();
                }
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        this.renderBackground(g, mouseX, mouseY, pt);
        int l = left(), t = top(), r = l + W, cx = l + W / 2;

        g.fill(l - 1, t - 1, r + 1, t + H + 1, PANEL_BORDER);
        g.fill(l, t, r, t + H, PANEL_BG);
        g.fill(l, t, r, t + 19, HEADER_BG);
        g.fill(l, t + 19, r, t + 20, CYAN);
        g.drawCenteredString(font, "✆ TELÉFONO DE CAZADOR ✆", cx, t + 6, CYAN);

        // Pestañas
        int tabW = (W - 4) / TAB_NAMES.length;
        for (int i = 0; i < TAB_NAMES.length; i++) {
            int tx = l + 2 + i * tabW;
            boolean cur = i == tab;
            boolean hov = mouseX >= tx && mouseX < tx + tabW - 2 && mouseY >= t + 22 && mouseY < t + 38;
            g.fill(tx, t + 22, tx + tabW - 2, t + 38, cur ? CELL_SEL : CELL_BG);
            if (cur) g.fill(tx, t + 37, tx + tabW - 2, t + 38, CYAN);
            g.drawCenteredString(font, TAB_NAMES[i], tx + (tabW - 2) / 2, t + 26, cur ? CYAN : (hov ? TEXT : DIM));
        }

        INenCapability cap = ClientNenData.localPlayer();
        int bx = l + 12, by = t + 46;
        switch (tab) {
            case 0 -> renderContacts(g, l, by, mouseX, mouseY);
            case 1 -> renderGps(g, l, bx, by, mouseX, mouseY);
            case 2 -> renderContracts(g, bx, by, cap);
            case 3 -> renderCard(g, bx, by, cap);
            default -> renderPlayers(g, bx, by, mouseX, mouseY);
        }

        // Botón cerrar
        boolean hovClose = mouseX >= cx - 30 && mouseX < cx + 30 && mouseY >= t + H - 20 && mouseY < t + H - 4;
        g.fill(cx - 30, t + H - 20, cx + 30, t + H - 4, hovClose ? CELL_SEL : CELL_BG);
        g.fill(cx - 30, t + H - 20, cx + 30, t + H - 19, hovClose ? CYAN : PANEL_BORDER);
        g.drawCenteredString(font, "Cerrar", cx, t + H - 16, hovClose ? CYAN : TEXT);
    }

    private void cellButton(GuiGraphics g, String label, int x, int y, int w, boolean enabled, boolean hov, int accent) {
        int bg = !enabled ? 0xFF14121A : (hov ? CELL_SEL : CELL_BG);
        g.fill(x, y, x + w, y + 16, bg);
        g.fill(x, y, x + w, y + 1, hov && enabled ? accent : PANEL_BORDER);
        g.drawCenteredString(font, label, x + w / 2, y + 4, !enabled ? DIM : (hov ? accent : TEXT));
    }

    private void renderContacts(GuiGraphics g, int l, int by, int mouseX, int mouseY) {
        for (PhoneContacts.Contact c : PhoneContacts.Contact.values()) {
            boolean on = unlocked.contains(c.id);
            s(g, (on ? "§f" : "§8🔒 ") + c.displayName, l + 12, by + 2, on ? TEXT : DIM);
            if (!on) {
                s(g, "Bloqueado", l + 24, by + 12, DIM);
            } else {
                String label = c.duel ? "Convocar duelo" : "Llamar";
                int x = l + W - 90;
                boolean hov = mouseX >= x && mouseX < x + 78 && mouseY >= by && mouseY < by + 16;
                cellButton(g, label, x, by, 78, true, hov, c.duel ? 0xFFFF6688 : 0xFF66FF99);
            }
            by += 26;
        }
        for (String mid : mentorContacts) {
            s(g, "§dMentor: §f" + cap1(mentorId(mid)) + " §7(♥" + mentorLoy(mid) + ")", l + 12, by + 4, TEXT);
            int x1 = l + W - 150, x2 = l + W - 76;
            boolean h1 = mouseX >= x1 && mouseX < x1 + 70 && mouseY >= by && mouseY < by + 16;
            boolean h2 = mouseX >= x2 && mouseX < x2 + 70 && mouseY >= by && mouseY < by + 16;
            cellButton(g, "Llamar", x1, by, 70, true, h1, 0xFF66CCFF);
            cellButton(g, "Presentar", x2, by, 70, true, h2, GOLD);
            by += 22;
        }
    }

    private void renderGps(GuiGraphics g, int l, int bx, int by, int mouseX, int mouseY) {
        for (String[] row : gpsRows()) {
            s(g, row[1], bx, by + 4, TEXT);
            int x = l + W - 86;
            boolean hov = mouseX >= x && mouseX < x + 74 && mouseY >= by && mouseY < by + 16;
            cellButton(g, "Localizar", x, by, 74, true, hov, CYAN);
            by += 22;
        }
        if (ClientNenData.gpsTarget() != null) {
            boolean hov = mouseX >= bx && mouseX < bx + 120 && mouseY >= top() + H - 40 && mouseY < top() + H - 24;
            cellButton(g, "Cancelar brújula", bx, top() + H - 40, 120, true, hov, 0xFFFF6688);
        } else {
            s(g, "§7Brújula inactiva.", bx, top() + H - 36, DIM);
        }
    }

    private void renderContracts(GuiGraphics g, int bx, int by, INenCapability cap) {
        s(g, "§eContratos activos", bx, by, GOLD); by += 14;
        if (cap == null || !cap.hasMission()) {
            s(g, "§7No tienes contratos activos.", bx, by, DIM);
            return;
        }
        s(g, Missions.describeActive(cap).getString(), bx, by, TEXT); by += 12;
        if (!"exploracion".equals(cap.getMissionType())) {
            s(g, "Progreso: §f" + cap.getMissionProgress() + " / " + cap.getMissionRequired(), bx, by, 0xFFAAAAAA);
        }
    }

    private void renderCard(GuiGraphics g, int bx, int by, INenCapability cap) {
        s(g, "§eTarjeta digital", bx, by, GOLD); by += 14;
        if (cap == null) { s(g, "§7Sin datos.", bx, by, DIM); return; }
        s(g, "Rango: §6" + cap.getHunterRank().getDisplayName(), bx, by, TEXT); by += 12;
        s(g, "Nivel: §b" + cap.getHunterLevel() + " §7· XP: §f" + cap.getHunterXP(), bx, by, TEXT); by += 12;
        String nen = cap.getNenType() == NenType.UNKNOWN ? "§7???" : "§b" + cap.getNenType().getDisplayName();
        s(g, "Tipo de Nen: " + nen, bx, by, TEXT); by += 12;
        String clan = net.minecraft.locale.Language.getInstance()
                .getOrDefault(cap.getHunterClan().getTranslationKey(), cap.getHunterClan().getSerialName());
        s(g, "Clan: §f" + clan, bx, by, TEXT); by += 12;
        HunterRole role = cap.getHunterRole();
        String roleStr = role == HunterRole.NONE ? "§7sin rol" : role.getDisplayName();
        s(g, "Rol: §f" + roleStr + " §7(" + cap.getActiveRolePrestige() + ")", bx, by, TEXT); by += 12;
        s(g, "§7Copia digital: si pierdes la tarjeta física, sigues teniéndola aquí.", bx, by + 4, DIM);
    }

    private void renderPlayers(GuiGraphics g, int bx, int by, int mouseX, int mouseY) {
        s(g, "§eContactos de jugadores", bx, by, GOLD);
        int py = by + 14;
        if (playerContacts.isEmpty()) {
            s(g, "§7Sin contactos todavía.", bx, py, DIM);
        } else {
            int w = W - 24;
            for (String name : playerContacts) {
                boolean hov = mouseX >= bx && mouseX < bx + w && mouseY >= py && mouseY < py + 14;
                g.fill(bx, py, bx + w, py + 14, hov ? CELL_SEL : CELL_BG);
                s(g, "✉ " + name + "  §7(abrir chat)", bx + 4, py + 3, hov ? CYAN : TEXT);
                py += 16;
            }
        }
        s(g, "§7Shift + clic derecho sobre un jugador para añadirlo.", bx, top() + H - 30, DIM);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
