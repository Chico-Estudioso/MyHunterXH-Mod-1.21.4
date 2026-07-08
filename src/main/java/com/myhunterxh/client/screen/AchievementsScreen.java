package com.myhunterxh.client.screen;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.NenAchievements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Logros de Nen. Construido a partir de {@link HatsuTreeScreen} (misma técnica de dibujo:
 * {@code renderBackground} + panel con {@code g.fill} + texto sin sombra + clic por zona con
 * {@code mouseClicked}, SIN widgets {@code Button}). Los logros se reparten en dos columnas.
 */
public class AchievementsScreen extends NenScreen {

    private static final int W = 440;
    private static final int ROW_H = 28;

    private static final int PANEL_BG = 0xF20C0A12;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int HEADER_BG = 0xFF181020;
    private static final int CELL_BG = 0xFF181423;
    private static final int CELL_SEL = 0xFF332811;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCED0DE;
    private static final int DIM = 0xFF6E6E80;

    public AchievementsScreen() {
        super(Component.literal("Logros de Nen"));
    }

    private int rowsPerColumn() { return (NenAchievements.values().length + 1) / 2; }
    private int panelH() { return 30 + rowsPerColumn() * ROW_H + 26; }
    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - panelH()) / 2; }

    private void s(GuiGraphics g, String text, int x, int y, int color) {
        g.drawString(this.font, text, x, y, color, false);
    }

    private int closeX() { return left() + W / 2 - 35; }
    private int closeY() { return top() + panelH() - 20; }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= closeX() && mx < closeX() + 70 && my >= closeY() && my < closeY() + 16) {
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);

        Player player = Minecraft.getInstance().player;
        INenCapability cap = player == null ? null : player.getData(ModCapabilities.NEN);

        int ph = panelH();
        int l = left(), t = top(), r = l + W;

        g.fill(l - 1, t - 1, r + 1, t + ph + 1, PANEL_BORDER);
        g.fill(l, t, r, t + ph, PANEL_BG);
        g.fill(l, t, r, t + 19, HEADER_BG);
        g.fill(l, t + 19, r, t + 20, GOLD);

        int done = cap == null ? 0 : cap.getCompletedAchievements().size();
        g.drawCenteredString(this.font, "✦ Logros de Nen  " + done + "/" + NenAchievements.values().length + " ✦",
                l + W / 2, t + 6, GOLD);

        int colW = (W - 30) / 2;
        int perCol = rowsPerColumn();
        NenAchievements[] all = NenAchievements.values();
        for (int i = 0; i < all.length; i++) {
            int col = i / perCol, row = i % perCol;
            int x = l + 12 + col * (colW + 6);
            int y = t + 26 + row * ROW_H;
            drawAchievement(g, all[i], cap, x, y, colW);
        }

        // Botón "Cerrar" dibujado (zona clicable).
        boolean hover = mouseX >= closeX() && mouseX < closeX() + 70 && mouseY >= closeY() && mouseY < closeY() + 16;
        g.fill(closeX(), closeY(), closeX() + 70, closeY() + 16, hover ? CELL_SEL : CELL_BG);
        g.fill(closeX(), closeY(), closeX() + 70, closeY() + 1, hover ? GOLD : PANEL_BORDER);
        g.drawCenteredString(this.font, "Cerrar", closeX() + 35, closeY() + 4, hover ? GOLD : TEXT);
    }

    private void drawAchievement(GuiGraphics g, NenAchievements a, INenCapability cap, int x, int y, int colW) {
        boolean completed = cap != null && cap.isAchievementCompleted(a.id);
        if (completed) s(g, "✦", x, y, GOLD);
        s(g, a.title, x + 12, y, completed ? GOLD : TEXT);
        String xp = "+" + a.xpReward + " XP";
        s(g, xp, x + colW - this.font.width(xp), y, 0xFF9AA0FF);
        s(g, a.description, x + 12, y + 10, DIM);

        if (completed) {
            String c = "Completado";
            s(g, c, x + colW - this.font.width(c), y + 10, 0xFF66CC66);
        } else if (cap != null) {
            int p = a.progress(cap);
            float frac = a.threshold > 0 ? Math.min(1f, p / (float) a.threshold) : 0f;
            String pr = a.format(p) + "/" + a.format(a.threshold);
            int prW = this.font.width(pr);
            int barX = x + 12, barY = y + 21, barW = colW - 12 - prW - 6;
            g.fill(barX, barY, barX + barW, barY + 2, 0xFF2A2A33);
            g.fill(barX, barY, barX + (int) (barW * frac), barY + 2, GOLD);
            s(g, pr, barX + barW + 6, y + 17, DIM);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
