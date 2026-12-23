package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.PhoneActionPacket;
import com.myhunterxh.phone.Bestiary;
import com.myhunterxh.phone.PhoneContacts;
import com.myhunterxh.story.underworld.UnderworldChapter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Teléfono de Cazador. Pestañas: Contactos (llamar/duelo/mentores), GPS (localizar con cooldown +
 * brújula), Contratos, Tarjeta digital, Jugadores e Intel (bestiario descubierto). Estilo nítido
 * del Árbol de Hatsu (renderBackground + g.fill + texto sin sombra + clics por zona, sin widgets
 * Button ni fillGradient) con acentos "tech" (barra de estado, rejilla, esquinas).
 */
public class HunterPhoneScreen extends NenScreen {

    private static final int W = 320;
    private static final int H = 240;
    private static final int PANEL_BG = 0xF2070A12;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int HEADER_BG = 0xFF0B1422;
    private static final int CELL_BG = 0xFF111824;
    private static final int CELL_SEL = 0xFF1F2C3C;
    private static final int GRID = 0x14_55CCFF;
    private static final int CYAN = 0xFF55CCFF;
    private static final int GOLD = 0xFFFFD23C;
    private static final int GREEN = 0xFF66FF99;
    private static final int RED = 0xFFFF6688;
    private static final int TEXT = 0xFFCED0DE;
    private static final int DIM = 0xFF6E6E80;

    private static final String[] TAB_NAMES = {"Contactos", "GPS", "Contratos", "Tarjeta", "Jugadores", "Intel"};

    private final Set<String> unlocked = new HashSet<>();
    private final List<String> playerContacts = new ArrayList<>();
    private final List<String> mentorContacts = new ArrayList<>();
    private final Set<String> bestiary = new HashSet<>();
    private int tab = 0;

    // Estado de la pestaña Intel.
    private int intelScroll = 0;
    private int intelSel = 0;
    // Desplazamiento de la lista de mentores en Contactos (evita el overflow).
    private int contactScroll = 0;

    // Contactos fijos en dos columnas, con la tira de la historia encima si el arco 2 ha empezado.
    private static final int CONTACT_W = 146;
    private static final int CONTACT_H = 20;
    private static final int CALL_W = 48;
    private static final int STORY_H = 38;

