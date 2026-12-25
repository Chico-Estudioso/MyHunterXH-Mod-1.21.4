package com.myhunterxh.client.screen;

import com.mojang.math.Axis;
import com.myhunterxh.client.ui.NenUI;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.List;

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

    // ── Los colores de todas las pantallas ─────────────────────────────────────
    protected static final int GOLD = 0xFFFFD23C;
    protected static final int EDGE = 0xFFB8860B;
    protected static final int TEXT = 0xFFE4E4EE;
    protected static final int DIM = 0xFF9A9AAC;
    protected static final int OFF = 0xFF62626E;
    protected static final int GOOD = 0xFF8FE6A0;
    protected static final int BAD = 0xFFFF7A70;
    protected static final int CELL = 0xFF1A1622;
    protected static final int CELL_ON = 0xFF2A2440;
    protected static final int TAB_ON = 0xFF3A2E12;
    protected static final int STAGE = 0xFF0E1120;

    /** Donde empieza el contenido, debajo de la cabecera de {@link #frame}: deja un respiro con la línea dorada. */
    protected static final int HEAD = 25;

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

    // ── Piezas comunes ─────────────────────────────────────────────────────────

    /** Un botón: dónde está, si se puede pulsar y qué hace. */
    protected record Act(Component label, int x, int y, int w, int h, boolean active, Runnable run) {}

    /** Los botones de la pantalla ahora mismo. Se dibujan con {@link #drawActs} y se pulsan con {@link #press}. */
    protected List<Act> acts() { return List.of(); }

    protected void drawActs(GuiGraphics g, int mouseX, int mouseY) {
        for (Act a : acts()) {
            NenUI.button(g, this.font, a.label(), a.x(), a.y(), a.w(), a.h(), a.active(),
                    hit(mouseX, mouseY, a.x(), a.y(), a.w(), a.h()));
        }
    }

    protected boolean press(double mx, double my) {
        for (Act a : acts()) {
            if (!a.active() || !hit(mx, my, a.x(), a.y(), a.w(), a.h())) continue;
            click();
            a.run().run();
            return true;
        }
        return false;
    }

    protected void click() {
        if (this.minecraft != null) this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    protected static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    protected static String closeLabel() { return Component.translatable("bank.myhunterxh.close").getString(); }

    /** Panel, título centrado y el botón de volver con el texto que se le diga. */
    protected void frame(GuiGraphics g, int l, int t, int w, int h, Component name, String back, int mouseX, int mouseY) {
        NenUI.cardPanel(g, l, t, w, h);
        g.drawCenteredString(this.font, name, l + w / 2, t + 6, GOLD);
        drawBackChip(g, l + 6, t + 3, mouseX, mouseY, back);
    }

    /** Celda oscura con el filo izquierdo de color. */
    protected static void cell(GuiGraphics g, int x, int y, int w, int h, boolean on, boolean hover, int accent) {
        g.fill(x, y, x + w, y + h, on || hover ? CELL_ON : CELL);
        g.fill(x, y, x + 2, y + h, accent);
    }

    /** El hueco donde se enseña algo en grande: un fondo oscuro iluminado desde abajo. */
    protected static void stage(GuiGraphics g, int x, int y, int w, int h, int rgb) {
        g.fill(x, y, x + w, y + h, STAGE);
        g.fillGradient(x, y + h / 3, x + w, y + h, rgb & 0x00FFFFFF, NenUI.withAlpha(rgb, 0x50));
        g.fill(x, y + h - 1, x + w, y + h, 0xFF000000 | rgb);
    }

    protected static void bar(GuiGraphics g, int x, int y, int w, int h, float part, int color) {
        g.fill(x, y, x + w, y + h, 0xFF2C2838);
        g.fill(x, y, x + Math.round(w * Math.max(0, Math.min(1, part))), y + h, color);
    }

    /** Pestañas repartidas a lo ancho. */
    protected void tabs(GuiGraphics g, List<Component> names, int on, int x, int y, int w, int mouseX, int mouseY) {
        int each = w / names.size();
        for (int i = 0; i < names.size(); i++) {
            int tx = x + i * each;
            boolean hover = hit(mouseX, mouseY, tx, y, each - 2, 14);
            g.fill(tx, y, tx + each - 2, y + 14, i == on ? TAB_ON : CELL);
            g.fill(tx, y, tx + each - 2, y + 1, i == on ? GOLD : EDGE);
            Component name = names.get(i);
            int room = each - 6, tw = Math.min(room, this.font.width(name));
            NenUI.fitText(g, this.font, name, tx + (each - 2 - tw) / 2, y + 4, room, i == on ? GOLD : hover ? TEXT : DIM);
        }
    }

    protected static int tabAt(int count, int x, int y, int w, double mx, double my) {
        int each = w / count;
        for (int i = 0; i < count; i++) if (hit(mx, my, x + i * each, y, each - 2, 14)) return i;
        return -1;
    }

    /** Texto en varias líneas; si no cabe en {@code max}, acaba en puntos suspensivos. Devuelve la altura siguiente. */
    protected int lines(GuiGraphics g, Component text, int x, int y, int w, int max, int color) {
        List<FormattedText> all = this.font.getSplitter().splitLines(text, w, text.getStyle());
        for (int i = 0; i < Math.min(max, all.size()); i++) {
            FormattedText line = all.get(i);
            if (i == max - 1 && all.size() > max) line = FormattedText.of(line.getString().stripTrailing() + "…");
            g.drawString(this.font, Language.getInstance().getVisualOrder(line), x, y, color, false);
            y += 10;
        }
        return y;
    }

    /** Una línea de lo que hace falta: marca, qué es y la cuenta a la derecha. Devuelve la altura siguiente. */
    protected int need(GuiGraphics g, Component what, String amount, boolean met, int x, int y, int w) {
        int right = this.font.width(amount);
        g.drawString(this.font, met ? "✔" : "✘", x, y, met ? GOOD : BAD, false);
        NenUI.fitText(g, this.font, what, x + 11, y, w - 15 - right, met ? DIM : TEXT);
        g.drawString(this.font, amount, x + w - right, y, met ? GOOD : BAD, false);
        return y + 11;
    }

    /** Un objeto dibujado al tamaño que se quiera ({@code size} en píxeles), con su cantidad si pasa de uno. */
    protected static void item(GuiGraphics g, ItemStack stack, int x, int y, int size) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size / 16.0F, size / 16.0F, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    /** Un objeto grande que se balancea despacio, con un halo detrás. */
    protected static void showcase(GuiGraphics g, ItemStack stack, int cx, int cy, int size, int rgb) {
        NenUI.glow(g, cx, cy, size * 2 / 5, rgb, 70, 7);
        float time = Util.getMillis() % 6000 / 6000.0F * (float) (Math.PI * 2);
        g.pose().pushPose();
        g.pose().translate(cx, cy + Math.sin(time * 2) * 1.5, 150);
        g.pose().scale(size / 16.0F, size / 16.0F, size / 16.0F);
        g.pose().mulPose(Axis.YP.rotationDegrees((float) Math.sin(time) * 28));
        g.pose().translate(-8, -8, -150);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
