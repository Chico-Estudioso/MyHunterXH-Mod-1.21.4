package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.PalacePlan;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** Gyo en la sala del Palacio: tanta aura que no se ve un color, se ve todo blanco. */
public final class PalaceOverlay implements LayeredDraw.Layer {

    /** A cuántos bloques de la puerta ya empieza a deslumbrar. */
    private static final int GLARE = 14;
    private static float shown;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        shown = Mth.lerp(Math.min(1.0F, delta.getRealtimeDeltaTicks() * 0.12F), shown, wanted());
        int alpha = Math.round(shown * 235);
        if (alpha > 3) g.fill(0, 0, g.guiWidth(), g.guiHeight(), alpha << 24 | 0xFFFFFF);
    }

    private static float wanted() {
        LocalPlayer p = Minecraft.getInstance().player;
        INenCapability cap = ClientNenData.localPlayer();
        // En cuanto se le lee a él, la lectura ocupa el sitio del resplandor.
        if (p == null || cap == null || cap.getGyoActiveTicks() <= 0 || cap.innate().isReborn()
                || ClientNenData.reading() != null || p.level().dimension() != Porpora.DIM) return 0.0F;
        IslandSite site = IslandSite.PALACIO;
        double x = Math.abs(p.getX() - site.x), z = p.getZ() - site.z;
        if (x > PalacePlan.HALL_HALF || z < PalacePlan.HALL_NORTH || p.getY() < site.floor) return 0.0F;
        return (float) Mth.clamp((PalacePlan.HALL_SOUTH + GLARE - z) / GLARE, 0.0, 1.0);
    }
}
