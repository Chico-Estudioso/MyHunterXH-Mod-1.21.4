package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Interfaz de la Mesa de Alquimia (Ciencia Quimera). Los <b>viales de aura</b> se crean fuera de la
 * mesa, cargando viales de cristal con <b>Ren</b> (ver {@code AuraVialCharging}). La mesa albergará
 * las <b>recetas</b> (ranuras temáticas) en la siguiente fase; de momento muestra tu aura/tipo.
 */
public class AlchemyTableScreen extends Screen {

    private static final int W = 280;
    private static final int H = 200;
    private static final int PANEL_BG = 0xF20E0B14;
    private static final int PANEL_BORDER = 0xFF7E3FB0;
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

        g.drawString(this.font, Component.translatable("nen.myhunterxh.type." + type.getSerialName()),
                l + 14, t + 28, PURPLE, false);
        g.drawString(this.font, "§7Aura: §f" + aura + " / " + maxAura, l + 14, t + 42, TEXT, false);

        // Recordatorio de cómo se crean los viales + anticipo de las recetas.
        g.drawString(this.font, Component.translatable("screen.myhunterxh.alchemy_table.vials_hint"),
                l + 14, t + 66, DIM, false);
        g.drawString(this.font, Component.translatable("screen.myhunterxh.alchemy_table.recipes_soon"),
                l + 14, t + 84, DIM, false);

        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.alchemy_table.hint"),
                l + W / 2, t + H - 12, DIM);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
