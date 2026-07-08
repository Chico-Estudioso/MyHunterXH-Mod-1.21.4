package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.SelectShuAppPacket;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Selección de <b>aplicaciones de Shu</b> (周). Accesible desde el loadout de Hatsu (enlace "Shu »").
 *
 * <p>Se organiza por categoría de ítem (pico, espada, hacha…). En cada categoría eliges UNA
 * aplicación; cambiarla tiene un cooldown grande ({@link SelectShuAppPacket#CHANGE_COOLDOWN_TICKS}).
 * La app equipada se marca con ✔; las aún no implementadas se muestran en gris ("próximamente")
 * y no se pueden equipar.
 */
public class ShuSelectScreen extends NenScreen {

    private static final int W = 240;
    private static final int H = 210;
    private static final int ROW_H = 18;
    private static final int PANEL_BG = 0xF20E0B14;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int CELL_BG = 0xFF1A1622;
    private static final int CELL_SEL = 0xFF3A2E12;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCCCCDD;
    private static final int DIM = 0xFF7A7A8A;
    private static final int GREEN = 0xFF9CE6A0;
    private static final int SOON = 0xFF5A5A66;

    private final List<ShuCategory> cats = new ArrayList<>();
    private int page = 0;

    public ShuSelectScreen() {
        super(Component.translatable("screen.myhunterxh.shu_select"));
    }

    @Override
    protected void init() {
        cats.clear();
        for (ShuCategory c : ShuCategory.values()) {
            if (c.hasApps()) cats.add(c);
        }
        if (page >= cats.size()) page = 0;
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private int gridTop() { return top() + 46; }

    private ShuCategory current() { return cats.isEmpty() ? null : cats.get(page); }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left(), t = top();
        if (inBackChip(mx, my, l + 6, t + 5, "‹ Volver")) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new HatsuLoadoutScreen());
            return true;
        }

        // Tabs de categoría
        if (!cats.isEmpty()) {
            int tabW = W / cats.size();
            int ty = t + 22;
            if (my >= ty && my < ty + 16) {
                int idx = (int) ((mx - l) / tabW);
                if (idx >= 0 && idx < cats.size()) { page = idx; return true; }
            }
        }

        // Filas de aplicaciones
        ShuCategory cat = current();
        if (cat != null) {
            List<ShuApp> apps = ShuApp.forCategory(cat);
            int gy = gridTop();
            for (int i = 0; i < apps.size(); i++) {
                int ry = gy + i * ROW_H;
                if (mx >= l + 8 && mx < l + W - 8 && my >= ry && my < ry + ROW_H - 1) {
                    ShuApp app = apps.get(i);
                    if (app.isImplemented()) {
                        PacketDistributor.sendToServer(new SelectShuAppPacket(cat.key(), app.id()));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top();

        g.fill(l - 1, t - 1, l + W + 1, t + H + 1, PANEL_BORDER);
        g.fill(l, t, l + W, t + H, PANEL_BG);
        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.shu_select"),
                l + W / 2, t + 8, GOLD);
        drawBackChip(g, l + 6, t + 5, mouseX, mouseY, "‹ Volver");

        if (cats.isEmpty()) {
            g.drawCenteredString(this.font,
                    Component.translatable("screen.myhunterxh.shu_select.empty"),
                    l + W / 2, t + H / 2, DIM);
            return;
        }

        INenCapability cap = ClientNenData.localPlayer();

        // Tabs
        int tabW = W / cats.size();
        int ty = t + 22;
        for (int i = 0; i < cats.size(); i++) {
            ShuCategory cat = cats.get(i);
            int tx = l + i * tabW;
            boolean cur = i == page;
            g.fill(tx, ty, tx + tabW - 1, ty + 16, cur ? CELL_SEL : CELL_BG);
            String label = Component.translatable(cat.displayKey()).getString();
            g.drawCenteredString(this.font, trim(label, tabW - 4), tx + tabW / 2, ty + 4, cur ? GOLD : DIM);
        }

        ShuCategory cat = current();
        String equipped = cap != null ? cap.getShuApp(cat.key()) : "";
        int cd = cap != null ? cap.getHatsuCooldown(SelectShuAppPacket.cooldownKey(cat)) : 0;

        // Cabecera de cooldown
        if (cd > 0) {
            g.drawCenteredString(this.font,
                    Component.translatable("shu.myhunterxh.change_cooldown", (cd + 19) / 20),
                    l + W / 2, t + 40, DIM);
        }

        // Lista de aplicaciones de la categoría actual
        List<ShuApp> apps = ShuApp.forCategory(cat);
        int gy = gridTop();
        for (int i = 0; i < apps.size(); i++) {
            ShuApp app = apps.get(i);
            int ry = gy + i * ROW_H;
            boolean impl = app.isImplemented();
            boolean isEq = impl && app.id().equals(equipped);
            boolean hover = impl && mouseX >= l + 8 && mouseX < l + W - 8 && mouseY >= ry && mouseY < ry + ROW_H - 1;
            g.fill(l + 8, ry, l + W - 8, ry + ROW_H - 1, hover ? CELL_SEL : CELL_BG);
            String name = Component.translatable(app.displayKey()).getString();
            String label = (isEq ? "§a✔ " : "") + name + (impl ? "" : " §8(próximamente)");
            int col = isEq ? GREEN : (impl ? TEXT : SOON);
            g.drawString(this.font, trim(label, W - 20), l + 12, ry + 5, col, false);
        }

        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.shu_select.hint"),
                l + W / 2, t + H - 12, DIM);
    }

    private String trim(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        return this.font.plainSubstrByWidth(s, maxW - this.font.width("…")) + "…";
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
