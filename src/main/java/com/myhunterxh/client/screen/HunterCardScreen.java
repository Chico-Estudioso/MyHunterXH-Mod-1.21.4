package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ClientScreenOpener;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.NenTier;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Tarjeta de Cazador. Construida a partir de {@link HatsuTreeScreen} (misma técnica de dibujo:
 * {@code renderBackground} + panel con {@code g.fill} + texto sin sombra + clics por zona con
 * {@code mouseClicked}, SIN widgets {@code Button}). El contenido son las estadísticas del jugador
 * en dos columnas, con tres "celdas" de acción al pie (Logros, Rol, Cerrar).
 */
public class HunterCardScreen extends NenScreen {

    private static final int W = 360;
    private static final int H = 270;
    /** Y (relativo a top()) donde empieza el cuerpo de dos columnas, bajo la banda 3D de héroe. */
    private static final int BODY_TOP = 60;

    private static final int PANEL_BG = 0xF20C0A12;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int HEADER_BG = 0xFF181020;
    private static final int CELL_BG = 0xFF181423;
    private static final int CELL_SEL = 0xFF332811;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCED0DE;
    private static final int DIM = 0xFF6E6E80;

    private boolean showRol;
    private boolean showLogros;

    public HunterCardScreen() {
        super(Component.literal("Tarjeta de Cazador"));
    }

    private int left() { return (this.width - W) / 2; }
    // Clamp para que, en pantallas cortas / GUI grande, la tarjeta no se salga por arriba.
    private int top() { return Math.max(2, (this.height - H) / 2); }

    /** Texto del cuerpo SIN sombra, igual que el Árbol de Hatsu. */
    private void s(GuiGraphics g, String text, int x, int y, int color) {
        g.drawString(this.font, text, x, y, color, false);
    }

    @Override
    protected void init() {
        showRol = false;
        showLogros = false;
        INenCapability cap = ClientNenData.localPlayer();
        if (cap != null && cap.isNenUnlocked()) {
            showLogros = true;
            showRol = cap.getHunterRole() == HunterRole.NONE;
        }
    }

    private record Btn(String label, int id, int x, int y, int w, int h) {} // id: 0=logros 1=rol 2=cerrar

