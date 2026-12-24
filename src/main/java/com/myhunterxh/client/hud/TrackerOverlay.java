package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.Harvest;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.TrackerPacket;
import com.myhunterxh.prestige.PrestigeTool;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;

/**
 * Lo que enseña el Ojo rastreador, a la derecha: hacia dónde está la presa sin estudiar más cercana y, mientras se caza, la letra que
 * daría ahora mismo cada parte.
 */
public final class TrackerOverlay implements LayeredDraw.Layer {

    private static final int W = 122;
    private static final int TOP = 62;
    private static final int EYE = 0xFFB95AFF;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        INenCapability cap = ClientNenData.localPlayer();
        TrackerPacket seen = ClientNenData.tracked();
        if (mc.player == null || mc.options.hideGui || cap == null || seen == null || !cap.prestige().uses(PrestigeTool.OJO)) return;
        int x = g.guiWidth() - W - 6, y = TOP;
        Prey near = PreyBook.byId(seen.near()), foe = PreyBook.byId(seen.foe());
        if (near != null) {
            panel(g, x, y, 26);
            double dx = seen.x() - mc.player.getX(), dz = seen.z() - mc.player.getZ();
            // Ángulo respecto a la mirada: cero es de frente, hacia arriba en el redondel.
            double angle = Math.atan2(dz, dx) - Math.toRadians(mc.player.getViewYRot(delta.getGameTimeDeltaPartialTick(false)) + 90);
            int cx = x + 15, cy = y + 13;
            NenUI.disc(g, cx, cy, 9, 0xFF1A1428);
            NenUI.ring(g, cx, cy, 9, 1, EYE);
            NenUI.line(g, cx, cy, cx + (int) Math.round(Math.sin(angle) * 7), cy - (int) Math.round(Math.cos(angle) * 7), 0xFFFFFFFF);
            NenUI.fitText(g, mc.font, near.name(), x + 29, y + 4, W - 34, 0xFFFFFFFF);
            int far = (int) Math.round(Math.sqrt(dx * dx + dz * dz)), up = (int) Math.round(seen.y() - mc.player.getEyeY());
            String text = far + " m" + (Math.abs(up) > 3 ? (up > 0 ? "  ↑" : "  ↓") + Math.abs(up) : "");
            g.drawString(mc.font, text, x + 29, y + 14, 0xFFB0B0C0, false);
            y += 29;
        }
        if (foe == null || seen.grades().length != foe.parts().size()) return;
        panel(g, x, y, 30);
        NenUI.fitText(g, mc.font, Component.translatable("prestige.myhunterxh.tracker", foe.name()), x + 5, y + 4, W - 10, 0xFFFFFFFF);
        int each = (W - 8) / Math.max(4, foe.parts().size());
        for (int i = 0; i < foe.parts().size(); i++) {
            PartKind part = foe.parts().get(i);
            Grade grade = Grade.of(seen.grades()[i]);
            int px = x + 5 + i * each;
            g.pose().pushPose();
            g.pose().translate(px, y + 16, 0);
            g.pose().scale(0.7F, 0.7F, 1);
            g.renderItem(Harvest.icon(part), 0, 0);
            g.pose().popPose();
            g.drawString(mc.font, grade == null ? "–" : grade.name(), px + 13, y + 18, grade == null ? 0xFFFF7A70 : 0xFF000000 | grade.color, false);
        }
    }

    private static void panel(GuiGraphics g, int x, int y, int h) {
        g.fill(x, y, x + W, y + h, 0xB00C0A12);
        g.fill(x, y, x + 2, y + h, EYE);
    }
}
