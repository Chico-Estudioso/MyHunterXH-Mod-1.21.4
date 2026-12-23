package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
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

    /** True mientras se dibujan los botones: ahí el fondo ya no toca. */
    private boolean widgetsOnly;

    /**
     * Solo los botones y campos. Vanilla volvería a pintar aquí el fondo, y como el nuestro es opaco taparía todo lo
     * dibujado antes: la pantalla se quedaba en negro con cuatro textos sueltos. El fondo lo pone cada pantalla al
     * principio de su {@code render}.
     */
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        widgetsOnly = true;
        super.render(g, mouseX, mouseY, partialTick);
        widgetsOnly = false;
        // Los botones de piedra de vanilla desentonaban: aquí se repintan todos con el estilo del mod.
        for (var child : children()) {
            if (child.getClass() == Button.class && ((Button) child).visible) {
                Button b = (Button) child;
                NenUI.button(g, this.font, b.getMessage(), b.getX(), b.getY(), b.getWidth(), b.getHeight(), b.active,
                        b.isHoveredOrFocused());
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Fondo opaco propio, SIN el desenfoque de menú de vanilla (ver javadoc de la clase).
        if (!widgetsOnly) NenUI.screenBackdrop(g, this.width, this.height);
    }

    // ── Botón de "volver / atrás" reutilizable ─────────────────────────────────
    // Chip pulsable con resaltado al pasar el ratón. Toda GUI del mod debería tener uno (volver al
    // padre) o un "Cerrar". El screen decide la acción (setScreen(padre) o onClose) en mouseClicked.

    /** Ancho del chip para una etiqueta dada (para colocarlo). */
    protected int backChipWidth(String label) {
        return this.font.width(label) + 8;
    }

    /** Dibuja el chip de volver/atrás en (x, y). Alto fijo 13 px. */
    protected void drawBackChip(GuiGraphics g, int x, int y, int mouseX, int mouseY, String label) {
        int w = backChipWidth(label);
        boolean hover = inBackChip(mouseX, mouseY, x, y, label);
        g.fill(x, y, x + w, y + 13, hover ? 0xFF2A2416 : 0xFF1A1626);
        g.fill(x, y + 12, x + w, y + 13, hover ? 0xFFFFD23C : 0xFFB8860B);
        g.drawString(this.font, label, x + 4, y + 3, hover ? 0xFFFFD23C : 0xFFCCCCDD, false);
    }

    /** Hit-test del chip de volver/atrás dibujado en (x, y) con esa etiqueta. */
    protected boolean inBackChip(double mx, double my, int x, int y, String label) {
        int w = backChipWidth(label);
        return mx >= x && mx < x + w && my >= y && my < y + 13;
    }
}