    private List<Btn> actions() {
        List<Btn> out = new ArrayList<>();
        int l = left(), t = top();
        int bh = 16, bw = 104, gap = 8, by = t + H - 22;
        List<Object[]> defs = new ArrayList<>();
        if (showLogros) defs.add(new Object[]{"Logros de Nen", 0});
        if (showRol) defs.add(new Object[]{"Elegir rol", 1});
        defs.add(new Object[]{"Cerrar", 2});
        int total = defs.size() * bw + (defs.size() - 1) * gap;
        int sx = l + (W - total) / 2;
        for (int i = 0; i < defs.size(); i++) {
            out.add(new Btn((String) defs.get(i)[0], (int) defs.get(i)[1], sx + i * (bw + gap), by, bw, bh));
        }
        return out;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Btn b : actions()) {
            if (mx >= b.x() && mx < b.x() + b.w() && my >= b.y() && my < b.y() + b.h()) {
                switch (b.id()) {
                    case 0 -> ClientScreenOpener.openAchievements();
                    case 1 -> ClientScreenOpener.openRoleSelect();
                    default -> onClose();
                }
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top(), r = l + W;

        INenCapability cap = ClientNenData.localPlayer();
        int themeCol = cap != null ? (0xFF000000 | (cap.getNenType().getColor() & 0xFFFFFF)) : GOLD;

        // Panel + cabecera (idéntico al Árbol).
        g.fill(l - 1, t - 1, r + 1, t + H + 1, PANEL_BORDER);
        g.fill(l, t, r, t + H, PANEL_BG);
        g.fill(l, t, r, t + 19, HEADER_BG);
        g.fill(l, t + 19, r, t + 20, themeCol);
        g.drawCenteredString(this.font, "✦ TARJETA DE CAZADOR ✦", l + W / 2, t + 6, GOLD);

        if (cap == null || !cap.isNenUnlocked()) {
            g.drawCenteredString(this.font, "Sin licencia de Cazador", l + W / 2, t + H / 2, 0xFFFF5555);
            drawActions(g, mouseX, mouseY);
            return;
        }

        // ===== Banda de héroe 3D (retrato del jugador + orbe de aura de su tipo) =====
        renderCardHero(g, cap, l, t, mouseX, mouseY);

        Language lang = Language.getInstance();
        int nenColor = 0xFF000000 | cap.getNenType().getColor();
        int colW = (W - 30) / 2;
        int lx = l + 12;
        int rx = l + W / 2 + 6;
        g.fill(l + W / 2, t + BODY_TOP, l + W / 2 + 1, t + H - 26, 0x22FFFFFF); // separador central (hasta el pie)

        // ===== Columna izquierda: identidad =====
        HunterRole role = cap.getHunterRole();
        int prest = cap.getActiveRolePrestige();
        // Emblema del rol junto al nombre (sustituye al icono genérico cuando tienes rol).
        String emblem = role != HunterRole.NONE ? "  " + role.getPrestigeIcon() : "";
        int y = t + BODY_TOP;
        s(g, "Nombre: §e" + Minecraft.getInstance().player.getGameProfile().getName() + emblem, lx, y, TEXT); y += 12;

        int stars = Math.max(0, cap.getHunterRank().ordinal() - 2);
        String starStr = "★".repeat(stars) + "☆".repeat(Math.max(0, 3 - stars));
        s(g, "Rango: §6" + cap.getHunterRank().getDisplayName() + " §e" + starStr, lx, y, TEXT); y += 12;

        if (role != HunterRole.NONE) {
            int roleColor = 0xFF000000 | role.getColor();
            String roleName = lang.getOrDefault(role.getTranslationKey(), role.getDisplayName());
            // Marcador de prestigio del rol = su propia insignia repetida (no estrellas).
            String badge = role.getPrestigeIcon().repeat(Math.min(Math.max(prest, 0), 5));
            s(g, "Rol: ", lx, y, TEXT);
            s(g, roleName + " " + badge + " §7(" + prest + ")", lx + font.width("Rol: "), y, roleColor);
            y += 12;
        }

        NenTier tier = NenTier.fromLevel(cap.getHunterLevel());
        String tierLabel = switch (tier) {
            case PRINCIPIANTE -> "Principiante";
            case AVANZADO -> "Avanzado";
            case EXPERTO -> "Experto";
            case ELITE -> "§6Élite";
        };
        s(g, "Nivel: §b" + cap.getHunterLevel() + "§7/100 §f[" + tierLabel + "§f]", lx, y, TEXT); y += 11;

        int xp = cap.getHunterXP();
        int lvl = cap.getHunterLevel();
        int xpForCur = lvl > 1 ? (lvl - 1) * (lvl - 1) * 4 : 0;
        int xpForNext = lvl < 100 ? lvl * lvl * 4 : xp;
        int inLvl = xp - xpForCur, need = xpForNext - xpForCur;
        int filled = need > 0 ? (int) ((float) inLvl / need * colW) : colW;
        filled = Math.max(0, Math.min(colW, filled));
        s(g, "XP: §f" + inLvl + "§7/" + need, lx, y, DIM); y += 10;
        g.fill(lx, y, lx + colW, y + 5, 0xFF1A1A33);
        g.fill(lx, y, lx + filled, y + 5, themeCol); y += 9;

        int toNext = NenProgression.xpToNextRank(cap);
        if (toNext >= 0) {
            HunterRank next = HunterRank.values()[cap.getHunterRank().ordinal() + 1];
            s(g, "Sig. rango: §6" + next.getDisplayName() + " §7(+" + toNext + ")", lx, y, DIM);
        } else {
            s(g, "§6Rango máximo", lx, y, DIM);
        }
        y += 12;

        String nenName = lang.getOrDefault("nen.myhunterxh.type." + cap.getNenType().name().toLowerCase(),
                cap.getNenType().getDisplayName());
        s(g, "Tipo: ", lx, y, TEXT);
        s(g, nenName, lx + font.width("Tipo: "), y, nenColor); y += 12;

        if (cap.getNenType() == NenType.TRANSMUTER) {
            ElementAffinity ea = cap.getElementAffinity();
            if (ea != null && ea != ElementAffinity.NONE) {
                int eaColor = 0xFF000000 | ea.getColor();
                s(g, "Afinidad: ", lx, y, TEXT);
                s(g, "⚡ " + lang.getOrDefault(ea.getTranslationKey(), ea.getDisplayName()),
                        lx + font.width("Afinidad: "), y, eaColor); y += 12;
            }
        }
        if (cap.isDefeatedMeruem()) s(g, "§4✦ §cMeruem Vencido", lx, y, 0xFFFF4444);

        // ===== Columna derecha: estadísticas y HAZAÑAS (todo dinámico, se mueve con el juego) =====
        int ry = t + BODY_TOP;
        int mastered = 0;
        for (String id : cap.getLearnedHatsu()) {
            if (com.myhunterxh.hatsu.HatsuMastery.level(cap.getAbilityUsage(id)) >= 2) mastered++;
        }
        s(g, "Misiones: §f" + cap.getMissionsCompleted(), rx, ry, DIM); ry += 12;
        s(g, "Hatsu: §f" + cap.getLearnedHatsu().size() + " §7(dominados " + mastered + ")", rx, ry, DIM); ry += 12;
        s(g, "Aura máx: §b" + (int) cap.getMaxAura(), rx, ry, TEXT); ry += 12;
        s(g, "Jenny: §e" + formatJenny(cap.getJenny()), rx, ry, TEXT); ry += 14;

        // Hazañas: datos que suben con lo que haces (sustituyen a la vieja reputación estática).
        s(g, "§7── Hazañas ──", rx, ry, GOLD); ry += 12;
        s(g, "Mejor Ren: §b" + String.format("%.1fs", cap.getRenRecordTicks() / 20.0F), rx, ry, TEXT); ry += 12;
        s(g, "Sparring: §f" + cap.getSparWins() + " §7victorias", rx, ry, TEXT); ry += 12;
        s(g, "Coliseo: §f" + (cap.getArenaFloor() > 0 ? "piso " + cap.getArenaFloor() : "—"), rx, ry, TEXT); ry += 12;
        int achDone = cap.getCompletedAchievements().size();
        int achTotal = com.myhunterxh.nen.system.NenAchievements.values().length;
        s(g, "Logros: §f" + achDone + "§7/" + achTotal, rx, ry, TEXT); ry += 12;
        int frags = cap.getStarFragments();
        s(g, "Fragmentos: §e" + "★".repeat(frags) + "§8" + "☆".repeat(Math.max(0, 5 - frags))
                + " §7(" + frags + "/5)", rx, ry, TEXT); ry += 14;

        if (cap.hasMission()) {
            int mc = switch (cap.getMissionType()) {
                case "caza", "mafia_caza" -> 0xFFFFAA00;
                case "entrega" -> 0xFF55FFFF;
                default -> 0xFF55FF55;
            };
            String desc = Missions.describeActive(cap).getString();
            if (font.width(desc) > colW) desc = font.plainSubstrByWidth(desc, colW - 6) + "…";
            s(g, "Misión:", rx, ry, TEXT); ry += 10;
            s(g, desc, rx, ry, mc);
        } else {
            s(g, "§8Sin misión activa", rx, ry, DIM);
        }

        drawActions(g, mouseX, mouseY);
    }

    /**
     * Banda superior "3D": retrato del propio jugador (su skin, sigue al ratón) + orbe de aura del
     * color de su tipo de Nen + identidad (nombre, tipo, rango, aura). Se apoya en el fondo opaco de
     * {@link NenScreen}. Si el 3D falla, cae a un halo 2D del color del tipo (nunca crashea).
     */
    private void renderCardHero(GuiGraphics g, INenCapability cap, int l, int t, int mouseX, int mouseY) {
        int bandTop = t + 21, bandBot = t + BODY_TOP - 4;
        NenType type = cap.getNenType();
        int typeCol = 0xFF000000 | (type.getColor() & 0xFFFFFF);
        g.fill(l + 6, bandTop, l + W - 6, bandBot, 0xFF0E1120);
        g.fill(l + 6, bandBot - 1, l + W - 6, bandBot, typeCol);
        // Retrato 3D del jugador (sigue al ratón); escala contenida para caber en la banda. Reserva 2D si falla.
        int portraitX = l + 38, feetY = bandBot - 3;
        boolean ok = NenUI.playerModel(g, portraitX, feetY, 17, (float) mouseX, (float) mouseY);
        if (!ok) NenUI.glow(g, portraitX, (bandTop + bandBot) / 2, 14, type.getColor(), 90, 4);
        // Orbe de aura del tipo (nivel actual/máximo).
        int orbX = l + 74, orbY = (bandTop + bandBot) / 2;
        float ratio = cap.getMaxAura() > 0 ? Math.min(1f, cap.getCurrentAura() / cap.getMaxAura()) : 1f;
        NenUI.glow(g, orbX, orbY, 12, type.getColor(), 70, 3);
        NenUI.orbGauge(g, orbX, orbY, 9, ratio, NenUI.auraGradient(type), 0xFF14141F);
        // Identidad a la derecha del retrato (2 líneas para caber en la banda).
        int tx = l + 92, ty = bandTop + 5;
        String name = Minecraft.getInstance().player.getGameProfile().getName();
        int stars = Math.max(0, cap.getHunterRank().ordinal() - 2);
        g.drawString(this.font, Component.literal("§l" + name), tx, ty, GOLD, false); ty += 13;
        g.drawString(this.font, Component.literal(type.getDisplayName() + " · §6" + cap.getHunterRank().getDisplayName()
                + " §e" + "★".repeat(stars)), tx, ty, typeCol, false);
    }

    private void drawActions(GuiGraphics g, int mouseX, int mouseY) {
        for (Btn b : actions()) {
            boolean hover = mouseX >= b.x() && mouseX < b.x() + b.w() && mouseY >= b.y() && mouseY < b.y() + b.h();
            g.fill(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), hover ? CELL_SEL : CELL_BG);
            g.fill(b.x(), b.y(), b.x() + b.w(), b.y() + 1, hover ? GOLD : PANEL_BORDER);
            g.drawCenteredString(this.font, b.label(), b.x() + b.w() / 2, b.y() + 4, hover ? GOLD : TEXT);
        }
    }

    private static String formatJenny(int jenny) {
        if (jenny >= 1_000_000) return String.format("%.1fM", jenny / 1_000_000.0);
        if (jenny >= 1_000) return String.format("%.1fk", jenny / 1_000.0);
        return String.valueOf(jenny);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
