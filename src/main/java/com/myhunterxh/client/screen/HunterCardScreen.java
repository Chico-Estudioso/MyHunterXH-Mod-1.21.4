package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenTier;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.system.NenProgression;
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
    private static final int H = 384; // alto ideal del contenido; si no cabe en pantalla, hay scroll

    private int scroll;
    private int maxScroll;
    private boolean showRol;
    private boolean showLogros;

    /** Alto del panel ajustado a la ventana (deja un pequeño margen). */
    private int panelH() {
        return Math.min(this.height - 12, H);
    }

    private int panelTop() {
        return (this.height - panelH()) / 2;
    }

    /** Espacio reservado en el pie del panel para los botones que se muestren. */
    private int footerReserve() {
        return 26 + (showRol ? 22 : 0) + (showLogros ? 22 : 0);
    }

    public HunterCardScreen() {
        super(Component.literal("Tarjeta de Cazador"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        showRol = false;
        showLogros = false;

        Player player = Minecraft.getInstance().player;
        if (player != null) {
            INenCapability cap = player.getData(ModCapabilities.NEN);
            if (cap != null && cap.isNenUnlocked()) {
                showLogros = true;
                showRol = cap.getHunterRole() == com.myhunterxh.nen.HunterRole.NONE;
            }
        }

        // Botones anclados al PIE del panel (no al borde de la pantalla), apilados hacia arriba.
        int by = panelTop() + panelH() - 22;
        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(cx - 30, by, 60, 18).build());

        if (showRol) {
            by -= 22;
            addRenderableWidget(Button.builder(
                    Component.translatable("role.myhunterxh.choose_button"),
                    b -> com.myhunterxh.client.ClientScreenOpener.openRoleSelect())
                    .bounds(cx - 70, by, 140, 18).build());
        }
        if (showLogros) {
            by -= 22;
            addRenderableWidget(Button.builder(
                    Component.literal("Logros de Nen"),
                    b -> com.myhunterxh.client.ClientScreenOpener.openAchievements())
                    .bounds(cx - 70, by, 140, 18).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        NenUI.screenBackdrop(g, this.width, this.height);

        Player player = Minecraft.getInstance().player;
        if (player == null) { super.render(g, mouseX, mouseY, partial); return; }

        int cx = this.width / 2;
        int ph = panelH();
        int top = panelTop();
        int left  = cx - W / 2;
        int right = left + W;

        // Panel principal (opaco: evita que el desenfoque del mundo se cuele y emborrone la UI)
        NenUI.screenPanel(g, left, top, W, ph, NenUI.GOLD_DARK);

        // Cabecera dorada
        NenUI.headerBanner(g, left + 1, top + 1, W - 2, 20);
        g.drawCenteredString(font, "✦ TARJETA DE CAZADOR ✦", cx, top + 7, NenUI.GOLD);

        INenCapability cap = player.getData(ModCapabilities.NEN);
        if (!cap.isNenUnlocked()) {
            g.drawCenteredString(font, "Sin licencia de Cazador", cx, top + ph / 2 - 6, 0xFFFF5555);
            super.render(g, mouseX, mouseY, partial);
            return;
        }

        int nenColor = 0xFF000000 | cap.getNenType().getColor();
        int[] grad = NenUI.auraGradient(cap.getNenType());

        // Mini-orbe de tipo (decoración de cabecera; fuera del área con scroll)
        NenUI.disc(g, right - 22, top + 12, 9, nenColor & 0x99FFFFFF | 0x55000000);
        NenUI.disc(g, right - 22, top + 12, 8, NenUI.withAlpha(cap.getNenType().getColor(), 0xCC));
        NenUI.ring(g, right - 22, top + 12, 9, 1, NenUI.GOLD_DARK);

        // === CUERPO CON SCROLL (todo lo que sigue se recorta al viewport) ===
        int viewTop = top + 22;
        int viewBottom = top + ph - footerReserve();
        if (viewBottom < viewTop + 12) viewBottom = viewTop + 12;
        g.enableScissor(left + 1, viewTop, right - 1, viewBottom);
        int contentStart = viewTop + 4;
        int barW = W - 40;
        int y = contentStart - scroll;

        g.drawString(font, "Nombre: §e" + player.getGameProfile().getName(), left + 12, y, 0xFFFFFFFF, true);
        y += 12;

        String rankName = cap.getHunterRank().getDisplayName();
        int stars = Math.max(0, cap.getHunterRank().ordinal() - 2);
        String starStr = "★".repeat(stars) + "☆".repeat(Math.max(0, 3 - stars));
        g.drawString(font, "Rango: §6" + rankName + " §e" + starStr, left + 12, y, 0xFFFFFFFF, true);
        y += 12;

        // Rol y marcador de prestigio propio del rol (en lugar de estrellas).
        com.myhunterxh.nen.HunterRole role = cap.getHunterRole();
        if (role != com.myhunterxh.nen.HunterRole.NONE) {
            int roleColor = 0xFF000000 | role.getColor();
            String roleName = net.minecraft.locale.Language.getInstance()
                    .getOrDefault(role.getTranslationKey(), role.getDisplayName());
            int prestige = cap.getActiveRolePrestige();
            g.drawString(font, "Rol: ", left + 12, y, 0xFFFFFFFF, true);
            g.drawString(font, roleName + " " + role.getPrestigeIcon().repeat(Math.min(prestige, 10))
                            + " §7(" + prestige + ")",
                    left + 12 + font.width("Rol: "), y, roleColor, true);
            y += 12;
        }

        NenTier tier = NenTier.fromLevel(cap.getHunterLevel());
        String tierLabel = switch (tier) {
            case PRINCIPIANTE -> "Principiante";
            case AVANZADO     -> "Avanzado";
            case EXPERTO      -> "Experto";
            case ELITE        -> "§6Élite";
        };
        g.drawString(font, "Nivel: §b" + cap.getHunterLevel() + " §7/ §b100  §f[" + tierLabel + "§f]",
                left + 12, y, 0xFFFFFFFF, true);
        y += 10;

        // Barra de XP con gradiente
        int xp = cap.getHunterXP();
        int lvl = cap.getHunterLevel();
        int xpForCurrent = lvl > 1 ? (lvl - 1) * (lvl - 1) * 4 : 0;
        int xpForNext    = lvl < 100 ? lvl * lvl * 4 : xp;
        int xpInLevel    = xp - xpForCurrent;
        int xpNeeded     = xpForNext - xpForCurrent;
        int filled = xpNeeded > 0 ? (int) ((float) xpInLevel / xpNeeded * barW) : barW;
        filled = Math.max(0, Math.min(barW, filled));
        g.drawString(font, "XP: §f" + xp + " §7(" + xpInLevel + "/" + xpNeeded + ")", left + 12, y, 0xFFAAAAAA);
        y += 10;
        g.fill(left + 20, y, left + 20 + barW, y + 5, 0xFF1A1A33);
        g.fillGradient(left + 20, y, left + 20 + filled, y + 5, grad[0], grad[1]);
        g.fill(left + 20, y, left + 21, y + 5, NenUI.GOLD_DARK); // end cap
        y += 9;

        // Requisito del siguiente rango de estrellas (progresion clara)
        int toNextRank = NenProgression.xpToNextRank(cap);
        if (toNextRank >= 0) {
            HunterRank next = HunterRank.values()[cap.getHunterRank().ordinal() + 1];
            g.drawString(font, "Siguiente rango: §6" + next.getDisplayName()
                    + " §7(faltan §e" + toNextRank + "§7 XP)", left + 12, y, 0xFFAAAAAA);
        } else {
            g.drawString(font, "§6Rango máximo alcanzado", left + 12, y, 0xFFAAAAAA);
        }
        y += 11;

        // Tipo de Nen
        String nenName = net.minecraft.locale.Language.getInstance()
                .getOrDefault("nen.myhunterxh.type." + cap.getNenType().name().toLowerCase(),
                        cap.getNenType().getDisplayName());
        g.drawString(font, "Tipo de Nen: ", left + 12, y, 0xFFFFFFFF, true);
        g.drawString(font, nenName, left + 12 + font.width("Tipo de Nen: "), y, nenColor, true);
        y += 12;

        // Afinidad elemental (solo Transmutadores)
        if (cap.getNenType() == NenType.TRANSMUTER) {
            ElementAffinity ea = cap.getElementAffinity();
            if (ea != null && ea != ElementAffinity.NONE) {
                int eaColor = 0xFF000000 | ea.getColor();
                String eaLabel = net.minecraft.locale.Language.getInstance()
                        .getOrDefault(ea.getTranslationKey(), ea.getDisplayName());
                g.drawString(font, "Afinidad: ", left + 12, y, 0xFFFFFFFF, true);
                g.drawString(font, "⚡ " + eaLabel, left + 12 + font.width("Afinidad: "), y, eaColor, true);
                y += 12;
            }
        }
        y += 2;

        // === ESTADÍSTICAS (separador) ===
        g.fill(left + 10, y, right - 10, y + 1, NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x66));
        y += 6;

        int col2 = left + W / 2 + 10;
        g.drawString(font, "Misiones: §f" + cap.getMissionsCompleted(), left + 12, y, 0xFFAAAAAA);
        g.drawString(font, "Hatsu: §f" + cap.getLearnedHatsu().size(), col2, y, 0xFFAAAAAA);
        y += 12;

        // Aura máx con mini orbe gauge
        float auraPct = cap.getMaxAura() > 0 ? cap.getCurrentAura() / cap.getMaxAura() : 0f;
        g.drawString(font, "Aura máx: §b" + (int) cap.getMaxAura(), left + 12, y, 0xFFFFFFFF);
        NenUI.orbGauge(g, col2 + 6, y + 3, 5, auraPct, grad, 0xCC0C0C10);
        NenUI.ring(g, col2 + 6, y + 3, 6, 1, NenUI.GOLD_DARK);
        if (cap.isDefeatedMeruem()) {
            g.drawString(font, "§4✦ §cMeruem Vencido", col2 + 16, y, 0xFFFF4444);
        }
        y += 14;

        // Jenny
        g.fill(left + 10, y - 2, right - 10, y - 1, NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x44));
        y += 3;
        g.drawString(font, "Jenny: §e" + formatJenny(cap.getJenny()) + " jenny", left + 12, y, 0xFFFFFFFF);
        y += 14;

        // === REPUTACIÓN ===
        g.fill(left + 10, y, right - 10, y + 1, NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x66));
        y += 6;
        g.drawString(font, "── Reputación ──", left + 12, y, 0xFF888888);
        y += 11;
        drawRepBar(g, left + 12, y, barW - 20, "Asociación", cap.getReputationAssociation(), 200, 0xFF00AAFF);
        y += 16;
        drawRepBar(g, left + 12, y, barW - 20, "Mafia", cap.getReputationMafia(), 200, 0xFFFF2222);
        y += 16;
        drawRepBar(g, left + 12, y, barW - 20, "Hormigas", cap.getReputationAnts(), 200, 0xFF44FF44);
        y += 18;

        // === FRAGMENTOS ===
        g.fill(left + 10, y, right - 10, y + 1, NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x66));
        y += 6;
        int frags = cap.getStarFragments();
        String fragStr = "★".repeat(frags) + "☆".repeat(Math.max(0, 5 - frags));
        g.drawString(font, "Fragmentos: §e" + fragStr + " §7(" + frags + "/5)", left + 12, y, 0xFFFFFFFF);
        y += 14;

        // === MISIÓN ACTIVA ===
        g.fill(left + 10, y, right - 10, y + 1, NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x66));
        y += 6;
        if (cap.hasMission()) {
            int mColor = switch (cap.getMissionType()) {
                case "caza", "mafia_caza" -> 0xFFFFAA00;
                case "entrega" -> 0xFF55FFFF;
                default -> 0xFF55FF55;
            };
            g.drawString(font, "Misión activa:", left + 12, y, 0xFFFFFFFF);
            y += 10;
            String desc = Missions.describeActive(cap).getString();
            if (font.width(desc) > W - 30) {
                desc = font.plainSubstrByWidth(desc, W - 30) + "…";
            }
            g.drawString(font, desc, left + 18, y, mColor);
            if (!"exploracion".equals(cap.getMissionType())) {
                y += 10;
                g.drawString(font, "Progreso: §f" + cap.getMissionProgress() + "/" + cap.getMissionRequired(),
                        left + 18, y, 0xFFAAAAAA);
            }
        } else {
            g.drawString(font, "Sin misión activa", left + 12, y, 0xFF888888);
        }
        y += 14;

        // === ENTRENAMIENTO DE NEN (Fase 8) ===
        g.fill(left + 10, y, right - 10, y + 1, NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x66));
        y += 6;
        g.drawString(font, "── Entrenamiento de Nen ──", left + 12, y, 0xFF888888);
        y += 11;
        // Presupuesto de XP por daño de Nen (se gasta al golpear, se rellena solo).
        int xpCap = com.myhunterxh.nen.system.NenXp.damageBudgetCap();
        int xpAvail = com.myhunterxh.nen.system.NenXp.availableDamageBudget(cap);
        g.drawString(font, "XP por daño: §f" + xpAvail + " §7/ " + xpCap, left + 12, y, 0xFFAAAAAA);
        y += 10;
        int xpFill = xpCap > 0 ? (int) ((float) xpAvail / xpCap * barW) : barW;
        xpFill = Math.max(0, Math.min(barW, xpFill));
        g.fill(left + 20, y, left + 20 + barW, y + 5, 0xFF1A1A33);
        g.fillGradient(left + 20, y, left + 20 + xpFill, y + 5, grad[0], grad[1]);
        y += 9;
        // Estado del XP por mantener técnicas de aura (Ren/Ken/En).
        boolean sustaining = com.myhunterxh.nen.system.NenXp.isSustaining(cap);
        g.drawString(font, "Mantener (Ren/Ken/En): "
                + (sustaining ? "§aganando XP" : "§7inactivo"), left + 12, y, 0xFFAAAAAA);
        y += 13;

        // === ACCIONES RECOMENDADAS (cómo subir de nivel/rango) ===
        g.fill(left + 10, y, right - 10, y + 1, NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x66));
        y += 6;
        g.drawString(font, "── Para progresar ──", left + 12, y, 0xFF888888);
        y += 11;
        net.minecraft.locale.Language lang = net.minecraft.locale.Language.getInstance();
        for (String key : com.myhunterxh.nen.RankRequirements.recommendedActionKeys(cap.getHunterRank())) {
            g.drawString(font, "§7• §f" + lang.getOrDefault(key, key), left + 16, y, 0xFFCCCCCC);
            y += 10;
        }

        g.disableScissor();

        // Recalcula el alcance del scroll a partir de lo realmente dibujado este frame.
        int contentH = (y + scroll) - contentStart;
        maxScroll = Math.max(0, contentH - (viewBottom - contentStart));
        if (scroll > maxScroll) scroll = maxScroll;
        if (scroll < 0) scroll = 0;

        // Barra de scroll (solo si el contenido desborda el viewport).
        if (maxScroll > 0) {
            int trackX = right - 4;
            int trackH = viewBottom - viewTop;
            g.fill(trackX, viewTop, trackX + 2, viewTop + trackH, 0x40FFFFFF);
            int thumbH = Math.max(12, trackH * trackH / (trackH + maxScroll));
            int thumbY = viewTop + (trackH - thumbH) * scroll / maxScroll;
            g.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, NenUI.GOLD);
        }

        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (dy * 16)));
        return true;
    }

    private static String formatJenny(int jenny) {
        if (jenny >= 1_000_000) return String.format("%.1fM", jenny / 1_000_000.0);
        if (jenny >= 1_000) return String.format("%.1fk", jenny / 1_000.0);
        return String.valueOf(jenny);
    }

    private void drawRepBar(GuiGraphics g, int x, int y, int barW, String label, int value, int max, int color) {
        g.drawString(font, label + ": §f" + value, x, y, 0xFFAAAAAA);
        int labelW = font.width(label + ": " + value);
        int bx = x + labelW + 6;
        int bw = barW - labelW - 6;
        if (bw > 10) {
            float ratio = Math.min(1.0f, Math.max(0.0f, (value + max) / (float)(max * 2)));
            int bf = (int)(bw * ratio);
            g.fill(bx, y + 2, bx + bw, y + 7, 0xFF1A1A1A);
            g.fill(bx, y + 2, bx + bf, y + 7, color);
            g.fill(bx + bw / 2, y + 1, bx + bw / 2 + 1, y + 8, 0xFF444444);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
