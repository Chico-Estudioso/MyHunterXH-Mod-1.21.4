package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.SelectMauPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Selección de la Mau (触) equipada. Accesible desde el loadout de Hatsu (enlace "Mau »").
 * Lista la Mau por defecto de tu tipo + las Maus desbloqueadas ({@code unlockedMaus}); al hacer
 * clic en una, envía {@link SelectMauPacket} para equiparla. La equipada se marca con ✔.
 */
public class MauSelectScreen extends NenScreen {

    private static final int W = 220;
    private static final int H = 200;
    private static final int ROW_H = 18;
    private static final int PANEL_BG = 0xF20E0B14;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int CELL_BG = 0xFF1A1622;
    private static final int CELL_SEL = 0xFF3A2E12;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCCCCDD;
    private static final int DIM = 0xFF7A7A8A;
    private static final int GREEN = 0xFF9CE6A0;

    private final List<String> maus = new ArrayList<>();

    public MauSelectScreen() {
        super(Component.translatable("screen.myhunterxh.mau_select"));
    }

    @Override
    protected void init() {
        maus.clear();
        INenCapability cap = ClientNenData.localPlayer();
        NenType type = cap != null ? cap.getNenType() : NenType.ENHANCER;
        maus.add(type.getSerialName()); // la Mau por defecto de tu tipo, siempre
        if (cap != null) {
            for (String id : cap.getUnlockedMaus()) {
                if (!maus.contains(id)) maus.add(id);
            }
        }
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }

    private String equippedEffective(INenCapability cap, String defaultId) {
        if (cap == null) return defaultId;
        String eq = cap.getEquippedMau();
        return (eq == null || eq.isEmpty()) ? defaultId : eq;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left(), t = top();
        if (inBackChip(mx, my, l + 6, t + 5, "‹ Volver")) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new HatsuLoadoutScreen());
            return true;
        }
        int gy = t + 30;
        for (int i = 0; i < maus.size(); i++) {
            int ry = gy + i * ROW_H;
            if (mx >= l + 8 && mx < l + W - 8 && my >= ry && my < ry + ROW_H - 1) {
                PacketDistributor.sendToServer(new SelectMauPacket(maus.get(i)));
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
        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.mau_select"),
                l + W / 2, t + 8, GOLD);
        drawBackChip(g, l + 6, t + 5, mouseX, mouseY, "‹ Volver");

        INenCapability cap = ClientNenData.localPlayer();
        NenType type = cap != null ? cap.getNenType() : NenType.ENHANCER;
        String defaultId = type.getSerialName();
        String equipped = equippedEffective(cap, defaultId);

        int gy = t + 30;
        for (int i = 0; i < maus.size(); i++) {
            String id = maus.get(i);
            int ry = gy + i * ROW_H;
            boolean hover = mouseX >= l + 8 && mouseX < l + W - 8 && mouseY >= ry && mouseY < ry + ROW_H - 1;
            boolean isEq = id.equals(equipped);
            g.fill(l + 8, ry, l + W - 8, ry + ROW_H - 1, hover ? CELL_SEL : CELL_BG);
            String name = Component.translatable("mau.myhunterxh." + id).getString();
            String label = (isEq ? "§a✔ " : "") + name + (id.equals(defaultId) ? " §7(tipo)" : "");
            g.drawString(this.font, trim(label, W - 20), l + 12, ry + 5, isEq ? GREEN : TEXT, false);
        }

        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.mau_select.hint"),
                l + W / 2, t + H - 12, DIM);
    }

    private String trim(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        return this.font.plainSubstrByWidth(s, maxW - this.font.width("…")) + "…";
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
