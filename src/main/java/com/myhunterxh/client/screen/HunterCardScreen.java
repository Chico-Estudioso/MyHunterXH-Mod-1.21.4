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
 * Tarjeta de Cazador: información completa del estado del jugador. Mismo estilo que el Árbol
 * de Hatsu: fondo opaco, panel sólido, dos columnas que caben sin scroll y TEXTO SIN SOMBRA
 * (la sombra a 1px sobre fondo oscuro es lo que daba el aspecto "borroso/doblado").
 */
public class HunterCardScreen extends Screen {

    private static final int W = 400;
    private static final int H = 248;

    private boolean showRol;
    private boolean showLogros;

    public HunterCardScreen() {
        super(Component.literal("Tarjeta de Cazador"));
    }

    /** Texto del cuerpo SIN sombra, exactamente igual que el Árbol de Hatsu (drawString ..., false). */
    private void s(GuiGraphics g, String text, int x, int y, int color) {
        g.drawString(this.font, text, x, y, color, false);
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = this.height / 2 - H / 2;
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

        if (showLogros || showRol) {
            int rowY = top + H - 46;
            if (showLogros && showRol) {
                addRenderableWidget(Button.builder(Component.literal("Logros de Nen"),
                        b -> com.myhunterxh.client.ClientScreenOpener.openAchievements())
                        .bounds(cx - 145, rowY, 140, 20).build());
                addRenderableWidget(Button.builder(
                        Component.translatable("role.myhunterxh.choose_button"),
                        b -> com.myhunterxh.client.ClientScreenOpener.openRoleSelect())
                        .bounds(cx + 5, rowY, 140, 20).build());
            } else if (showLogros) {
                addRenderableWidget(Button.builder(Component.literal("Logros de Nen"),
                        b -> com.myhunterxh.client.ClientScreenOpener.openAchievements())
                        .bounds(cx - 70, rowY, 140, 20).build());
            }
        }
        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(cx - 30, top + H - 22, 60, 18).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);

        Player player = Minecraft.getInstance().player;
        if (player == null) { super.render(g, mouseX, mouseY, partial); return; }

        int cx = this.width / 2;
        int left = cx - W / 2;
        int top  = this.height / 2 - H / 2;
        int right = left + W;

        // Panel dibujado EXACTAMENTE como el Árbol de Hatsu (g.fill sólido).
        g.fill(left - 1, top - 1, right + 1, top + H + 1, 0xFFB8860B);
        g.fill(left, top, right, top + H, 0xF20C0A12);
        g.fill(left, top, right, top + 19, 0xFF181020);
        g.fill(left, top + 19, right, top + 20, 0xFFFFD23C);
        g.drawCenteredString(font, "✦ TARJETA DE CAZADOR ✦", cx, top + 6, 0xFFFFD23C);

        INenCapability cap = player.getData(ModCapabilities.NEN);
        if (!cap.isNenUnlocked()) {
            g.drawCenteredString(font, "Sin licencia de Cazador", cx, top + H / 2 - 6, 0xFFFF5555);
            super.render(g, mouseX, mouseY, partial);
            return;
        }

        int nenColor = 0xFF000000 | cap.getNenType().getColor();
        int[] grad = NenUI.auraGradient(cap.getNenType());

        // Mini-orbe de tipo (cabecera).
        NenUI.disc(g, right - 22, top + 12, 8, NenUI.withAlpha(cap.getNenType().getColor(), 0xCC));
        NenUI.ring(g, right - 22, top + 12, 9, 1, NenUI.GOLD_DARK);

