package com.myhunterxh.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.myhunterxh.client.ClientNenData;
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
 * Rueda radial de Hatsu: se abre manteniendo LALT y muestra solo las tecnicas ya
 * aprendidas. El raton selecciona el sector; al soltar LALT se activa la tecnica
 * seleccionada. Las tecnicas base (Ten/Ren/...) no aparecen aqui.
 */
public class HatsuWheelScreen extends Screen {

    private static final int RADIUS = 80;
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
    public boolean isPauseScreen() {
        return false;
    }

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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int n = learned.size();

        hovered = -1;
        if (n > 0) {
            double dx = mouseX - cx;
            double dy = mouseY - cy;
            if (Math.sqrt(dx * dx + dy * dy) > 20) {
                double ang = Math.atan2(dy, dx) + Math.PI / 2.0; // 0 arriba
                ang = (ang % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2);
                hovered = (int) Math.round(ang / (Math.PI * 2) * n) % n;
            }
        }

        graphics.drawCenteredString(this.font, Component.literal("Hatsu"), cx, cy - 4, 0xFFFFFFFF);
        if (n == 0) {
            graphics.drawCenteredString(this.font,
                    Component.literal("Sin tecnicas Hatsu aprendidas"), cx, cy + 12, 0xFFAAAAAA);
            return;
        }

        INenCapability cap = ClientNenData.localPlayer();
        for (int i = 0; i < n; i++) {
            HatsuTechnique tech = learned.get(i);
            double ang = (Math.PI * 2 * i / n) - Math.PI / 2.0;
            int px = cx + (int) (Math.cos(ang) * RADIUS);
            int py = cy + (int) (Math.sin(ang) * RADIUS);
            int cd = cap != null ? cap.getHatsuCooldown(tech.id()) : 0;
            int color = (i == hovered) ? 0xFFFFD700 : (cd > 0 ? 0xFF888888 : 0xFFFFFFFF);

            graphics.fill(px - 38, py - 14, px + 38, py + 14,
                    (i == hovered) ? 0xCC303030 : 0x99202020);
            graphics.drawCenteredString(this.font, Component.translatable(tech.nameKey()), px, py - 9, color);
            String sub = cd > 0 ? ("CD " + ((cd + 19) / 20) + "s") : ((int) tech.baseNenCost() + " aura");
            graphics.drawCenteredString(this.font, Component.literal(sub), px, py + 2, 0xFFBBBBBB);
        }
    }
}
