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
 * Pantalla de Logros de Nen (Capa D): lista cada logro con su estado y, si esta pendiente,
 * una barra de progreso hacia el umbral. Lee la capability del cliente (sincronizada).
 * Se abre desde la Tarjeta de Cazador.
 *
 * <p>El panel se ajusta a la altura de la ventana y el listado hace scroll con la rueda,
 * de modo que el texto nunca se sale ni se solapa con el boton de cerrar, sea cual sea la
 * escala de GUI.</p>
 */
public class AchievementsScreen extends Screen {

    private static final int W = 300;
    private static final int ROW_H = 26;

    private int scroll;
    private int maxScroll;

    public AchievementsScreen() {
        super(Component.literal("Logros de Nen"));
    }

    private int rows() {
        return NenAchievements.values().length;
    }

    /** Alto del panel: el ideal (cabecera + filas + pie) recortado a lo que cabe en pantalla. */
    private int panelH() {
        int full = 30 + rows() * ROW_H + 8 + 24;
        return Math.min(this.height - 16, full);
    }

    private int panelTop() {
        return (this.height - panelH()) / 2;
    }

    @Override
    protected void init() {
        int top = panelTop();
        int ph = panelH();
        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(this.width / 2 - 35, top + ph - 20, 70, 18).build());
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
        int top = panelTop();
        int left = cx - W / 2;
        int right = left + W;

        NenUI.screenPanel(g, left, top, W, ph, NenUI.GOLD_DARK);
        NenUI.headerBanner(g, left, top, W, 22);

        int done = cap == null ? 0 : cap.getCompletedAchievements().size();
        String title = "Logros de Nen   " + done + "/" + rows();
        g.drawString(this.font, title, cx - this.font.width(title) / 2, top + 7, NenUI.GOLD, true);

        // Viewport con scroll (entre la cabecera y el boton de cerrar).
        int viewTop = top + 28;
        int viewBottom = top + ph - 26;
        if (viewBottom < viewTop + 12) viewBottom = viewTop + 12;

        maxScroll = Math.max(0, rows() * ROW_H - (viewBottom - viewTop));
        scroll = Math.max(0, Math.min(maxScroll, scroll));

        g.enableScissor(left + 1, viewTop, right - 1, viewBottom);
        int y = viewTop - scroll;
        for (NenAchievements a : NenAchievements.values()) {
            boolean completed = cap != null && cap.isAchievementCompleted(a.id);
            int rowX = left + 10;
            int rowW = W - 20;

            if (completed) {
                g.drawString(this.font, "✦", rowX, y, NenUI.GOLD, true);
            }
            g.drawString(this.font, a.title, rowX + 12, y, completed ? NenUI.GOLD : 0xFFE8E8F0, true);
            String xp = "+" + a.xpReward + " XP";
            g.drawString(this.font, xp, rowX + rowW - this.font.width(xp), y, 0xFF9AA0FF, true);

            g.drawString(this.font, a.description, rowX + 12, y + 10, 0xFF9090A0, true);

            if (completed) {
                String c = "Completado";
                g.drawString(this.font, c, rowX + rowW - this.font.width(c), y + 10, 0xFF66CC66, true);
            } else if (cap != null) {
                int p = a.progress(cap);
                float frac = a.threshold > 0 ? Math.min(1f, p / (float) a.threshold) : 0f;
                String pr = a.format(p) + "/" + a.format(a.threshold);
                int prW = this.font.width(pr);
                int barX = rowX + 12;
                int barY = y + 20;
                int barW = rowW - 12 - prW - 6;
                g.fill(barX, barY, barX + barW, barY + 2, 0xFF2A2A33);
                g.fill(barX, barY, barX + (int) (barW * frac), barY + 2, NenUI.GOLD);
                g.drawString(this.font, pr, barX + barW + 6, y + 16, 0xFF9090A0, true);
            }
            y += ROW_H;
        }
        g.disableScissor();

        // Barra de scroll (solo si hay desbordamiento).
        if (maxScroll > 0) {
            int trackX = right - 5;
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
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (dy * ROW_H)));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
