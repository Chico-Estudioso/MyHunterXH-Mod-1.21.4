package com.myhunterxh.client.screen;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Tarjeta de Cazador: pantalla de información completa del estado del jugador.
 * Se abre al hacer clic derecho con la Tarjeta de Cazador en mano.
 */
public class HunterCardScreen extends Screen {

    private static final int W = 280;
    private static final int H = 290;

    private static final int COLOR_BG      = 0xEE0D0D1A;
    private static final int COLOR_GOLD    = 0xFFFFD700;
    private static final int COLOR_WHITE   = 0xFFFFFFFF;
    private static final int COLOR_GRAY    = 0xFFAAAAAA;
    private static final int COLOR_GREEN   = 0xFF55FF55;
    private static final int COLOR_RED     = 0xFFFF5555;
    private static final int COLOR_CYAN    = 0xFF55FFFF;

    public HunterCardScreen() {
        super(Component.literal("Tarjeta de Cazador"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int bottom = this.height / 2 + H / 2;
        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(cx - 30, bottom - 22, 60, 18).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g, mouseX, mouseY, partial);

        Player player = Minecraft.getInstance().player;
        if (player == null) { super.render(g, mouseX, mouseY, partial); return; }

        int cx = this.width / 2;
        int cy = this.height / 2;
        int left   = cx - W / 2;
        int top    = cy - H / 2;
        int right  = left + W;
        int bottom = top + H;

        // Fondo + bordes dorados
        g.fill(left, top, right, bottom, COLOR_BG);
        g.fill(left, top, right, top + 2, COLOR_GOLD);
        g.fill(left, bottom - 2, right, bottom, COLOR_GOLD);
        g.fill(left, top, left + 2, bottom, COLOR_GOLD);
        g.fill(right - 2, top, right, bottom, COLOR_GOLD);

        // Esquinas decorativas
        g.fill(left + 2, top + 2, left + 8, top + 3, COLOR_GOLD);
        g.fill(left + 2, top + 2, left + 3, top + 8, COLOR_GOLD);
        g.fill(right - 8, top + 2, right - 2, top + 3, COLOR_GOLD);
        g.fill(right - 3, top + 2, right - 2, top + 8, COLOR_GOLD);

        // Título
        g.drawCenteredString(font, "✦ TARJETA DE CAZADOR ✦", cx, top + 8, COLOR_GOLD);
        g.fill(left + 10, top + 20, right - 10, top + 21, 0x66FFD700);

        INenCapability cap = player.getData(ModCapabilities.NEN);
        if (!cap.isNenUnlocked()) {
            g.drawCenteredString(font, "§cSin licencia de Cazador", cx, cy - 6, COLOR_RED);
            super.render(g, mouseX, mouseY, partial);
            return;
        }

        int barW = W - 40;
        int y = top + 28;

        // === IDENTIDAD ===
        g.drawString(font, "§fNombre: §e" + player.getGameProfile().getName(), left + 12, y, COLOR_WHITE);
        y += 12;

        String rankName = cap.getHunterRank().getDisplayName();
        int stars = Math.max(0, cap.getHunterRank().ordinal() - 2);
        String starStr = "★".repeat(stars) + "☆".repeat(Math.max(0, 3 - stars));
        g.drawString(font, "§fRango: §6" + rankName + " §e" + starStr, left + 12, y, COLOR_WHITE);
        y += 12;

        g.drawString(font, "§fNivel: §b" + cap.getHunterLevel() + " §7/ §b100", left + 12, y, COLOR_WHITE);
        y += 10;

        // Barra de XP
        int xp = cap.getHunterXP();
        int lvl = cap.getHunterLevel();
        int xpForCurrent = lvl > 1 ? (lvl - 1) * (lvl - 1) * 4 : 0;
        int xpForNext    = lvl < 100 ? lvl * lvl * 4 : xp;
        int xpInLevel    = xp - xpForCurrent;
        int xpNeeded     = xpForNext - xpForCurrent;
        int filled = xpNeeded > 0 ? (int) ((float) xpInLevel / xpNeeded * barW) : barW;
        filled = Math.max(0, Math.min(barW, filled));

        g.drawString(font, "§7XP: §f" + xp + " §7(" + xpInLevel + "/" + xpNeeded + ")", left + 12, y, COLOR_GRAY);
        y += 10;
        g.fill(left + 20, y, left + 20 + barW, y + 5, 0xFF333355);
        g.fill(left + 20, y, left + 20 + filled, y + 5, 0xFF4444FF);
        y += 10;

        // Tipo de Nen
        int nenColor = 0xFF000000 | cap.getNenType().getColor();
        String nenName = net.minecraft.locale.Language.getInstance()
                .getOrDefault("nen.myhunterxh.type." + cap.getNenType().name().toLowerCase(),
                        cap.getNenType().getDisplayName());
        g.drawString(font, "§fTipo de Nen: ", left + 12, y, COLOR_WHITE);
        g.drawString(font, nenName, left + 12 + font.width("Tipo de Nen: "), y, nenColor);
        y += 12;

        // === ESTADÍSTICAS RÁPIDAS (2 columnas) ===
        g.fill(left + 10, y, right - 10, y + 1, 0x44FFD700);
        y += 6;

        int col2 = left + W / 2 + 10;
        g.drawString(font, "§7Misiones: §f" + cap.getMissionsCompleted(), left + 12, y, COLOR_GRAY);
        g.drawString(font, "§7Hatsu: §f" + cap.getLearnedHatsu().size(), col2, y, COLOR_GRAY);
        y += 12;

        g.drawString(font, "§fAura máx: §b" + (int) cap.getMaxAura(), left + 12, y, COLOR_WHITE);
        // Mostrar insignia Meruem si aplica
        if (cap.isDefeatedMeruem()) {
            g.drawString(font, "§4✦ §cVencedor de Meruem", col2, y, 0xFFFF4444);
        }
        y += 14;

        // === JENNY ===
        g.drawString(font, "§fJenny: §e" + formatJenny(cap.getJenny()) + " jenny", left + 12, y, COLOR_WHITE);
        y += 14;

        // === REPUTACIÓN ===
        g.fill(left + 10, y, right - 10, y + 1, 0x44FFD700);
        y += 6;
        g.drawString(font, "§7── Reputación ──", left + 12, y, COLOR_GRAY);
        y += 11;

        drawRepBar(g, left + 12, y, barW - 20, "Asociación", cap.getReputationAssociation(), 200, 0xFF00AAFF);
        y += 16;
        drawRepBar(g, left + 12, y, barW - 20, "Mafia", cap.getReputationMafia(), 200, 0xFFFF2222);
        y += 16;
        drawRepBar(g, left + 12, y, barW - 20, "Hormigas", cap.getReputationAnts(), 200, 0xFF44FF44);
        y += 18;

        // === FRAGMENTOS DE ESTRELLA ===
        g.fill(left + 10, y, right - 10, y + 1, 0x44FFD700);
        y += 6;
        int frags = cap.getStarFragments();
        String fragStr = "★".repeat(frags) + "☆".repeat(Math.max(0, 5 - frags));
        g.drawString(font, "§fFragmentos: §e" + fragStr + " §7(" + frags + "/5)", left + 12, y, COLOR_WHITE);
        y += 14;

        // === MISIÓN ACTIVA ===
        g.fill(left + 10, y, right - 10, y + 1, 0x44FFD700);
        y += 6;
        if (cap.hasMission()) {
            int mColor = switch (cap.getMissionType()) {
                case "caza", "mafia_caza" -> 0xFFFFAA00;
                case "entrega" -> COLOR_CYAN;
                default -> COLOR_GREEN;
            };
            g.drawString(font, "§fMisión activa:", left + 12, y, COLOR_WHITE);
            y += 10;
            // Truncate long mission description to fit panel
            String desc = Missions.describeActive(cap);
            if (font.width(desc) > W - 30) {
                desc = font.plainSubstrByWidth(desc, W - 30) + "…";
            }
            g.drawString(font, desc, left + 18, y, mColor);
            if (!"exploracion".equals(cap.getMissionType())) {
                y += 10;
                g.drawString(font, "§7Progreso: §f" + cap.getMissionProgress() + "/" + cap.getMissionRequired(),
                        left + 18, y, COLOR_GRAY);
            }
        } else {
            g.drawString(font, "§7Sin misión activa", left + 12, y, COLOR_GRAY);
        }

        super.render(g, mouseX, mouseY, partial);
    }

    private static String formatJenny(int jenny) {
        if (jenny >= 1_000_000) return String.format("%.1fM", jenny / 1_000_000.0);
        if (jenny >= 1_000) return String.format("%.1fk", jenny / 1_000.0);
        return String.valueOf(jenny);
    }

    private void drawRepBar(GuiGraphics g, int x, int y, int barW, String label, int value, int max, int color) {
        g.drawString(font, "§7" + label + ": §f" + value, x, y, COLOR_GRAY);
        int labelW = font.width(label + ": " + value);
        int bx = x + labelW + 6;
        int bw = barW - labelW - 6;
        if (bw > 10) {
            // Centrar en rango [-max, max] → 0 en mitad
            int absMax = max;
            float ratio = Math.min(1.0f, Math.max(0.0f, (value + absMax) / (float)(absMax * 2)));
            int bf = (int)(bw * ratio);
            g.fill(bx, y + 2, bx + bw, y + 7, 0xFF333333);
            g.fill(bx, y + 2, bx + bf, y + 7, color);
            // Marca del cero
            g.fill(bx + bw / 2, y + 1, bx + bw / 2 + 1, y + 8, 0xFF666666);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
