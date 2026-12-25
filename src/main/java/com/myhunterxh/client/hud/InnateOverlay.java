package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.NenKeyMappings;
import com.myhunterxh.client.fusion.FusionBar;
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
                || cap == null) return;
        if (cap.fusion().pair() != null) {
            if (!cap.fusion().isFused()) FusionBar.ring(g, mc.font, cap.fusion(), g.guiWidth() / 2 + 122, g.guiHeight() - 12, R);
            return;
        }
        if (cap.innate().build() == null) return;
        InnateAbility ability = cap.innate().ability();
        boolean works = Innate.blocked(mc.player, cap) == null;

        int cx = g.guiWidth() / 2 + 122, cy = g.guiHeight() - 12;
        int color = works ? ability.color() : 0xFF6A6676;
        int left = cap.getHatsuCooldown(Innate.COOLDOWN);
        NenUI.disc(g, cx, cy, R, 0xB0100E18);
        if (left > 0) {
            NenUI.ring(g, cx, cy, R, 2, 0xFF3A3648);
            NenUI.arc(g, cx, cy, R, 2, 0.0F, 1.0F - Mth.clamp(left / (float) Math.max(1, total(ability, cap)), 0.0F, 1.0F), color);
            g.drawCenteredString(mc.font, String.valueOf((left + 19) / 20), cx, cy - 4, 0xFFB0B0C0);
        } else {
            NenUI.ring(g, cx, cy, R, 2, color);
            g.drawCenteredString(mc.font, NenKeyMappings.INNATE.getTranslatedKeyMessage(), cx, cy - 4, works ? 0xFFFFFFFF : 0xFF8A8698);
        }
        switch (ability) {
            case DEVORADOR -> kept(g, mc, ability, cap.innate().devoured(), " x" + cap.innate().devouredUses(), cx, cy);
            case LADRONA -> kept(g, mc, ability, cap.innate().stolen(), "", cx, cy);
            case OJOS -> {
                // Un segundo aro: lo que queda de ojos encendidos.
                float lit = cap.getHatsuCooldown(Innate.EYES) / (float) Math.max(1.0, Innate.value(cap, 0) * 20);
                if (lit > 0) NenUI.arc(g, cx, cy, R + 3, 2, 0.0F, Math.min(1.0F, lit), ability.color());
                if (cap.innate().burn() > 0) g.drawString(mc.font, "-" + Math.round(cap.innate().burn()) + "% ♥", cx + R + 6, cy - 4, ability.color(), true);
            }
            case HILO -> {
                int knot = cap.getHatsuCooldown(Innate.KNOT);
                g.drawString(mc.font, knot > 0 ? Component.translatable("innate.myhunterxh.hilo.knot_in", (knot + 1199) / 1200)
                        : Component.translatable("innate.myhunterxh.hilo.knot"), cx + R + 4, cy - 4, knot > 0 ? 0xFF8A8698 : ability.color(), true);
            }
            default -> {}
        }
        if (ability == InnateAbility.PULSO && works && mc.screen == null) pulse(g, mc, cap, delta);
    }

    private static int total(InnateAbility ability, INenCapability cap) {
        NenConfig c = NenConfig.COMMON;
        return 20 * switch (ability) {
            case DEVORADOR -> c.devourSeconds.get();
            case ELEMENTO -> c.elementSeconds.get();
            case PULSO -> c.pulseSeconds.get();
            case OJOS -> c.eyesSeconds.get();
            case LADRONA -> {
                HatsuTechnique tech = HatsuRegistry.get(cap.innate().stolen());
                yield Math.max(c.thiefSeconds.get(), tech == null ? 0 : tech.cooldownTicks() / 20);
            }
            case HILO -> c.threadSeconds.get();
            case SANGRE -> c.shadowSeconds.get();
        };
    }

    /** La técnica ajena que se guarda. */
    private static void kept(GuiGraphics g, Minecraft mc, InnateAbility ability, String id, String uses, int cx, int cy) {
        HatsuTechnique tech = HatsuRegistry.get(id);
        if (tech != null) g.drawString(mc.font, Component.translatable(tech.nameKey()).getString() + uses, cx + R + 4, cy - 4, ability.color(), true);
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