    /** Capítulo del arco 2 en curso, o null. */
    private static UnderworldChapter chapter() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? null : UnderworldChapter.of(cap);
    }

    private int contactsTop() { return top() + 46 + (chapter() == null ? 0 : STORY_H + 4); }
    private int contactX(int i) { return left() + 10 + (i % 2) * (CONTACT_W + 8); }
    private int contactY(int i) { return contactsTop() + (i / 2) * (CONTACT_H + 4); }
    private int mentorsTop() { return contactY(PhoneContacts.Contact.values().length + 1) + 2; }

    /** Filas de mentor visibles a la vez bajo los contactos fijos. */
    private int mentorVisibleRows() {
        return Math.max(1, (top() + H - 36 - mentorsTop()) / 20);
    }

    public HunterPhoneScreen(String unlockedCsv, String playerCsv, String mentorCsv, String bestiaryCsv) {
        super(Component.literal("Teléfono de Cazador"));
        addAll(unlockedCsv, unlocked);
        addAllList(playerCsv, playerContacts);
        addAllList(mentorCsv, mentorContacts);
        addAll(bestiaryCsv, bestiary);
    }

    private static void addAll(String csv, Set<String> into) {
        if (csv != null && !csv.isEmpty()) {
            for (String s : csv.split(",")) if (!s.isBlank()) into.add(s.trim());
        }
    }
    private static void addAllList(String csv, List<String> into) {
        if (csv != null && !csv.isEmpty()) {
            for (String s : csv.split(",")) if (!s.isBlank()) into.add(s.trim());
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

    private int intelVisibleRows() { return (H - 46 - 26) / 13; }

    private static int catColor(Bestiary.Category c) {
        return switch (c) {
            case MENTOR -> CYAN;
            case RIVAL -> GOLD;
            case AMENAZA -> RED;
            case ALIADO -> GREEN;
        };
    }
    private static String catLabel(Bestiary.Category c) {
        return switch (c) {
            case MENTOR -> "Mentor";
            case RIVAL -> "Rival";
            case AMENAZA -> "Amenaza";
            case ALIADO -> "Aliado";
        };
    }

    /** Construye las zonas clicables del frame actual (pestañas + acciones de la pestaña). */
    private List<Hit> hits() {
        List<Hit> out = new ArrayList<>();
        int l = left(), t = top();
        int tabW = (W - 4) / TAB_NAMES.length;
        for (int i = 0; i < TAB_NAMES.length; i++) {
            out.add(new Hit("tab:" + i, l + 2 + i * tabW, t + 22, tabW - 2, 16, true));
        }
        int bx = l + 12, by = t + 46;
        switch (tab) {
            case 0 -> { // Contactos
                PhoneContacts.Contact[] all = PhoneContacts.Contact.values();
                for (int i = 0; i < all.length; i++) {
                    out.add(new Hit("send:" + (all[i].duel ? "duel:" : "call:") + all[i].id,
                            contactX(i) + CONTACT_W - CALL_W - 2, contactY(i) + 2, CALL_W, 16, unlocked.contains(all[i].id)));
                }
                by = mentorsTop();
                int vis = mentorVisibleRows();
                int from = Math.min(contactScroll, Math.max(0, mentorContacts.size() - vis));
                for (int mi = from; mi < mentorContacts.size() && mi < from + vis; mi++) {
                    String id = mentorId(mentorContacts.get(mi));
                    out.add(new Hit("send:mentor_call:" + id, l + W - 150, by, 70, 16, true));
                    out.add(new Hit("send:mentor_intro:" + id, l + W - 76, by, 70, 16, true));
                    by += 20;
                }
            }
            case 1 -> { // GPS
                for (String[] row : gpsRows()) {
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
            case 5 -> { // Intel
                int visible = intelVisibleRows();
                List<Bestiary.Entry> all = Bestiary.all();
                int rowY = by;
                for (int i = 0; i < visible && (i + intelScroll) < all.size(); i++) {
                    out.add(new Hit("intel:" + (i + intelScroll), l + 8, rowY, 134, 13, true));
                    rowY += 13;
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
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (tab == 5) {
            int max = Math.max(0, Bestiary.all().size() - intelVisibleRows());
            intelScroll = Mth.clamp(intelScroll - (int) Math.signum(dy), 0, max);
            return true;
        }
        if (tab == 0) {
            int max = Math.max(0, mentorContacts.size() - mentorVisibleRows());
            contactScroll = Mth.clamp(contactScroll - (int) Math.signum(dy), 0, max);
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Hit h : hits()) {
            if (!h.enabled()) continue;
            if (mx >= h.x() && mx < h.x() + h.w() && my >= h.y() && my < h.y() + h.h()) {
                String a = h.action();
                if (a.startsWith("tab:")) {
                    tab = Integer.parseInt(a.substring(4));
                } else if (a.startsWith("intel:")) {
                    intelSel = Integer.parseInt(a.substring(6));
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
        int l = left(), t = top(), r = l + W, b = t + H, cx = l + W / 2;

        g.fill(l - 1, t - 1, r + 1, b + 1, PANEL_BORDER);
        g.fill(l, t, r, b, PANEL_BG);

        // Rejilla "tech" tenue de fondo.
        for (int gx = l + 8; gx < r; gx += 16) g.fill(gx, t + 40, gx + 1, b - 22, GRID);
        for (int gy = t + 40; gy < b - 22; gy += 16) g.fill(l + 1, gy, r - 1, gy + 1, GRID);

        // Cabecera con barra de estado.
        g.fill(l, t, r, t + 19, HEADER_BG);
        g.fill(l, t + 19, r, t + 20, CYAN);
        g.drawCenteredString(font, "✆ TELÉFONO DE CAZADOR", cx, t + 6, CYAN);
        s(g, "▮▮▮ 4G", l + 6, t + 6, GREEN);
        String batt = "⚡100%";
        s(g, batt, r - 6 - font.width(batt), t + 6, GREEN);

        // Esquinas de marco.
        drawCorners(g, l, t, r, b);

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
            case 0 -> renderContacts(g, l, mouseX, mouseY);
            case 1 -> renderGps(g, l, bx, by, mouseX, mouseY);
            case 2 -> renderContracts(g, bx, by, cap);
            case 3 -> renderCard(g, bx, by, cap);
            case 4 -> renderPlayers(g, bx, by, mouseX, mouseY);
            default -> renderIntel(g, l, by, mouseX, mouseY);
        }

        boolean hovClose = mouseX >= cx - 30 && mouseX < cx + 30 && mouseY >= b - 20 && mouseY < b - 4;
        g.fill(cx - 30, b - 20, cx + 30, b - 4, hovClose ? CELL_SEL : CELL_BG);
        g.fill(cx - 30, b - 20, cx + 30, b - 19, hovClose ? CYAN : PANEL_BORDER);
        g.drawCenteredString(font, "Cerrar", cx, b - 16, hovClose ? CYAN : TEXT);
    }

    private void drawCorners(GuiGraphics g, int l, int t, int r, int b) {
        int n = 6;
        g.fill(l, t, l + n, t + 1, CYAN); g.fill(l, t, l + 1, t + n, CYAN);
        g.fill(r - n, t, r, t + 1, CYAN); g.fill(r - 1, t, r, t + n, CYAN);
        g.fill(l, b - 1, l + n, b, CYAN); g.fill(l, b - n, l + 1, b, CYAN);
        g.fill(r - n, b - 1, r, b, CYAN); g.fill(r - 1, b - n, r, b, CYAN);
    }

    private void cellButton(GuiGraphics g, String label, int x, int y, int w, boolean enabled, boolean hov, int accent) {
        int bg = !enabled ? 0xFF14121A : (hov ? CELL_SEL : CELL_BG);
        g.fill(x, y, x + w, y + 16, bg);
        g.fill(x, y, x + w, y + 1, hov && enabled ? accent : PANEL_BORDER);
        g.drawCenteredString(font, label, x + w / 2, y + 4, !enabled ? DIM : (hov ? accent : TEXT));
    }

    /** Por dónde vas en el arco 2 y qué toca hacer. */
    private void renderStory(GuiGraphics g, int l, UnderworldChapter chapter) {
        INenCapability cap = ClientNenData.localPlayer();
        int x = l + 10, y = top() + 46, w = W - 20;
        g.fill(x, y, x + w, y + STORY_H, 0xFF1A0E16);
        g.fill(x, y, x + 2, y + STORY_H, 0xFFE0263C);
        String title = chapter == UnderworldChapter.FIN ? "Las mafias y el talismán · completado"
                : "Capítulo " + chapter.number() + "/" + UnderworldChapter.COUNT + " · " + chapter.title;
        s(g, title, x + 8, y + 5, GOLD);
        int ly = y + 16;
        List<FormattedCharSequence> lines = this.font.split(Component.literal(chapter.objective(cap)), w - 14);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            g.drawString(this.font, lines.get(i), x + 8, ly, TEXT, false);
            ly += 10;
        }
    }

    private void renderContacts(GuiGraphics g, int l, int mouseX, int mouseY) {
        UnderworldChapter chapter = chapter();
        if (chapter != null) renderStory(g, l, chapter);
        PhoneContacts.Contact[] all = PhoneContacts.Contact.values();
        for (int i = 0; i < all.length; i++) {
            PhoneContacts.Contact c = all[i];
            boolean on = unlocked.contains(c.id);
            int x = contactX(i), y = contactY(i);
            g.fill(x, y, x + CONTACT_W, y + CONTACT_H, CELL_BG);
            s(g, on ? c.displayName : "🔒 " + c.displayName, x + 6, y + 6, on ? TEXT : DIM);
            if (!on) continue;
            int bx = x + CONTACT_W - CALL_W - 2;
            boolean hov = mouseX >= bx && mouseX < bx + CALL_W && mouseY >= y + 2 && mouseY < y + 18;
            cellButton(g, c.duel ? "Duelo" : "Llamar", bx, y + 2, CALL_W, true, hov, c.duel ? RED : GREEN);
        }
        int by = mentorsTop();
        int vis = mentorVisibleRows();
        int from = Math.min(contactScroll, Math.max(0, mentorContacts.size() - vis));
        for (int mi = from; mi < mentorContacts.size() && mi < from + vis; mi++) {
            String mid = mentorContacts.get(mi);
            s(g, "§dMentor: §f" + cap1(mentorId(mid)) + " §7(♥" + mentorLoy(mid) + ")", l + 12, by + 4, TEXT);
            int x1 = l + W - 150, x2 = l + W - 76;
            boolean h1 = mouseX >= x1 && mouseX < x1 + 70 && mouseY >= by && mouseY < by + 16;
            boolean h2 = mouseX >= x2 && mouseX < x2 + 70 && mouseY >= by && mouseY < by + 16;
            cellButton(g, "Llamar", x1, by, 70, true, h1, 0xFF66CCFF);
            cellButton(g, "Presentar", x2, by, 70, true, h2, GOLD);
            by += 20;
        }
        // Aviso de scroll si hay más mentores de los que caben.
        if (mentorContacts.size() > vis) {
            s(g, "§8(rueda ▲▼  " + (from + 1) + "-" + Math.min(mentorContacts.size(), from + vis)
                    + "/" + mentorContacts.size() + ")", l + 12, by + 2, DIM);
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
            cellButton(g, "Cancelar brújula", bx, top() + H - 40, 120, true, hov, RED);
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

    private void renderIntel(GuiGraphics g, int l, int by, int mouseX, int mouseY) {
        List<Bestiary.Entry> all = Bestiary.all();
        int listX = l + 8, listW = 134;
        int visible = intelVisibleRows();
        // Cabecera de progreso.
        s(g, "§eBestiario §7" + bestiary.size() + "/" + all.size(), listX, top() + 30, GOLD);

        int rowY = by;
        for (int i = 0; i < visible && (i + intelScroll) < all.size(); i++) {
            int idx = i + intelScroll;
            Bestiary.Entry e = all.get(idx);
            boolean known = bestiary.contains(e.id());
            boolean sel = idx == intelSel;
            boolean hov = mouseX >= listX && mouseX < listX + listW && mouseY >= rowY && mouseY < rowY + 13;
            if (sel || hov) g.fill(listX, rowY, listX + listW, rowY + 13, sel ? CELL_SEL : CELL_BG);
            String name = known ? e.display() : "??? §8(sin datos)";
            s(g, name, listX + 3, rowY + 3, known ? catColor(e.cat()) : DIM);
            rowY += 13;
        }
        // Indicador de scroll.
        if (all.size() > visible) {
            s(g, "§7▲▼", listX + listW - 14, top() + 30, DIM);
        }

        // Panel de detalle.
        int dx = l + 150, dxr = l + W - 8;
        g.fill(dx, by, dxr, top() + H - 24, CELL_BG);
        g.fill(dx, by, dxr, by + 1, PANEL_BORDER);
        int tx = dx + 6, ty = by + 6;
        if (intelSel < 0 || intelSel >= all.size()) return;
        Bestiary.Entry e = all.get(intelSel);
        boolean known = bestiary.contains(e.id());
        if (!known) {
            s(g, "§7Ficha sin descubrir.", tx, ty, DIM); ty += 14;
            for (FormattedCharSequence line : font.split(Component.literal(
                    "Combate o crúzate con esta entidad para revelar su intel."), dxr - tx - 4)) {
                g.drawString(font, line, tx, ty, DIM, false); ty += 11;
            }
            return;
        }
        s(g, e.display(), tx, ty, catColor(e.cat())); ty += 12;
        s(g, "§7" + catLabel(e.cat()) + (e.type() != null ? " · " + e.type().getDisplayName() : ""), tx, ty, DIM);
        ty += 14;
        for (FormattedCharSequence line : font.split(Component.literal(e.intel()), dxr - tx - 4)) {
            g.drawString(font, line, tx, ty, TEXT, false); ty += 11;
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
