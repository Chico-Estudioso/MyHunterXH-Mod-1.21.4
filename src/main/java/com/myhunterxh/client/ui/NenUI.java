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

    // ── radar (hexágono de atributos) ─────────────────────────────────────────

    private static double radarX(int i, double r) { return r * Math.sin(i * Math.PI / 3.0); }
    private static double radarY(int i, double r) { return -r * Math.cos(i * Math.PI / 3.0); }

    /** Posición en pantalla del vértice {@code i} (0 arriba, sentido horario) a distancia {@code r} del centro. */
    public static int radarVertexX(int cx, int i, double r) { return cx + (int) Math.round(radarX(i, r)); }
    public static int radarVertexY(int cy, int i, double r) { return cy + (int) Math.round(radarY(i, r)); }

    /** Rejilla del hexágono: anillos concéntricos y los seis ejes. */
    public static void radarGrid(GuiGraphics g, int cx, int cy, int r, int rings, int ringColor, int axisColor) {
        for (int i = 0; i < 6; i++) {
            line(g, cx, cy, radarVertexX(cx, i, r), radarVertexY(cy, i, r), axisColor);
        }
        for (int k = 1; k <= rings; k++) {
            double rr = r * k / (double) rings;
            for (int i = 0; i < 6; i++) {
                line(g, radarVertexX(cx, i, rr), radarVertexY(cy, i, rr),
                        radarVertexX(cx, i + 1, rr), radarVertexY(cy, i + 1, rr), ringColor);
            }
        }
    }

    /** Silueta rellena de seis valores: 0 el centro, 100 el borde de la rejilla; más de 100 se sale. Uno negativo (no se conoce) va al centro. */
    public static void radarShape(GuiGraphics g, int cx, int cy, int r, int[] values, int fill, int outline) {
        double[] xs = new double[6];
        double[] ys = new double[6];
        int reach = r;
        for (int i = 0; i < 6; i++) {
            double d = r * Math.max(0, values[i]) / 100.0;
            reach = Math.max(reach, (int) Math.ceil(d));
            xs[i] = cx + 0.5 + radarX(i, d);
            ys[i] = cy + 0.5 + radarY(i, d);
        }
        // Relleno por filas: en cada una, los cortes con los lados van por parejas (entra, sale).
        double[] cuts = new double[6];
        for (int y = cy - reach; y <= cy + reach; y++) {
            double line = y + 0.5;
            int n = 0;
            for (int i = 0; i < 6; i++) {
                int j = (i + 1) % 6;
                if ((ys[i] <= line) == (ys[j] <= line)) continue;
                cuts[n++] = xs[i] + (line - ys[i]) / (ys[j] - ys[i]) * (xs[j] - xs[i]);
            }
            java.util.Arrays.sort(cuts, 0, n);
            for (int k = 0; k + 1 < n; k += 2) {
                int x1 = (int) Math.round(cuts[k]);
                int x2 = (int) Math.round(cuts[k + 1]);
                if (x2 > x1) g.fill(x1, y, x2, y + 1, fill);
            }
        }
        for (int i = 0; i < 6; i++) {
            int j = (i + 1) % 6;
            line(g, (int) Math.floor(xs[i]), (int) Math.floor(ys[i]),
                    (int) Math.floor(xs[j]), (int) Math.floor(ys[j]), outline);
        }
    }

    /** Línea de 1 px (Bresenham), juntando los tramos horizontales en un solo rectángulo. */
    public static void line(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        if (x1 < x0) {
            int t = x0; x0 = x1; x1 = t;
            t = y0; y0 = y1; y1 = t;
        }
        int dx = x1 - x0;
        int dy = -Math.abs(y1 - y0);
        int sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        int runStart = x0;
        while (x0 != x1 || y0 != y1) {
            int e2 = 2 * err;
            int px = x0;
            if (e2 >= dy) { err += dy; x0++; }
            if (e2 <= dx) {
                g.fill(runStart, y0, px + 1, y0 + 1, color);
                err += dx;
                y0 += sy;
                runStart = x0;
            }
        }
        g.fill(runStart, y0, x0 + 1, y0 + 1, color);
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
     * Fondo de pantalla NÍTIDO y TOTALMENTE OPACO (sin desenfoque ni transparencia): un relleno
     * plano oscuro que sustituye al {@code renderBackground} de vanilla (que desenfoca el mundo).
     * Al ser 100% opaco no se cuela nada del mundo por detrás, así que el texto se ve crujiente.
     */
    public static void screenBackdrop(GuiGraphics g, int width, int height) {
        g.fill(0, 0, width, height, 0xFF0A0A0C);
    }

    /**
     * Panel "carta" dibujado EXACTAMENTE como el Árbol de Hatsu (la pantalla densa que se ve
     * nítida): borde dorado + fondo 100% opaco + cabecera, todo con {@link GuiGraphics#fill}
     * (color sólido, sin gradiente ni transparencia). Debe usarse junto con
     * {@code this.renderBackground(...)} y SIN scissor/scroll. El llamante pinta el título
     * dentro de la cabecera (primeros ~20px).
     */
    public static void cardPanel(GuiGraphics g, int x, int y, int w, int h) {
        int x2 = x + w, y2 = y + h;
        g.fill(x - 1, y - 1, x2 + 1, y2 + 1, 0xFFB8860B); // borde dorado
        g.fill(x, y, x2, y2, 0xFF0C0A12);                 // fondo opaco
        g.fill(x, y, x2, y + 19, 0xFF181020);             // cabecera
        g.fill(x, y + 19, x2, y + 20, 0xFFFFD23C);        // subrayado dorado
    }

    // ── modelo 3D del jugador (retrato en GUI) ─────────────────────────────────

    /**
     * Retrato 3D del propio jugador (su skin) dentro de la GUI: cuerpo entero en 3/4 con espacio
     * para la cabeza, orientado según {@code faceX/faceY} (pásale el ratón para que "siga" la vista,
     * o un punto fijo para una pose estática). Requiere fondo opaco (toda pantalla del mod extiende
     * {@code NenScreen}) para que el 3D se dibuje bien. Va envuelto en try/catch: si algo falla
     * devuelve {@code false} y <b>nunca</b> crashea la GUI (el llamante puede caer a un dibujo 2D).
     *
     * @param cx    centro X de la figura
     * @param feetY Y de los pies (la figura crece hacia arriba)
     * @param scale tamaño del modelo (px aprox. de alto)
     */
    public static boolean playerModel(GuiGraphics g, int cx, int feetY, int scale, float faceX, float faceY) {
        net.minecraft.client.player.LocalPlayer player = net.minecraft.client.Minecraft.getInstance().player;
        int half = Math.max(10, (int) (scale * 0.6F));
        return player != null && model(g, cx - half, feetY - (int) (scale * 1.9F), cx + half, feetY,
                Math.max(10, (int) (scale * 0.85F)), faceX, faceY, player);
    }

    /** El propio jugador centrado en la caja (x1, y1)-(x2, y2), que recorta lo que se salga. {@code scale}: píxeles por bloque. */
    public static boolean playerIn(GuiGraphics g, int x1, int y1, int x2, int y2, int scale, float faceX, float faceY) {
        net.minecraft.client.player.LocalPlayer player = net.minecraft.client.Minecraft.getInstance().player;
        return player != null && model(g, x1, y1, x2, y2, scale, faceX, faceY, player);
    }

    /** El propio jugador en la caja, girado los grados que se le digan: 0 de frente, 180 de espaldas. */
    public static boolean playerTurned(GuiGraphics g, int x1, int y1, int x2, int y2, int scale, float degrees) {
        net.minecraft.client.player.LocalPlayer p = net.minecraft.client.Minecraft.getInstance().player;
        if (p == null) return false;
        float[] was = {p.yBodyRot, p.getYRot(), p.getXRot(), p.yHeadRot, p.yHeadRotO};
        p.yBodyRot = 180 + degrees;
        p.setYRot(p.yBodyRot);
        p.setXRot(0);
        p.yHeadRot = p.yHeadRotO = p.yBodyRot;
        g.flush(); // como en model(): lo de antes se dibuja antes de recortar
        g.enableScissor(x1, y1, x2, y2);
        try {
            net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventory(g, (x1 + x2) / 2.0F, (y1 + y2) / 2.0F, scale,
                    new org.joml.Vector3f(0, p.getBbHeight() / 2 + 0.0625F, 0), new org.joml.Quaternionf().rotateZ((float) Math.PI), null, p);
        } finally {
            g.disableScissor();
            p.yBodyRot = was[0];
            p.setYRot(was[1]);
            p.setXRot(was[2]);
            p.yHeadRot = was[3];
            p.yHeadRotO = was[4];
        }
        return true;
    }

    /** Texto a la izquierda que, si no cabe en {@code maxW}, se encoge en vez de cortarse o salirse. */
    public static void fitText(GuiGraphics g, net.minecraft.client.gui.Font font, net.minecraft.network.chat.Component text,
                               int x, int y, int maxW, int color) {
        float scale = Math.min(1.0F, maxW / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + 4 * (1 - scale), 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Botón del mod: placa oscura con filo dorado, que se enciende con el ratón o el teclado encima. */
    public static void button(GuiGraphics g, net.minecraft.client.gui.Font font, net.minecraft.network.chat.Component label,
                              int x, int y, int w, int h, boolean active, boolean lit) {
        g.fill(x, y, x + w, y + h, !active ? 0xFF121219 : lit ? 0xFF2F2A1A : 0xFF1C1C28);
        int edge = !active ? 0xFF2A2A34 : lit ? 0xFFFFD23C : GOLD_DARK;
        g.fill(x, y, x + w, y + 1, edge);
        g.fill(x, y + h - 1, x + w, y + h, edge);
        g.fill(x, y, x + 1, y + h, edge);
        g.fill(x + w - 1, y, x + w, y + h, edge);
        int color = !active ? 0xFF6A6A76 : lit ? 0xFFFFE9A0 : 0xFFE4E4EE;
        // Un texto largo se encoge antes que cortarse: puede ser la respuesta de un examen.
        float scale = Math.min(1.0F, (w - 6.0F) / Math.max(1, font.width(label)));
        g.pose().pushPose();
        g.pose().translate(x + w / 2.0F, y + h / 2.0F, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, label, -font.width(label) / 2, -4, color, false);
        g.pose().popPose();
    }

    /**
     * Cualquier entidad que <b>no</b> sea {@code mc.player}, en 3D y a cualquier tamaño: se ajusta sola para
     * caber en la caja (x1, y1)-(x2, y2) y mira al ratón. Es la forma de poner PNJ y rivales en una pantalla.
     */
    public static boolean entityModel(GuiGraphics g, int x1, int y1, int x2, int y2,
                                      float faceX, float faceY, net.minecraft.world.entity.LivingEntity entity) {
        return entityModel(g, x1, y1, x2, y2, faceX, faceY, entity, 0);
    }

    /** Con {@code spare} píxeles de más por arriba y por abajo antes de recortar, para lo que sobresale de su caja. */
    public static boolean entityModel(GuiGraphics g, int x1, int y1, int x2, int y2,
                                      float faceX, float faceY, net.minecraft.world.entity.LivingEntity entity, int spare) {
        float tall = (y2 - y1) * 0.88F / Math.max(0.5F, entity.getBbHeight());
        float wide = (x2 - x1) * 0.55F / Math.max(0.4F, entity.getBbWidth());
        return model(g, x1, y1 - spare, x2, y2 + spare, Math.max(8, (int) Math.min(tall, wide)), faceX, faceY, entity);
    }

    /** Un trozo de una imagen, ajustado a {@code w × h} y teñido de ese color. Respeta lo transparente. */
    public static void image(GuiGraphics g, net.minecraft.resources.ResourceLocation texture, int x, int y, int w, int h,
                             float u, float v, int pieceW, int pieceH, int textureW, int textureH, int argb) {
        g.setColor((argb >> 16 & 255) / 255.0F, (argb >> 8 & 255) / 255.0F, (argb & 255) / 255.0F, (argb >>> 24) / 255.0F);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        g.blit(texture, x, y, w, h, u, v, pieceW, pieceH, textureW, textureH);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        g.setColor(1, 1, 1, 1);
    }

    private static boolean model(GuiGraphics g, int x1, int y1, int x2, int y2, int scale,
                                 float faceX, float faceY, net.minecraft.world.entity.LivingEntity entity) {
        try {
            // IMPORTANTE: vaciar el lote 2D pendiente ANTES de dibujar la entidad. El helper de vanilla
            // activa un scissor a la caja de la entidad y hace flush dentro; sin este flush previo, todo
            // lo dibujado antes en el frame se recortaría a esa caja (y desaparecería).
            g.flush();
            if (entity instanceof software.bernie.geckolib.animatable.GeoEntity) {
                puppet(g, x1, y1, x2, y2, (x1 + x2) / 2.0F, (y1 + y2) / 2.0F, scale, faceX, faceY, entity);
                return true;
            }
            net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(
                    g, x1, y1, x2, y2, scale, 0.0625F, faceX, faceY, entity);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** De cintura para arriba: la caja enseña bloque y medio, con la cabeza cerca del borde de arriba. */
    public static boolean bust(GuiGraphics g, int x1, int y1, int x2, int y2, float turn, float nod, net.minecraft.world.entity.LivingEntity e) {
        int scale = Math.round((y2 - y1) / 1.6F);
        float cx = (x1 + x2) / 2.0F, cy = y1 + 10 + scale * e.getBbHeight() / e.getScale() / 2;
        if (!(e instanceof software.bernie.geckolib.animatable.GeoEntity)) return entityModel(g, x1, y1, x2, y2, cx + turn, (y1 + y2) / 2.0F + nod, e);
        try {
            g.flush();
            puppet(g, x1, y1, x2, y2, cx, cy, scale, cx + turn, cy + nod, e);
            return true;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static int nudge;

    /**
     * Lo mismo que hace vanilla, pero con el instante de cada fotograma. Todos los PNJ comparten los mismos huesos, y GeckoLib solo
     * los recoloca si el tiempo ha cambiado desde la última vez. Vanilla dibuja siempre a tick entero: entre tick y tick, la figura
     * salía con la postura del último PNJ dibujado en el mundo (de rodillas, si detrás había un Guardián de rodillas).
     */
    private static void puppet(GuiGraphics g, int x1, int y1, int x2, int y2, float cx, float cy, int scale, float faceX, float faceY,
                               net.minecraft.world.entity.LivingEntity e) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false) + (nudge = (nudge + 1) % 64) * 0.001F;
        float yaw = (float) Math.atan((cx - faceX) / 40.0F), pitch = (float) Math.atan((cy - faceY) / 40.0F);
        org.joml.Quaternionf tilt = new org.joml.Quaternionf().rotateX(pitch * 20 * (float) (Math.PI / 180));
        org.joml.Quaternionf pose = new org.joml.Quaternionf().rotateZ((float) Math.PI).mul(tilt);

        // El mentor de su pantalla es el de verdad, el que está delante: se gira para la foto y se deja como estaba.
        float[] was = {e.yBodyRot, e.yBodyRotO, e.getYRot(), e.yRotO, e.getXRot(), e.xRotO, e.yHeadRot, e.yHeadRotO};
        e.yBodyRot = e.yBodyRotO = 180 + yaw * 20;
        e.yRotO = e.yHeadRot = e.yHeadRotO = 180 + yaw * 40;
        e.setYRot(e.yRotO);
        e.xRotO = -pitch * 20;
        e.setXRot(e.xRotO);

        g.enableScissor(x1, y1, x2, y2);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 50);
        float size = scale / e.getScale();
        g.pose().scale(size, size, -size);
        g.pose().translate(0, e.getBbHeight() / 2 + 0.0625F * e.getScale(), 0);
        g.pose().mulPose(pose);
        com.mojang.blaze3d.platform.Lighting.setupForEntityInInventory();
        net.minecraft.client.renderer.entity.EntityRenderDispatcher drawer = mc.getEntityRenderDispatcher();
        drawer.overrideCameraOrientation(tilt.conjugate(new org.joml.Quaternionf()).rotateY((float) Math.PI));
        drawer.setRenderShadow(false);
        try {
            drawer.render(e, 0, 0, 0, 0, partial, g.pose(), mc.renderBuffers().bufferSource(), 0xF000F0);
            g.flush();
        } finally {
            drawer.setRenderShadow(true);
            g.pose().popPose();
            com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
            g.disableScissor();
            e.yBodyRot = was[0];
            e.yBodyRotO = was[1];
            e.setYRot(was[2]);
            e.yRotO = was[3];
            e.setXRot(was[4]);
            e.xRotO = was[5];
            e.yHeadRot = was[6];
            e.yHeadRotO = was[7];
        }
    }
}
