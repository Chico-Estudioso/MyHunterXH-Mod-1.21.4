package com.myhunterxh.client.ui;

import com.myhunterxh.nen.NenType;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Toolkit de dibujo para la UI del Nen (todo code-drawn, sin texturas).
 * Provee primitivas con estética Hunter x Hunter: gradientes de aura, orbes
 * circulares, anillos/arcos de cooldown, glow suave y paneles redondeados con
 * borde dorado. Compartido por HUD y pantallas para mantener coherencia visual.
 */
public final class NenUI {

    private NenUI() {}

    /** Oro de la "licencia de cazador", usado en bordes y títulos. */
    public static final int GOLD        = 0xFFE8C24A;
    public static final int GOLD_DARK   = 0xFF8A6E1E;
    public static final int PANEL_BG    = 0xE6101012;
    public static final int PANEL_BG_HI = 0xE61C1C22;
    /** Fondo OPACO para pantallas a fondo completo (degradado vertical). */
    public static final int SCREEN_BG_TOP = 0xFF16161D;
    public static final int SCREEN_BG_BOT = 0xFF0B0B0F;

    // ── color helpers ───────────────────────────────────────────────────────

    public static int withAlpha(int rgb, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0x00FFFFFF);
    }

    public static int alphaOf(int argb) {
        return (argb >>> 24) & 0xFF;
    }

    /** Interpola linealmente entre dos colores ARGB. */
    public static int lerp(int ca, int cb, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((ca >>> 24) & 0xFF) + (((cb >>> 24) & 0xFF) - ((ca >>> 24) & 0xFF)) * t);
        int r = (int) (((ca >>> 16) & 0xFF) + (((cb >>> 16) & 0xFF) - ((ca >>> 16) & 0xFF)) * t);
        int g = (int) (((ca >>> 8) & 0xFF)  + (((cb >>> 8) & 0xFF)  - ((ca >>> 8) & 0xFF)) * t);
        int b = (int) ((ca & 0xFF)          + ((cb & 0xFF)          - (ca & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Gradiente de aura por tipo: {oscuro (base/fondo del orbe), brillante (cresta)}. */
    public static int[] auraGradient(NenType type) {
        return switch (type) {
            case ENHANCER    -> new int[]{0xFFB8860B, 0xFFFFE55C};
            case TRANSMUTER  -> new int[]{0xFF0A4DA6, 0xFF5FC8FF};
            case EMITTER     -> new int[]{0xFF8B0000, 0xFFFF5A3C};
            case CONJURER    -> new int[]{0xFF1E7A1E, 0xFF7CFF6B};
            case MANIPULATOR -> new int[]{0xFF5B1F9E, 0xFFC97BFF};
            case SPECIALIST  -> new int[]{0xFFB81E74, 0xFFFF9AD5};
            case UNKNOWN     -> new int[]{0xFF6A6A6A, 0xFFFFFFFF};
        };
    }

    // ── círculos / orbe ───────────────────────────────────────────────────────

    /** Disco macizo de un color (span por fila, pocos draws). */
    public static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int y = -r; y <= r; y++) {
            int half = (int) Math.round(Math.sqrt((double) r * r - (double) y * y));
            g.fill(cx - half, cy + y, cx + half + 1, cy + y + 1, color);
        }
    }

    /**
     * Orbe de aura: fondo oscuro + relleno vertical con gradiente según {@code ratio}
     * (0 vacío abajo, 1 lleno). {@code gradient} = [color base, color cresta].
     */
    public static void orbGauge(GuiGraphics g, int cx, int cy, int r, float ratio,
                                int[] gradient, int bgColor) {
        ratio = Math.max(0f, Math.min(1f, ratio));
        float fillTop = cy + r - 2f * r * ratio; // por encima de esto: vacío
        for (int y = -r; y <= r; y++) {
            int yy = cy + y;
            int half = (int) Math.round(Math.sqrt((double) r * r - (double) y * y));
            int x1 = cx - half, x2 = cx + half + 1;
            g.fill(x1, yy, x2, yy + 1, bgColor); // fondo
            if (yy >= fillTop) {
                float t = (cy + r - yy) / (2f * r); // 0 abajo, 1 arriba
                g.fill(x1, yy, x2, yy + 1, lerp(gradient[0], gradient[1], t));
            }
        }
    }

    /** Anillo (annulus) completo del color dado. */
    public static void ring(GuiGraphics g, int cx, int cy, int rOuter, int thickness, int color) {
        arc(g, cx, cy, rOuter, thickness, 0f, 1f, color);
    }

    /**
     * Arco de annulus desde {@code fromFrac} a {@code toFrac} (0 arriba, sentido horario,
     * fracción de la circunferencia 0–1). Útil para barridos de cooldown.
     */
    public static void arc(GuiGraphics g, int cx, int cy, int rOuter, int thickness,
                           float fromFrac, float toFrac, int color) {
        int rInner = rOuter - thickness;
        int r2o = rOuter * rOuter;
        int r2i = rInner * rInner;
        for (int y = -rOuter; y <= rOuter; y++) {
            for (int x = -rOuter; x <= rOuter; x++) {
                int d2 = x * x + y * y;
                if (d2 > r2o || d2 < r2i) continue;
                double ang = Math.atan2(x, -y); // 0 arriba, horario
                float frac = (float) (ang / (2 * Math.PI));
                if (frac < 0) frac += 1f;
                if (frac >= fromFrac && frac <= toFrac) {
                    g.fill(cx + x, cy + y, cx + x + 1, cy + y + 1, color);
                }
            }
        }
    }

    /** Halo suave: varias capas de disco translúcido decreciente. */
    public static void glow(GuiGraphics g, int cx, int cy, int r, int rgb, int maxAlpha, int layers) {
        for (int i = layers; i >= 1; i--) {
            int rr = r + i;
            int a = maxAlpha * i / (layers * layers); // cae rápido hacia fuera
            disc(g, cx, cy, rr, withAlpha(rgb, a));
        }
    }

    // ── paneles ────────────────────────────────────────────────────────────────

    /** Panel redondeado (esquinas recortadas) con relleno y borde. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h, int bg, int border) {
        int x2 = x + w, y2 = y + h;
        // relleno con esquinas mordidas (1px)
        g.fill(x + 1, y, x2 - 1, y2, bg);
        g.fill(x, y + 1, x2, y2 - 1, bg);
        // borde superior/inferior
        g.fill(x + 1, y, x2 - 1, y + 1, border);
        g.fill(x + 1, y2 - 1, x2 - 1, y2, border);
        // borde izq/der
        g.fill(x, y + 1, x + 1, y2 - 1, border);
        g.fill(x2 - 1, y + 1, x2, y2 - 1, border);
    }

    /**
     * Panel OPACO para pantallas a fondo completo. A diferencia de {@link #panel}
     * (translúcido, pensado para el HUD superpuesto al mundo), su fondo es totalmente
     * opaco con un degradado vertical sutil: así el desenfoque del mundo que dibuja
     * {@code renderBackground} no se cuela a través del panel y emborrona el texto.
     * Mismo marco dorado que {@link #panel} para mantener coherencia visual.
     */
    public static void screenPanel(GuiGraphics g, int x, int y, int w, int h, int border) {
        int x2 = x + w, y2 = y + h;
        // fondo opaco con esquinas mordidas (1px) y degradado vertical
        g.fillGradient(x + 1, y, x2 - 1, y2, SCREEN_BG_TOP, SCREEN_BG_BOT);
        g.fillGradient(x, y + 1, x2, y2 - 1, SCREEN_BG_TOP, SCREEN_BG_BOT);
        // borde superior/inferior
        g.fill(x + 1, y, x2 - 1, y + 1, border);
        g.fill(x + 1, y2 - 1, x2 - 1, y2, border);
        // borde izq/der
        g.fill(x, y + 1, x + 1, y2 - 1, border);
        g.fill(x2 - 1, y + 1, x2, y2 - 1, border);
    }

    /** Banner de cabecera con degradado dorado (para títulos de pantallas). */
    public static void headerBanner(GuiGraphics g, int x, int y, int w, int h) {
        g.fillGradient(x, y, x + w, y + h, PANEL_BG_HI, PANEL_BG);
        g.fill(x, y + h - 1, x + w, y + h, GOLD);          // subrayado dorado
        g.fill(x, y, x + w, y + 1, withAlpha(GOLD, 90));   // brillo superior
    }

    /**
     * Fondo de pantalla NÍTIDO: degradado oscuro plano que sustituye al
     * {@code renderBackground} de vanilla (que desenfoca el mundo y hace que la UI
     * parezca borrosa). Las pantallas del mod lo usan para verse limpias y crujientes.
     */
    public static void screenBackdrop(GuiGraphics g, int width, int height) {
        g.fillGradient(0, 0, width, height, 0xD8070709, 0xEC050507);
    }

    /**
     * Panel "carta" TOTALMENTE OPACO con borde dorado y cabecera, dibujado con
     * {@link GuiGraphics#fill} (color sólido, sin gradiente ni transparencia) igual que el
     * Árbol de Hatsu. Al ser 100% opaco, el texto que se pinte encima se ve nítido y no se
     * cuela el mundo por detrás (que era lo que oscurecía/emborronaba las cartas antiguas).
     * El llamante dibuja el título dentro de la cabecera (los primeros ~20px).
     */
    public static void cardPanel(GuiGraphics g, int x, int y, int w, int h) {
        int x2 = x + w, y2 = y + h;
        g.fill(x - 1, y - 1, x2 + 1, y2 + 1, 0xFFB8860B); // borde dorado
        g.fill(x, y, x2, y2, 0xFF0C0A12);                 // fondo opaco
        g.fill(x, y, x2, y + 20, 0xFF181020);             // cabecera
        g.fill(x, y + 20, x2, y + 21, 0xFFFFD23C);        // subrayado dorado
    }
}
