package com.myhunterxh.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.ActivateHatsuPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Rueda radial de Hatsu: se abre manteniendo LALT y muestra solo las técnicas ya
 * aprendidas. El ratón selecciona el sector; al soltar LALT se activa la técnica
 * seleccionada. Las técnicas base (Ten/Ren/...) no aparecen aquí.
 */
public class HatsuWheelScreen extends Screen {

    private static final int RADIUS = 85;
    private static final int NODE_R = 42;
    private final List<HatsuTechnique> learned = new ArrayList<>();
    private int hovered = -1;

    public HatsuWheelScreen() {
        super(Component.literal("Rueda Hatsu"));
        INenCapability cap = ClientNenData.localPlayer();
        if (cap != null) {
            for (String id : cap.getLearnedHatsu()) {
                HatsuTechnique tech = HatsuRegistry.get(id);
                if (tech != null) learned.add(tech);
            }
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void tick() {
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (!InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_ALT)) {
            activateAndClose();
        }
    }

    private void activateAndClose() {
        if (hovered >= 0 && hovered < learned.size()) {
            HatsuTechnique tech = learned.get(hovered);
            INenCapability cap = ClientNenData.localPlayer();
            if (cap == null || cap.getHatsuCooldown(tech.id()) <= 0) {
                PacketDistributor.sendToServer(new ActivateHatsuPacket(tech.id()));
            }
        }
        onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int n = learned.size();

        hovered = -1;
        if (n > 0) {
            double dx = mouseX - cx;
            double dy = mouseY - cy;
            if (Math.sqrt(dx * dx + dy * dy) > 20) {
                double ang = Math.atan2(dy, dx) + Math.PI / 2.0;
                ang = (ang % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2);
                hovered = (int) Math.round(ang / (Math.PI * 2) * n) % n;
            }
        }

        // Fondo semitransparente
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xBB050508);

        INenCapability cap = ClientNenData.localPlayer();
        int typeColor = cap != null ? cap.getNenType().getColor() : 0xFFD23C;
        int[] grad = cap != null ? NenUI.auraGradient(cap.getNenType()) : new int[]{0xFFB86C0A, 0xFFFFE55C};

        // Anillo guía
        NenUI.ring(g, cx, cy, RADIUS, 1, NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x44));
        NenUI.ring(g, cx, cy, RADIUS + 1, 1, NenUI.withAlpha(typeColor, 0x22));

        // Disco central con orbe de aura
        if (cap != null) {
            float auraPct = cap.getMaxAura() > 0 ? cap.getCurrentAura() / cap.getMaxAura() : 0f;
            NenUI.orbGauge(g, cx, cy, 18, auraPct, grad, 0xCC080810);
            NenUI.ring(g, cx, cy, 19, 1, NenUI.GOLD_DARK);
        } else {
            NenUI.disc(g, cx, cy, 18, 0xCC080810);
            NenUI.ring(g, cx, cy, 19, 1, NenUI.GOLD_DARK);
        }
        g.drawCenteredString(this.font, "HATSU", cx, cy - 3, NenUI.GOLD);

        if (n == 0) {
            g.drawCenteredString(this.font,
                    Component.literal("Sin técnicas Hatsu aprendidas"), cx, cy + 28, 0xFF888899);
            return;
        }

        for (int i = 0; i < n; i++) {
            HatsuTechnique tech = learned.get(i);
            double ang = (Math.PI * 2 * i / n) - Math.PI / 2.0;
            int px = cx + (int) (Math.cos(ang) * RADIUS);
            int py = cy + (int) (Math.sin(ang) * RADIUS);
            int cd = cap != null ? cap.getHatsuCooldown(tech.id()) : 0;

            boolean isHov = (i == hovered);
            boolean onCd  = cd > 0;

            // Nodo de fondo
            int nodeBg = isHov
                    ? NenUI.withAlpha(typeColor, 0xCC)
                    : (onCd ? 0xBB1A1A22 : 0xBB151520);
            NenUI.disc(g, px, py, NODE_R / 2 - 1, nodeBg);
            NenUI.ring(g, px, py, NODE_R / 2, 1,
                    isHov ? NenUI.GOLD : (onCd ? 0xFF444466 : NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x88)));

            if (isHov) {
                NenUI.glow(g, px, py, NODE_R / 2, typeColor, 30, 3);
            }

            // Barrido de cooldown
            if (onCd && cap != null) {
                int maxCd = 100; // fallback razonable; el valor real no está expuesto en la interfaz
                float cdFrac = Math.min(1f, cd / (float) maxCd);
                NenUI.arc(g, px, py, NODE_R / 2, 2, 0f, cdFrac, 0xCC888888);
            }

            int nameColor = isHov ? 0xFFFFFFFF : (onCd ? 0xFF666688 : 0xFFCCCCDD);
            String name = net.minecraft.locale.Language.getInstance()
                    .getOrDefault("hatsu.myhunterxh." + tech.id(), tech.id());
            // Truncar si es muy largo
            if (font.width(name) > NODE_R * 2 - 4) {
                name = font.plainSubstrByWidth(name, NODE_R * 2 - 4) + "…";
            }
            g.drawCenteredString(this.font, Component.literal(name), px, py - 8, nameColor);
            String sub = onCd ? ("CD " + ((cd + 19) / 20) + "s") : ((int) tech.baseNenCost() + " aura");
            g.drawCenteredString(this.font, Component.literal(sub), px, py + 2,
                    isHov ? NenUI.GOLD : 0xFF888899);
        }
    }
}
