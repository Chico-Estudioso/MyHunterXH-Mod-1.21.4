package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.NenAchievements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Pantalla de Logros de Nen: lista cada logro con su estado y, si está pendiente, una barra
 * de progreso hacia el umbral. Lee la capability del cliente (sincronizada).
 *
 * <p>Mismo patrón que la pantalla de elección de rol (nítida): panel fijo opaco, sin scroll
 * ni recorte; los logros se reparten en DOS COLUMNAS para que quepan todos a la vez.</p>
 */
public class AchievementsScreen extends Screen {

    private static final int W = 440;
    private static final int ROW_H = 28;

    public AchievementsScreen() {
        super(Component.literal("Logros de Nen"));
    }

    private int rowsPerColumn() {
        return (NenAchievements.values().length + 1) / 2;
    }

    private int panelH() {
        return 30 + rowsPerColumn() * ROW_H + 28;
    }

    @Override
    protected void init() {
        int top = this.height / 2 - panelH() / 2;
        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(this.width / 2 - 35, top + panelH() - 22, 70, 18).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        NenUI.screenBackdrop(g, this.width, this.height);

        Player player = Minecraft.getInstance().player;
        if (player == null) {
            super.render(g, mouseX, mouseY, partial);
            return;
        }
        INenCapability cap = player.getData(ModCapabilities.NEN);

        int cx = this.width / 2;
        int ph = panelH();
        int top = this.height / 2 - ph / 2;
        int left = cx - W / 2;

        NenUI.screenPanel(g, left, top, W, ph, NenUI.GOLD_DARK);
        NenUI.headerBanner(g, left + 1, top + 1, W - 2, 20);

        int done = cap == null ? 0 : cap.getCompletedAchievements().size();
        g.drawCenteredString(this.font, "✦ Logros de Nen  " + done + "/" + NenAchievements.values().length + " ✦",
                cx, top + 7, NenUI.GOLD);

        int colW = (W - 30) / 2;
        int perCol = rowsPerColumn();
        NenAchievements[] all = NenAchievements.values();
        for (int i = 0; i < all.length; i++) {
            int col = i / perCol;
            int row = i % perCol;
            int x = left + 12 + col * (colW + 6);
            int y = top + 30 + row * ROW_H;
            drawAchievement(g, all[i], cap, x, y, colW);
        }

        super.render(g, mouseX, mouseY, partial);
    }

    private void drawAchievement(GuiGraphics g, NenAchievements a, INenCapability cap, int x, int y, int colW) {
        boolean completed = cap != null && cap.isAchievementCompleted(a.id);

        if (completed) {
            g.drawString(this.font, "✦", x, y, NenUI.GOLD, true);
        }
        g.drawString(this.font, a.title, x + 12, y, completed ? NenUI.GOLD : 0xFFE8E8F0, true);
        String xp = "+" + a.xpReward + " XP";
        g.drawString(this.font, xp, x + colW - this.font.width(xp), y, 0xFF9AA0FF, true);

        g.drawString(this.font, a.description, x + 12, y + 10, 0xFF9090A0, true);

        if (completed) {
            String c = "Completado";
            g.drawString(this.font, c, x + colW - this.font.width(c), y + 10, 0xFF66CC66, true);
        } else if (cap != null) {
            int p = a.progress(cap);
            float frac = a.threshold > 0 ? Math.min(1f, p / (float) a.threshold) : 0f;
            String pr = a.format(p) + "/" + a.format(a.threshold);
            int prW = this.font.width(pr);
            int barX = x + 12;
            int barY = y + 21;
            int barW = colW - 12 - prW - 6;
            g.fill(barX, barY, barX + barW, barY + 2, 0xFF2A2A33);
            g.fill(barX, barY, barX + (int) (barW * frac), barY + 2, NenUI.GOLD);
            g.drawString(this.font, pr, barX + barW + 6, y + 17, 0xFF9090A0, true);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
