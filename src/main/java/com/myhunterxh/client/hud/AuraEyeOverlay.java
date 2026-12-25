package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.AuraEye;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Ojo de Aura en uso: la pantalla late en rojo con los nodos abiertos y se apaga en gris con ellos cerrados. */
public final class AuraEyeOverlay implements LayeredDraw.Layer {

    private static final int BAR_W = 90;
    private static final int OPEN = 0xFFE0263C;
    private static final int CLOSED = 0xFF8A8A98;
    /** Ticks entre latidos: va a la par del sonido del servidor. */
    private static final int BEAT = 20;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        INenCapability cap = ClientNenData.localPlayer();
        if (mc.player == null || mc.options.hideGui || cap == null) return;
        boolean open = AuraEye.isOpen(cap);
        int left = open ? AuraEye.openTicks(cap) : AuraEye.closedTicks(cap);
        if (left <= 0) return;

        int color = open ? OPEN : CLOSED;
        float beat = 1.0F - ((mc.player.tickCount % BEAT) + delta.getGameTimeDeltaPartialTick(false)) / BEAT;
        int alpha = open ? (int) (30 + 90 * beat * beat) : 45;
        NenHudRenderer.edgeVignette(g, NenUI.withAlpha(color, alpha), open ? 46 : 30);

        int total = 20 * (open ? NenConfig.COMMON.eyeOpenSeconds.get() : AuraEye.closedSeconds(cap));
        int x = g.guiWidth() / 2 - BAR_W / 2;
        int y = g.guiHeight() / 2 + 22;
        g.fill(x - 1, y - 1, x + BAR_W + 1, y + 4, 0xB0000000);
        g.fill(x, y, x + Math.round(BAR_W * Mth.clamp(left / (float) Math.max(1, total), 0.0F, 1.0F)), y + 3, color);
        g.drawCenteredString(mc.font, Component.translatable(open ? "aura_eye.myhunterxh.hud.open" : "aura_eye.myhunterxh.hud.closed", (left + 19) / 20),
                g.guiWidth() / 2, y + 7, color);
    }
}
