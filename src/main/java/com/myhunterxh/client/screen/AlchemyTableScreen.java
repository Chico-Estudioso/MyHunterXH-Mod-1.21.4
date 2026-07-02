package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Interfaz de la Mesa de Alquimia (Ciencia Quimera). Fase inicial: panel base que muestra tu aura
 * y tipo. Las secciones de <b>viales</b> y <b>recetas</b> se irán añadiendo por fases.
 */
public class AlchemyTableScreen extends Screen {

    private static final int W = 280;
    private static final int H = 200;
    private static final int PANEL_BG = 0xF20E0B14;
    private static final int PANEL_BORDER = 0xFF7E3FB0;   // morado Quimera
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCCCCDD;
    private static final int DIM = 0xFF7A7A8A;
    private static final int PURPLE = 0xFFB98CE6;

    public AlchemyTableScreen() {
        super(Component.translatable("screen.myhunterxh.alchemy_table"));
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top();

        g.fill(l - 1, t - 1, l + W + 1, t + H + 1, PANEL_BORDER);
        g.fill(l, t, l + W, t + H, PANEL_BG);
        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.alchemy_table"),
                l + W / 2, t + 8, GOLD);

        INenCapability cap = ClientNenData.localPlayer();
        NenType type = cap != null ? cap.getNenType() : NenType.UNKNOWN;
        int aura = cap != null ? (int) cap.getCurrentAura() : 0;
        int maxAura = cap != null ? (int) cap.getMaxAura() : 0;

        int y = t + 30;
        g.drawString(this.font, Component.translatable("nen.myhunterxh.type." + type.getSerialName()),
                l + 14, y, PURPLE, false);
        g.drawString(this.font, "§7Aura: §f" + aura + " / " + maxAura, l + 14, y + 14, TEXT, false);

        // Anticipo de las secciones futuras (viales / recetas).
        g.drawString(this.font, Component.translatable("screen.myhunterxh.alchemy_table.vials"),
                l + 14, y + 40, DIM, false);
        g.drawString(this.font, Component.translatable("screen.myhunterxh.alchemy_table.recipes"),
                l + 14, y + 54, DIM, false);

        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.alchemy_table.hint"),
                l + W / 2, t + H - 14, DIM);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
