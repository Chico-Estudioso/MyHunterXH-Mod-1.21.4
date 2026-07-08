package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.NenType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Pantalla de revelación del tipo de Nen (Copa con Hoja). Muestra el tipo descubierto
 * con una animación dramática: oscurecimiento, orbe creciente del color del tipo,
 * nombre del tipo con glow y texto de flavor.
 */
public class NenRevealScreen extends NenScreen {

    private final NenType type;
    private int ticks;

    public NenRevealScreen(NenType type) {
        super(Component.translatable("screen.myhunterxh.nen_reveal"));
        this.type = type;
    }

    @Override
    protected void init() {
        int bw = 120;
        addRenderableWidget(Button.builder(Component.literal("Continuar"), b -> onClose())
                .bounds(this.width / 2 - bw / 2, this.height - 40, bw, 20)
                .build());
    }

    @Override
    public void tick() {
        ticks++;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        // Fondo negro que se desvanece lentamente
        float progress = Math.min(1f, ticks / 60f); // 0→1 en 3 s
        int bgAlpha = (int) (200 + 55 * progress);
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), NenUI.withAlpha(0x000000, bgAlpha));

        int cx = this.width / 2;
        int cy = this.height / 2 - 10;
        int typeRgb = type.getColor();
        int typeColor = 0xFF000000 | typeRgb;
        int[] grad = NenUI.auraGradient(type);

        // Orbe que emerge del centro
        int maxR = 55;
        int orbR = (int) (maxR * Math.min(1f, ticks / 40f));

        if (orbR > 2) {
            // Glow exterior pulsante
            float pulse = 0.5f + 0.5f * (float) Math.sin(ticks * 0.18);
            NenUI.glow(g, cx, cy, orbR, typeRgb, (int) (30 + 40 * pulse), 5);
            // Orbe lleno (revelación instantánea)
            NenUI.orbGauge(g, cx, cy, orbR, 1f, grad, NenUI.withAlpha(0x050508, 0xCC));
            NenUI.ring(g, cx, cy, orbR + 1, 2, NenUI.withAlpha(NenUI.GOLD & 0xFFFFFF,
                    (int)(255 * Math.min(1f, ticks / 50f))));
        }

        // Viñeta de bordes del color del tipo
        if (progress > 0.2f) {
            int vAlpha = (int) (0x44 * Math.min(1f, (progress - 0.2f) / 0.4f));
            NenUI.ring(g, cx, cy, 1, 1, 0); // dummy
            g.fillGradient(0, 0, g.guiWidth(), 40, NenUI.withAlpha(typeRgb, vAlpha), 0);
            g.fillGradient(0, g.guiHeight() - 40, g.guiWidth(), g.guiHeight(),
                    0, NenUI.withAlpha(typeRgb, vAlpha));
        }

        // Título "Tu tipo de Nen" (se desvanece hacia arriba)
        int titleA = (int) (255 * Math.min(1f, ticks / 30f));
        g.drawCenteredString(this.font, Component.literal("Tu tipo de Nen"),
                cx, cy - orbR - 28, NenUI.withAlpha(0xFFFFFF, titleA));

        // Nombre del tipo con flash de entrada
        if (ticks > 20) {
            float nameProgress = Math.min(1f, (ticks - 20) / 25f);
            int nameA = (int) (255 * nameProgress);
            String typeName = type.getDisplayName().toUpperCase();
            // Sombra
            g.drawCenteredString(this.font, Component.literal(typeName),
                    cx + 1, cy + orbR + 12 + 1, NenUI.withAlpha(0x000000, nameA / 2));
            g.drawCenteredString(this.font, Component.literal(typeName),
                    cx, cy + orbR + 12, NenUI.withAlpha(typeRgb, nameA));
        }

        // Flavor text
        if (ticks > 45) {
            int flavorA = (int) (200 * Math.min(1f, (ticks - 45) / 20f));
            g.drawCenteredString(this.font, Component.literal(type.getFlavor()),
                    cx, cy + orbR + 28, NenUI.withAlpha(0xCCCCCC, flavorA));
        }

        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
