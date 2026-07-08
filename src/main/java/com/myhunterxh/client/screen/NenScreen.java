package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Base de todas las pantallas propias del mod.
 *
 * <p><b>REGLA CONSTANTE — sin desenfoque de menú.</b> El desenfoque de fondo de menú
 * (ajuste de accesibilidad {@code menuBackgroundBlurriness}) rompe el render 3D dentro de
 * las GUIs en algunas configuraciones (la GUI "no se ve"). Por eso sustituimos el
 * {@link Screen#renderBackground} de vanilla —que es quien aplica ese desenfoque— por un
 * fondo <b>100% opaco</b> propio ({@link NenUI#screenBackdrop}): nunca se invoca el paso de
 * blur, así que el 3D (modelos, entidades, orbes...) siempre se dibuja correctamente.
 *
 * <p>Como las pantallas ya llaman a {@code this.renderBackground(g, mouseX, mouseY, partial)}
 * al principio de su {@code render}, con solo extender esta clase heredan la regla sin más
 * cambios. <b>Toda GUI nueva del mod debe extender {@code NenScreen}.</b>
 */
public abstract class NenScreen extends Screen {

    protected NenScreen(Component title) {
        super(title);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Fondo opaco propio, SIN el desenfoque de menú de vanilla (ver javadoc de la clase).
        NenUI.screenBackdrop(g, this.width, this.height);
    }
}
