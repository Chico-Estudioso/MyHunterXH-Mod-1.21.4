package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.NenKeyMappings;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.innate.Innate;
import com.myhunterxh.nen.innate.InnateAbility;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Habilidad nata: su recarga a la derecha de la barra de objetos y, con el Pulso perfecto, un aro alrededor de la mira
 * que se cierra en cada latido.
 */
public final class InnateOverlay implements LayeredDraw.Layer {

    private static final int R = 9;
    private static final int AIM = 5;
    private static final int REACH = 13;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        INenCapability cap = ClientNenData.localPlayer();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.player.isSpectator()
                || cap == null || cap.innate().build() == null) return;
        InnateAbility ability = cap.innate().ability();
        boolean works = Innate.blocked(mc.player, cap) == null;

        int cx = g.guiWidth() / 2 + 122, cy = g.guiHeight() - 12;
        int color = works ? ability.color() : 0xFF6A6676;
        int left = cap.getHatsuCooldown(Innate.COOLDOWN);
        NenUI.disc(g, cx, cy, R, 0xB0100E18);
        if (left > 0) {
            NenUI.ring(g, cx, cy, R, 2, 0xFF3A3648);
            NenUI.arc(g, cx, cy, R, 2, 0.0F, 1.0F - Mth.clamp(left / (float) Math.max(1, total(ability)), 0.0F, 1.0F), color);
            g.drawCenteredString(mc.font, String.valueOf((left + 19) / 20), cx, cy - 4, 0xFFB0B0C0);
        } else {
            NenUI.ring(g, cx, cy, R, 2, color);
            g.drawCenteredString(mc.font, NenKeyMappings.INNATE.getTranslatedKeyMessage(), cx, cy - 4, works ? 0xFFFFFFFF : 0xFF8A8698);
        }
        if (ability == InnateAbility.DEVORADOR) stolen(g, mc, cap, cx, cy);
        if (ability == InnateAbility.PULSO && works && mc.screen == null) pulse(g, mc, cap, delta);
    }

    private static int total(InnateAbility ability) {
        NenConfig c = NenConfig.COMMON;
        return 20 * switch (ability) {
            case DEVORADOR -> c.devourSeconds.get();
            case ELEMENTO -> c.elementSeconds.get();
            case PULSO -> c.pulseSeconds.get();
        };
    }

    /** La técnica devorada y los usos que quedan. */
    private static void stolen(GuiGraphics g, Minecraft mc, INenCapability cap, int cx, int cy) {
        HatsuTechnique tech = HatsuRegistry.get(cap.innate().devoured());
        if (tech == null) return;
        String text = Component.translatable(tech.nameKey()).getString() + " x" + cap.innate().devouredUses();
        g.drawString(mc.font, text, cx + R + 4, cy - 4, InnateAbility.DEVORADOR.color(), true);
    }

    private static void pulse(GuiGraphics g, Minecraft mc, INenCapability cap, DeltaTracker delta) {
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        int gold = InnateAbility.PULSO.color();
        if (!Innate.isPulseReady(cap)) {
            float left = cap.getHatsuCooldown(Innate.REST) / (float) Math.max(1.0, Innate.value(cap, 2) * 20);
            NenUI.arc(g, cx, cy, AIM + 1, 1, 0.0F, 1.0F - Mth.clamp(left, 0.0F, 1.0F), NenUI.withAlpha(gold, 90));
            return;
        }
        int period = NenConfig.COMMON.pulsePeriod.get();
        long time = mc.level.getGameTime();
        float phase = Math.floorMod(time, (long) period) + delta.getGameTimeDeltaPartialTick(false);
        boolean onBeat = Innate.beatDistance(time) <= Innate.value(cap, 0);
        int r = AIM + Math.round(REACH * (1.0F - phase / period));
        NenUI.ring(g, cx, cy, AIM, 1, NenUI.withAlpha(gold, onBeat ? 255 : 70));
        NenUI.ring(g, cx, cy, r, 1, onBeat ? 0xFFFFFFFF : NenUI.withAlpha(gold, 60 + Math.round(120 * phase / period)));
    }
}
