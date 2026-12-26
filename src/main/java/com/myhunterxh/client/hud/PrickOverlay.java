package com.myhunterxh.client.hud;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.InSight;
import com.myhunterxh.client.NenKeyMappings;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.in.Prick;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** La punzada: un ojo cerrado en el borde de la pantalla, por el lado del que viene lo que te esconden. Con Gyo o En se abre. */
public final class PrickOverlay implements LayeredDraw.Layer {

    private static final ResourceLocation EYES = MyHunterXH.id("textures/gui/nen/eyes.png");
    private static final int W = 16, H = 9, ZOOM = 2;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        INenCapability cap = ClientNenData.localPlayer();
        if (mc.player == null || mc.options.hideGui || cap == null) return;
        float age = InSight.since(delta.getGameTimeDeltaPartialTick(false));
        if (age < 0) return;
        draw(g, mc, InSight.bearing(), age, InSight.looks(), cap.getGyoCooldownTicks() <= 0);
    }

    /** @param side hacia dónde queda, en radianes: 0 delante, positivo a la derecha */
    public static void draw(GuiGraphics g, Minecraft mc, float side, float age, boolean open, boolean canLook) {
        float in = Mth.clamp(age / 3.0F, 0, 1), out = Mth.clamp((InSight.SHOWN - age) / 8.0F, 0, 1), show = in * out;
        if (show <= 0.02F) return;
        int w = g.guiWidth(), h = g.guiHeight();
        // El borde late con cada punzada y se va apagando.
        float beat = Math.max(0, 1 - age % 14 / 14.0F);
        NenHudRenderer.edgeVignette(g, NenUI.withAlpha(Prick.VEIL, (int) ((open ? 24 : 40 + 70 * beat) * show)), 34);

        // Sobre una elipse alrededor de la mira: dentro de la pantalla y lejos del centro y de las barras.
        int x = w / 2 + Math.round(Mth.sin(side) * (w / 2.0F - 46)), y = h / 2 - 8 - Math.round(Mth.cos(side) * (h / 2.0F - 58));
        NenUI.glow(g, x, y, 24, Prick.VEIL, (int) ((60 + 60 * beat) * show), 4);
        int alpha = (int) (255 * show) << 24;
        NenUI.image(g, EYES, x - W * ZOOM / 2, y - H * ZOOM / 2, W * ZOOM, H * ZOOM, 0, open ? H : 0, W, H, W, H * 2, alpha | 0xFFFFFF);
        if (open || !canLook || show < 0.5F) return;
        Component key = Component.translatable("hud.myhunterxh.prick", NenKeyMappings.GYO.getTranslatedKeyMessage());
        g.drawCenteredString(mc.font, key, Mth.clamp(x, mc.font.width(key) / 2 + 4, w - mc.font.width(key) / 2 - 4), y + H * ZOOM / 2 + 4, alpha | 0xE9DCFF);
    }
}
