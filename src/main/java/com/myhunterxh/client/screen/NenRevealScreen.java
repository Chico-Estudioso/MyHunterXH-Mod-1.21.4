package com.myhunterxh.client.screen;

import com.myhunterxh.nen.NenType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Pantalla de revelacion del tipo de Nen (Copa con Hoja). Muestra el tipo descubierto,
 * su color y su texto de flavor. La animacion de la copa/hoja se ampliara en una fase
 * posterior; aqui se presenta la informacion del tipo.
 */
public class NenRevealScreen extends Screen {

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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int cx = this.width / 2;
        int color = 0xFF000000 | type.getColor();

        graphics.drawCenteredString(this.font,
                Component.literal("Tu tipo de Nen"), cx, 40, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font,
                Component.literal(type.getDisplayName().toUpperCase()), cx, 70, color);

        // "Copa" con el agua del color del tipo (representacion simple).
        int cupW = 60, cupH = 40;
        int cupX = cx - cupW / 2;
        int cupY = 95;
        int waterLevel = (int) (cupH * Math.min(1.0F, ticks / 40.0F));
        graphics.fill(cupX, cupY, cupX + cupW, cupY + cupH, 0x33FFFFFF);
        graphics.fill(cupX, cupY + (cupH - waterLevel), cupX + cupW, cupY + cupH, color);

        graphics.drawCenteredString(this.font,
                Component.literal(type.getFlavor()), cx, cupY + cupH + 20, 0xFFCCCCCC);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
