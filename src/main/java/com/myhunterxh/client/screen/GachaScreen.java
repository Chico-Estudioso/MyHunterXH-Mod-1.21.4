package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.gacha.Gacha;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.mau.MauRegistry;
import com.myhunterxh.network.GachaRollPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * GUI del <b>Gacha de Nen</b>: muestra tus Fichas de Gacha y un botón para tirar. Cada tirada gasta
 * una ficha y desbloquea un Mau extra de tu tipo (por rareza). El resultado llega por
 * {@link com.myhunterxh.network.GachaResultPacket} y se revela aquí (con orbe animado del tipo).
 */
public class GachaScreen extends NenScreen {

    private static final int W = 240;
    private static final int H = 184;
    private static final int PANEL_BG = 0xF20E0B14;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCCCCDD;
    private static final int DIM = 0xFF7A7A8A;
    private static final int CELL_BG = 0xFF1A1622;
    private static final int CELL_SEL = 0xFF3A2E12;

    /** Último Mau conseguido (lo fija el paquete de resultado). "" = nada. */
    private static String lastResult = "";
    private float anim = 0f;

    public GachaScreen() {
        super(Component.literal("Gacha de Nen"));
    }

    public static void setLastResult(String id) {
        lastResult = id == null ? "" : id;
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private int btnX() { return left() + W / 2 - 55; }
    private int btnY() { return top() + H - 30; }
    private int btnW() { return 110; }
    private int btnH() { return 20; }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left(), t = top();
        if (inBackChip(mx, my, l + 6, t + 5, "Cerrar")) { onClose(); return true; }
        if (mx >= btnX() && mx < btnX() + btnW() && my >= btnY() && my < btnY() + btnH()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && Gacha.tokens(mc.player) >= Gacha.ROLL_COST) {
                PacketDistributor.sendToServer(new GachaRollPacket());
                anim = 0f; // reinicia el giro del orbe como "tirada"
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        anim += partialTick;
        int l = left(), t = top();

        g.fill(l - 1, t - 1, l + W + 1, t + H + 1, PANEL_BORDER);
        g.fill(l, t, l + W, t + H, PANEL_BG);
        g.fill(l, t, l + W, t + 18, 0xFF181020);
        g.drawCenteredString(this.font, "§d✦ Gacha de Nen ✦", l + W / 2, t + 5, GOLD);
        drawBackChip(g, l + 6, t + 5, mouseX, mouseY, "Cerrar");

        Minecraft mc = Minecraft.getInstance();
        INenCapability cap = ClientNenData.localPlayer();
        NenType type = cap != null ? cap.getNenType() : NenType.ENHANCER;
        int tokens = mc.player != null ? Gacha.tokens(mc.player) : 0;

        // Orbe central del tipo (girando).
        int ox = l + W / 2, oy = t + 58;
        NenUI.glow(g, ox, oy, 22, type.getColor(), 90, 5);
        NenUI.orbGauge(g, ox, oy, 16, 1.0f, NenUI.auraGradient(type), 0xFF14141F);
        double a = anim * 0.15;
        int dx = (int) Math.round(Math.cos(a) * 20), dy = (int) Math.round(Math.sin(a) * 20);
        g.fill(ox + dx - 2, oy + dy - 2, ox + dx + 2, oy + dy + 2, GOLD);

        // Fichas.
        g.drawCenteredString(this.font, "Fichas de Gacha: §e" + tokens, l + W / 2, t + 92, TEXT);

        // Resultado de la última tirada.
        if (!lastResult.isEmpty()) {
            com.myhunterxh.nen.mau.MauRarity rar = MauRegistry.rarityOf(lastResult);
            String name = Component.translatable("mau.myhunterxh." + lastResult).getString();
            g.drawCenteredString(this.font, "§a¡Conseguido!", l + W / 2, t + 106, 0xFF8FE6A0);
            g.drawCenteredString(this.font, rar.colorCode() + name + " §7(" + rar.display() + ")", l + W / 2, t + 118, TEXT);
        } else {
            g.drawCenteredString(this.font, "§8Tira para conseguir Maus de tu tipo", l + W / 2, t + 112, DIM);
        }

        // Botón TIRAR.
        boolean can = tokens >= Gacha.ROLL_COST;
        boolean hover = mouseX >= btnX() && mouseX < btnX() + btnW() && mouseY >= btnY() && mouseY < btnY() + btnH();
        g.fill(btnX(), btnY(), btnX() + btnW(), btnY() + btnH(), (hover && can) ? CELL_SEL : CELL_BG);
        g.fill(btnX(), btnY(), btnX() + btnW(), btnY() + 1, can ? GOLD : PANEL_BORDER);
        g.drawCenteredString(this.font, can ? "§eTIRAR §7(1 ficha)" : "§8Sin fichas",
                btnX() + btnW() / 2, btnY() + 6, can ? GOLD : DIM);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
