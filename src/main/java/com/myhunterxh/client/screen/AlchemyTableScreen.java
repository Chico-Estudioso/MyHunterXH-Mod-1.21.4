package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.ExtractAuraPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Interfaz de la Mesa de Alquimia (Ciencia Quimera). Fase de <b>viales</b>: extrae tu aura hacia
 * viales del tipo elegido (tu tipo, coste normal; tus 2 afinidades, doble; el resto requiere
 * transfusión). Las <b>recetas</b> llegarán en una fase posterior.
 */
public class AlchemyTableScreen extends Screen {

    private static final int W = 280;
    private static final int H = 210;
    private static final int ROW_H = 16;
    private static final int PANEL_BG = 0xF20E0B14;
    private static final int PANEL_BORDER = 0xFF7E3FB0;
    private static final int CELL_BG = 0xFF1A1622;
    private static final int CELL_SEL = 0xFF3A2E12;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCCCCDD;
    private static final int DIM = 0xFF7A7A8A;
    private static final int PURPLE = 0xFFB98CE6;

    private final List<NenType> types = new ArrayList<>();

    public AlchemyTableScreen() {
        super(Component.translatable("screen.myhunterxh.alchemy_table"));
    }

    @Override
    protected void init() {
        types.clear();
        for (NenType t : NenType.values()) {
            if (t != NenType.UNKNOWN) types.add(t);
        }
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private int listTop() { return top() + 60; }

    private NenType selfType() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap != null ? cap.getNenType() : NenType.UNKNOWN;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left();
        int gy = listTop();
        NenType self = selfType();
        for (int i = 0; i < types.size(); i++) {
            NenType t = types.get(i);
            int ry = gy + i * ROW_H;
            if (mx >= l + 12 && mx < l + W - 12 && my >= ry && my < ry + ROW_H - 1) {
                if (ExtractAuraPacket.canSelfExtract(self, t)) {
                    PacketDistributor.sendToServer(new ExtractAuraPacket(t.getSerialName()));
                }
                return true;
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
        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.alchemy_table"),
                l + W / 2, t + 8, GOLD);

        INenCapability cap = ClientNenData.localPlayer();
        NenType self = cap != null ? cap.getNenType() : NenType.UNKNOWN;
        int aura = cap != null ? (int) cap.getCurrentAura() : 0;
        int maxAura = cap != null ? (int) cap.getMaxAura() : 0;

        g.drawString(this.font, Component.translatable("nen.myhunterxh.type." + self.getSerialName()),
                l + 14, t + 24, PURPLE, false);
        g.drawString(this.font, "§7Aura: §f" + aura + " / " + maxAura, l + 14, t + 36, TEXT, false);
        g.drawString(this.font, Component.translatable("screen.myhunterxh.alchemy_table.vials"),
                l + 14, t + 50, GOLD, false);

        int gy = listTop();
        for (int i = 0; i < types.size(); i++) {
            NenType type = types.get(i);
            int ry = gy + i * ROW_H;
            boolean extractable = ExtractAuraPacket.canSelfExtract(self, type);
            boolean hover = mouseX >= l + 12 && mouseX < l + W - 12 && mouseY >= ry && mouseY < ry + ROW_H - 1;
            g.fill(l + 12, ry, l + W - 12, ry + ROW_H - 1, (hover && extractable) ? CELL_SEL : CELL_BG);

            String name = Component.translatable("nen.myhunterxh.type." + type.getSerialName()).getString();
            g.drawString(this.font, name, l + 16, ry + 4, extractable ? TEXT : DIM, false);

            if (extractable) {
                int cost = (int) ExtractAuraPacket.costFor(self, type);
                boolean afford = aura >= cost;
                g.drawString(this.font, cost + "✦", l + W - 40, ry + 4, afford ? GOLD : 0xFFCC5555, false);
            } else {
                g.drawString(this.font, Component.translatable("screen.myhunterxh.alchemy_table.transfusion"),
                        l + W - 78, ry + 4, DIM, false);
            }
        }

        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.alchemy_table.hint"),
                l + W / 2, t + H - 12, DIM);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
