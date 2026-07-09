package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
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
    private float anim = 0f; // para el orbe animado de la Mau equipada

    public MauSelectScreen() {
        super(Component.translatable("screen.myhunterxh.mau_select"));
    }

    @Override
    protected void init() {
        maus.clear();
        INenCapability cap = ClientNenData.localPlayer();
        NenType type = cap != null ? cap.getNenType() : NenType.ENHANCER;
        maus.add(type.getSerialName()); // la Mau por defecto de tu tipo, siempre
        // Muestra TODA la colección equipable por ti (tu tipo + universales), desbloqueada o no,
        // para que veas la rareza y qué te falta por conseguir. Las bloqueadas no se pueden equipar.
        for (String id : com.myhunterxh.nen.mau.MauRegistry.allIds()) {
            if (maus.contains(id)) continue;
            NenType req = com.myhunterxh.nen.mau.MauRegistry.requiredType(id);
            if (req == null || req == type) maus.add(id);
        }
    }

    private boolean isUnlocked(INenCapability cap, String id, String defaultId) {
        return id.equals(defaultId) || (cap != null && cap.getUnlockedMaus().contains(id));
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
        INenCapability cap = ClientNenData.localPlayer();
        String defaultId = (cap != null ? cap.getNenType() : NenType.ENHANCER).getSerialName();
        int gy = t + 30;
        for (int i = 0; i < maus.size(); i++) {
            int ry = gy + i * ROW_H;
            if (mx >= l + 8 && mx < l + W - 8 && my >= ry && my < ry + ROW_H - 1) {
                String id = maus.get(i);
                if (isUnlocked(cap, id, defaultId)) {
                    PacketDistributor.sendToServer(new SelectMauPacket(id));
                } else {
                    net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                    if (mc.player != null) mc.player.displayClientMessage(
                            Component.literal("§8🔒 Mau bloqueada — consíguela para poder equiparla."), true);
                }
                return true;
            }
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
        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.mau_select"),
                l + W / 2, t + 8, GOLD);
        drawBackChip(g, l + 6, t + 5, mouseX, mouseY, "‹ Volver");

        INenCapability cap = ClientNenData.localPlayer();
        NenType type = cap != null ? cap.getNenType() : NenType.ENHANCER;
        String defaultId = type.getSerialName();
        String equipped = equippedEffective(cap, defaultId);

        // Orbe 3D (dibujo por código) de la Mau equipada: relleno con el aura de tu tipo, halo del
        // color de su rareza y un destello orbitando (se apoya en el fondo sin desenfoque de NenScreen).
        drawEquippedOrb(g, l + W - 16, t + 12, type, com.myhunterxh.nen.mau.MauRegistry.rarityOf(equipped),
                cap != null && cap.getMaxAura() > 0 ? Math.min(1f, cap.getCurrentAura() / cap.getMaxAura()) : 1f);

        int gy = t + 30;
        for (int i = 0; i < maus.size(); i++) {
            String id = maus.get(i);
            int ry = gy + i * ROW_H;
            if (ry + ROW_H > t + H - 16) break; // no pintar sobre el pie
            boolean hover = mouseX >= l + 8 && mouseX < l + W - 8 && mouseY >= ry && mouseY < ry + ROW_H - 1;
            boolean isEq = id.equals(equipped);
            boolean unlocked = isUnlocked(cap, id, defaultId);
            com.myhunterxh.nen.mau.MauRarity rar = com.myhunterxh.nen.mau.MauRegistry.rarityOf(id);
            g.fill(l + 8, ry, l + W - 8, ry + ROW_H - 1, hover ? CELL_SEL : CELL_BG);
            // Acento lateral con el color de la rareza.
            g.fill(l + 8, ry, l + 9, ry + ROW_H - 1, rar.color());
            String name = Component.translatable("mau.myhunterxh." + id).getString();
            String prefix = isEq ? "§a✔ " : (unlocked ? "" : "§8🔒 ");
            String suffix = id.equals(defaultId) ? " §7(tipo)" : "";
            int nameCol = !unlocked ? 0xFF60606C : (isEq ? GREEN : TEXT);
            g.drawString(this.font, trim(prefix + name + suffix, W - 30), l + 13, ry + 5, nameCol, false);
            // Punto de rareza a la derecha.
            g.drawString(this.font, "●", l + W - 16, ry + 5, rar.color(), false);
        }

        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.mau_select.hint"),
                l + W / 2, t + H - 12, DIM);
    }

    /** Orbe de aura de la Mau equipada: relleno del aura del tipo, halo de la rareza y destello orbitando. */
    private void drawEquippedOrb(GuiGraphics g, int cx, int cy, NenType type, com.myhunterxh.nen.mau.MauRarity rar, float auraRatio) {
        NenUI.glow(g, cx, cy, 11, rar.color() & 0xFFFFFF, 90, 4);
        NenUI.orbGauge(g, cx, cy, 8, auraRatio, NenUI.auraGradient(type), 0xFF14141F);
        // Destello que orbita (sensación de "gira"), apoyado en el fondo opaco sin desenfoque.
        double a = anim * 0.12;
        int dx = (int) Math.round(Math.cos(a) * 10), dy = (int) Math.round(Math.sin(a) * 10);
        g.fill(cx + dx - 1, cy + dy - 1, cx + dx + 1, cy + dy + 1, rar.color());
    }

    private String trim(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        return this.font.plainSubstrByWidth(s, maxW - this.font.width("…")) + "…";
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
