package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.quimera.Prep;
import com.myhunterxh.quimera.Preps;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/** El preparado o la venda que se lleva puesta y lo que le queda, encima de la habilidad nata. */
public final class PrepOverlay implements LayeredDraw.Layer {

    private static final int R = 9;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        INenCapability cap = ClientNenData.localPlayer();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator() || cap == null) return;
        Prep prep = Preps.active(cap);
        if (prep == null) return;
        int left = Preps.left(cap, prep), cx = g.guiWidth() / 2 + 122, cy = g.guiHeight() - 36;
        int color = 0xFF000000 | prep.color;
        NenUI.disc(g, cx, cy, R, 0xB0100E18);
        NenUI.ring(g, cx, cy, R, 2, 0xFF3A3648);
        NenUI.arc(g, cx, cy, R, 2, 0.0F, Mth.clamp(left / (float) Preps.ticks(prep), 0.0F, 1.0F), color);
        g.pose().pushPose();
        g.pose().translate(cx - 6, cy - 6, 0);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.renderItem(new ItemStack(prep.item()), 0, 0);
        g.pose().popPose();
        int secs = (left + 19) / 20;
        g.drawString(mc.font, String.format(Locale.ROOT, "%d:%02d", secs / 60, secs % 60), cx + R + 4, cy - 4, secs > 15 ? color : 0xFFFF7A6A, true);
    }
}