        int colW = W / 2 - 24;
        int lx = left + 14;
        int rx = left + W / 2 + 6;
        int divX = left + W / 2;
        g.fill(divX, top + 26, divX + 1, top + H - 50, NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x55));

        // ===== COLUMNA IZQUIERDA: identidad =====
        int y = top + 28;
        s(g, "Nombre: §e" + player.getGameProfile().getName(), lx, y, 0xFFFFFFFF); y += 12;

        String rankName = cap.getHunterRank().getDisplayName();
        int stars = Math.max(0, cap.getHunterRank().ordinal() - 2);
        String starStr = "★".repeat(stars) + "☆".repeat(Math.max(0, 3 - stars));
        s(g, "Rango: §6" + rankName + " §e" + starStr, lx, y, 0xFFFFFFFF); y += 12;

        com.myhunterxh.nen.HunterRole role = cap.getHunterRole();
        if (role != com.myhunterxh.nen.HunterRole.NONE) {
            int roleColor = 0xFF000000 | role.getColor();
            String roleName = net.minecraft.locale.Language.getInstance()
                    .getOrDefault(role.getTranslationKey(), role.getDisplayName());
            s(g, "Rol: ", lx, y, 0xFFFFFFFF);
            s(g, roleName + " §7(" + cap.getActiveRolePrestige() + ")", lx + font.width("Rol: "), y, roleColor);
            y += 12;
        }

        NenTier tier = NenTier.fromLevel(cap.getHunterLevel());
        String tierLabel = switch (tier) {
            case PRINCIPIANTE -> "Principiante";
            case AVANZADO     -> "Avanzado";
            case EXPERTO      -> "Experto";
            case ELITE        -> "§6Élite";
        };
        s(g, "Nivel: §b" + cap.getHunterLevel() + "§7/100 §f[" + tierLabel + "§f]", lx, y, 0xFFFFFFFF); y += 11;

        int xp = cap.getHunterXP();
        int lvl = cap.getHunterLevel();
        int xpForCurrent = lvl > 1 ? (lvl - 1) * (lvl - 1) * 4 : 0;
        int xpForNext    = lvl < 100 ? lvl * lvl * 4 : xp;
        int xpInLevel    = xp - xpForCurrent;
        int xpNeeded     = xpForNext - xpForCurrent;
        int filled = xpNeeded > 0 ? (int) ((float) xpInLevel / xpNeeded * colW) : colW;
        filled = Math.max(0, Math.min(colW, filled));
        s(g, "XP: §f" + xpInLevel + "§7/" + xpNeeded, lx, y, 0xFFAAAAAA); y += 10;
        g.fill(lx, y, lx + colW, y + 5, 0xFF1A1A33);
        g.fill(lx, y, lx + filled, y + 5, grad[1]); y += 9;

        int toNextRank = NenProgression.xpToNextRank(cap);
        if (toNextRank >= 0) {
            HunterRank next = HunterRank.values()[cap.getHunterRank().ordinal() + 1];
            s(g, "Sig. rango: §6" + next.getDisplayName() + " §7(+" + toNextRank + ")", lx, y, 0xFFAAAAAA);
        } else {
            s(g, "§6Rango máximo", lx, y, 0xFFAAAAAA);
        }
        y += 12;

        String nenName = net.minecraft.locale.Language.getInstance()
                .getOrDefault("nen.myhunterxh.type." + cap.getNenType().name().toLowerCase(),
                        cap.getNenType().getDisplayName());
        s(g, "Tipo: ", lx, y, 0xFFFFFFFF);
        s(g, nenName, lx + font.width("Tipo: "), y, nenColor); y += 12;

        if (cap.getNenType() == NenType.TRANSMUTER) {
            ElementAffinity ea = cap.getElementAffinity();
            if (ea != null && ea != ElementAffinity.NONE) {
                int eaColor = 0xFF000000 | ea.getColor();
                String eaLabel = net.minecraft.locale.Language.getInstance()
                        .getOrDefault(ea.getTranslationKey(), ea.getDisplayName());
                s(g, "Afinidad: ", lx, y, 0xFFFFFFFF);
                s(g, "⚡ " + eaLabel, lx + font.width("Afinidad: "), y, eaColor); y += 12;
            }
        }
        if (cap.isDefeatedMeruem()) s(g, "§4✦ §cMeruem Vencido", lx, y, 0xFFFF4444);

        // ===== COLUMNA DERECHA: estadísticas =====
        int ry = top + 28;
        s(g, "Misiones: §f" + cap.getMissionsCompleted(), rx, ry, 0xFFAAAAAA); ry += 12;
        s(g, "Hatsu: §f" + cap.getLearnedHatsu().size(), rx, ry, 0xFFAAAAAA); ry += 12;

        float auraPct = cap.getMaxAura() > 0 ? cap.getCurrentAura() / cap.getMaxAura() : 0f;
        s(g, "Aura máx: §b" + (int) cap.getMaxAura(), rx, ry, 0xFFFFFFFF);
        NenUI.orbGauge(g, rx + colW - 6, ry + 3, 5, auraPct, grad, 0xCC0C0C10);
        NenUI.ring(g, rx + colW - 6, ry + 3, 6, 1, NenUI.GOLD_DARK); ry += 13;

        s(g, "Jenny: §e" + formatJenny(cap.getJenny()), rx, ry, 0xFFFFFFFF); ry += 14;

        s(g, "§7── Reputación ──", rx, ry, 0xFF888888); ry += 12;
        drawRepBar(g, rx, ry, colW, "Asociación", cap.getReputationAssociation(), 200, 0xFF00AAFF); ry += 14;
        drawRepBar(g, rx, ry, colW, "Mafia", cap.getReputationMafia(), 200, 0xFFFF2222); ry += 14;
        drawRepBar(g, rx, ry, colW, "Hormigas", cap.getReputationAnts(), 200, 0xFF44FF44); ry += 16;

        int frags = cap.getStarFragments();
        String fragStr = "★".repeat(frags) + "☆".repeat(Math.max(0, 5 - frags));
        s(g, "Fragmentos: §e" + fragStr + " §7(" + frags + "/5)", rx, ry, 0xFFFFFFFF); ry += 14;

        if (cap.hasMission()) {
            int mColor = switch (cap.getMissionType()) {
                case "caza", "mafia_caza" -> 0xFFFFAA00;
                case "entrega" -> 0xFF55FFFF;
                default -> 0xFF55FF55;
            };
            String desc = Missions.describeActive(cap).getString();
            if (font.width(desc) > colW) desc = font.plainSubstrByWidth(desc, colW - 6) + "…";
            s(g, "Misión:", rx, ry, 0xFFFFFFFF); ry += 10;
            s(g, desc, rx, ry, mColor);
        } else {
            s(g, "§8Sin misión activa", rx, ry, 0xFF888888);
        }

        super.render(g, mouseX, mouseY, partial);
    }

    private static String formatJenny(int jenny) {
        if (jenny >= 1_000_000) return String.format("%.1fM", jenny / 1_000_000.0);
        if (jenny >= 1_000) return String.format("%.1fk", jenny / 1_000.0);
        return String.valueOf(jenny);
    }

    private void drawRepBar(GuiGraphics g, int x, int y, int barW, String label, int value, int max, int color) {
        s(g, label + ": §f" + value, x, y, 0xFFAAAAAA);
        int labelW = font.width(label + ": " + value);
        int bx = x + labelW + 6;
        int bw = barW - labelW - 6;
        if (bw > 10) {
            float ratio = Math.min(1.0f, Math.max(0.0f, (value + max) / (float) (max * 2)));
            int bf = (int) (bw * ratio);
            g.fill(bx, y + 2, bx + bw, y + 7, 0xFF1A1A1A);
            g.fill(bx, y + 2, bx + bf, y + 7, color);
            g.fill(bx + bw / 2, y + 1, bx + bw / 2 + 1, y + 8, 0xFF444444);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
