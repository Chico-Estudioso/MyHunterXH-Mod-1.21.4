package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Brújula del GPS del Teléfono (Fase 10.4): cuando hay un objetivo activo, dibuja una pequeña
 * cinta en lo alto de la pantalla con una marca que indica la dirección del objetivo respecto a
 * hacia dónde mira el jugador, más la distancia. Se limpia sola al llegar (radio < 6 bloques).
 */
public final class PhoneCompassOverlay implements LayeredDraw.Layer {

    private static final int WIDTH = 160;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        BlockPos target = ClientNenData.gpsTarget();
        Minecraft mc = Minecraft.getInstance();
        if (target == null || mc.player == null || mc.options.hideGui) return;

        Vec3 self = mc.player.position();
        double dx = (target.getX() + 0.5) - self.x;
        double dz = (target.getZ() + 0.5) - self.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 6.0) { // llegada
            ClientNenData.clearGpsTarget();
            mc.player.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable("phone.myhunterxh.gps.arrived", ClientNenData.gpsLabel()), true);
            return;
        }

        // Ángulo del objetivo relativo a la mirada del jugador.
        double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
        double diff = net.minecraft.util.Mth.wrapDegrees(targetYaw - mc.player.getYRot());
        int cx = g.guiWidth() / 2;
        int top = 4;

        // Cinta de fondo.
        g.fill(cx - WIDTH / 2, top, cx + WIDTH / 2, top + 12, 0xC0101820);
        g.fill(cx - WIDTH / 2, top, cx + WIDTH / 2, top + 1, 0xFF55CCFF);
        g.fill(cx - 1, top + 1, cx + 1, top + 12, 0x6655CCFF); // centro (frente)

        // Marca del objetivo en la cinta (clamp a ±90°).
        double clamped = Math.max(-90, Math.min(90, diff));
        int markX = cx + (int) (clamped / 90.0 * (WIDTH / 2 - 4));
        int color = Math.abs(diff) < 8 ? 0xFFFFD23C : 0xFF55CCFF;
        g.fill(markX - 1, top + 2, markX + 2, top + 11, color);

        String label = "▲ " + ClientNenData.gpsLabel() + "  " + (int) dist + "m";
        g.drawCenteredString(mc.font, label, cx, top + 14, 0xFFCFE);
    }
}
