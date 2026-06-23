package com.myhunterxh.client.hud;

import com.myhunterxh.client.ui.NenUI;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;

/**
 * Capa de render del feedback: destellos de bordes y toasts emergentes en la parte
 * superior-central de la pantalla. El estado lo gestiona {@link NenFeedback}.
 */
public final class NenFeedbackOverlay implements LayeredDraw.Layer {

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        float partial = delta.getGameTimeDeltaPartialTick(false);

        // --- destellos de bordes ---
        for (NenFeedback.Flare f : NenFeedback.FLARES) {
            float age = f.age + partial;
            float life = f.life;
            // Sube rápido al pico y luego cae.
            float env = age < life * 0.25f
                    ? age / (life * 0.25f)
                    : 1f - (age - life * 0.25f) / (life * 0.75f);
            env = Math.max(0f, Math.min(1f, env));
            int alpha = (int) (f.peakAlpha * env);
            if (alpha <= 1) continue;
            NenHudRenderer.edgeVignette(g, NenUI.withAlpha(f.rgb, alpha), f.band);
        }

        // --- toasts ---
        Font font = mc.font;
        int cxScreen = g.guiWidth() / 2;
        int y = 22;
        for (NenFeedback.Toast t : NenFeedback.TOASTS) {
            float age = t.age + partial;
            float life = t.life;
            float fade = age < 5f ? age / 5f
                    : (age > life - 10f ? (life - age) / 10f : 1f);
            fade = Math.max(0f, Math.min(1f, fade));
            int a = (int) (255 * fade);
            if (a <= 4) { y += 18; continue; }

            int slideY = y - (int) ((1f - fade) * 6f); // entra deslizando hacia abajo
            int w = font.width(t.text) + 18;
            int x = cxScreen - w / 2;

            NenUI.panel(g, x, slideY, w, 15,
                    NenUI.withAlpha(0x101012, (int) (0.9f * a)),
                    NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, a));
            // acento de color a la izquierda
            g.fill(x + 1, slideY + 1, x + 3, slideY + 14, NenUI.withAlpha(t.color & 0xFFFFFF, a));
            g.drawString(font, t.text, x + 9, slideY + 4,
                    NenUI.withAlpha(t.color & 0xFFFFFF, a), true);
            y += 19;
        }

        // --- banner épico central (desbloqueo de Hatsu-paraguas) ---
        if (NenFeedback.epicText != null) {
            float age = NenFeedback.epicAge + partial;
            float life = NenFeedback.EPIC_LIFE;
            float fade = age < 10f ? age / 10f
                    : (age > life - 20f ? (life - age) / 20f : 1f);
            fade = Math.max(0f, Math.min(1f, fade));
            int a = (int) (255 * fade);
            if (a > 4) {
                int accent = NenFeedback.epicColor & 0xFFFFFF;
                String heading = "✦ NUEVO HATSU ✦";
                String name = NenFeedback.epicText;
                int bannerW = Math.max(font.width(heading), (int) (font.width(name) * 1.8f)) + 40;
                int bannerH = 44;
                int bx = cxScreen - bannerW / 2;
                int by = (int) (g.guiHeight() * 0.30f);
                NenUI.panel(g, bx, by, bannerW, bannerH,
                        NenUI.withAlpha(0x0A0A0C, (int) (0.92f * a)),
                        NenUI.withAlpha(accent, a));
                g.drawString(font, heading, cxScreen - font.width(heading) / 2, by + 7,
                        NenUI.withAlpha(0xFFD23C, a), true);
                g.pose().pushPose();
                g.pose().translate(cxScreen, by + 20, 0);
                g.pose().scale(1.8f, 1.8f, 1.0f);
                g.drawString(font, name, -font.width(name) / 2, 0,
                        NenUI.withAlpha(accent, a), true);
                g.pose().popPose();
            }
        }
    }
}
