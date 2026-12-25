package com.myhunterxh.client.ui;

import com.myhunterxh.client.pose.CastPoses;
import com.myhunterxh.hatsu.CastFocus;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.NenZone;
import com.myhunterxh.hatsu.custom.AnimStyle;
import com.myhunterxh.hatsu.custom.Counterpart;
import com.myhunterxh.hatsu.custom.CustomEffect;
import com.myhunterxh.hatsu.custom.CustomHatsuData;
import com.myhunterxh.hatsu.custom.CustomHatsuTechnique;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.network.CastPosePacket.Phase;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * El escenario del Creador: el propio jugador carga y lanza en bucle la técnica que está montando contra un aspirante. El
 * cuerpo y la energía son los del juego ({@link CastPoses}); lo que sale de la mano se dibuja aquí en 2D, con los mismos
 * ajustes que usará de verdad (cuántos proyectiles, qué radio, cuántos saltos).
 */
public final class HatsuStage {

    /** Ticks: espera antes de empezar, lo que dura lo lanzado y entre dos pulsos de una canalizada. */
    private static final float WAIT = 12, FLIGHT = 30, PULSE = 16;
    private static final int RIVAL_HALF = 26;

    private final GuiActor rival = new GuiActor();
    /** Un instante fijo del bucle, para las fotos. Negativo: en marcha. */
    private final float frozen;

    // Lo que se está dibujando en este fotograma.
    private GuiGraphics g;
    private CustomHatsuData d;
    private int left, top, right, bottom;
    private int handX, handY, rivalX, rivalY, color, pale;

    public HatsuStage(float frozen) { this.frozen = frozen; }

    /** Cuánto tarda en estar lista: lo que se ve cargar. */
    private static float windUp(CustomHatsuData d) {
        return switch (d.castMode()) {
            case INSTANT, CHANNELED -> 0;
            case CHARGE -> d.counterparts().contains(Counterpart.LONG_CHARGE) ? 56 : 32;
            case CAST_TIME -> 32;
        };
    }

    public void render(GuiGraphics graphics, CustomHatsuData data, int x, int y, int w, int h) {
        g = graphics;
        d = data;
        left = x;
        top = y;
        right = x + w;
        bottom = y + h;
        color = 0xFF000000 | d.accentColor();
        pale = NenUI.lerp(color, 0xFFFFFFFF, 0.6F);

        boolean channel = d.castMode() == HatsuCastMode.CHANNELED;
        float wind = windUp(d), held = channel ? PULSE * 4 : 0;
        float loop = WAIT + wind + held + FLIGHT + WAIT;
        float t = frozen >= 0 ? frozen : Util.getMillis() % (long) (loop * 50) / 50.0F;
        float released = t - WAIT - wind;

        // Fase del cuerpo, y por dónde va lo lanzado (0 a 1; fuera de ahí no se ve nada).
        CastFocus focus = CastFocus.of(new CustomHatsuTechnique(HatsuLookup.slotId(0), d));
        CastPoses.Frame frame = null;
        float flight = -1;
        boolean firstPulse = true;
        if (channel) {
            if (released >= 0 && released < held) {
                frame = CastPoses.sample(focus, d.type(), d.accentColor(), Phase.CHANNEL, released, 20);
                flight = released % PULSE / PULSE;
                firstPulse = released < PULSE;
            }
        } else if (t >= WAIT && released < 0) {
            frame = CastPoses.sample(focus, d.type(), d.accentColor(), Phase.CHARGE, t - WAIT, wind);
        } else if (released >= 0) {
            frame = CastPoses.sample(focus, d.type(), d.accentColor(), Phase.RELEASE, released, Math.max(1, wind));
            flight = released / FLIGHT;
        }
        boolean flying = flight >= 0 && flight <= 1;

        g.enableScissor(left, top, right, bottom);
        backdrop(frame == null ? 0 : frame.energy());

        int floor = bottom - 14, mid = floor - 38;
        float dash = !has(CustomEffect.DASH) || released < 0 ? 0 : channel && released >= PULSE ? 1
                : Math.min(1, released / (channel ? PULSE : FLIGHT) * 5);
        int casterX = left + 44 + (int) (dash * Mth.clamp(d.range() * 2.2, 16, right - left - 108));
        float hit = flying ? hitShake(flight) : 0;
        rivalX = right - RIVAL_HALF - 6 + (int) hit;
        rivalY = mid;
        handX = casterX + 24;
        handY = mid - 6;

        int px = casterX;
        CastPoses.Frame shown = frame;
        CastPoses.drawPosed(shown, () -> NenUI.playerIn(g, px - 56, floor - 84, px + 56, floor + 8, 40, px + 400, floor - 60));
        rival.render(g, "candidate", rivalX - RIVAL_HALF, floor - 82, rivalX + RIVAL_HALF, floor + 6, rivalX - 400, floor - 60);

        // Encima de los modelos, que ocupan profundidad.
        g.pose().pushPose();
        g.pose().translate(0, 0, 260);
        if (flying) {
            if (firstPulse) style(d.animStyle(), casterX, mid, flight);
            for (CustomEffect effect : d.effects()) effect(effect, flight, floor);
            if (d.mirror()) mirror(casterX - 20, mid - 6, flight);
            if (firstPulse) self(casterX, mid, flight);
        }
        if (d.castMode() != HatsuCastMode.INSTANT && frame != null && released < Math.max(held, 0.01F)) {
            float full = channel ? 1 - released / held : Math.min(1, (t - WAIT) / wind);
            g.fill(casterX - 20, floor + 7, casterX + 20, floor + 10, 0xFF000000);
            g.fill(casterX - 19, floor + 8, casterX - 19 + (int) (38 * full), floor + 9, full >= 1 && !channel ? 0xFFFFFFFF : color);
        }
        g.pose().popPose();
        g.disableScissor();
    }

    private boolean has(CustomEffect effect) { return d.effects().contains(effect); }

    /** Sala oscura, suelo en perspectiva y el color del aura subiendo desde abajo según se carga. */
    private void backdrop(float energy) {
        int floor = bottom - 14;
        g.fill(left, top, right, bottom, 0xFF08070E);
        g.fillGradient(left, top + (bottom - top) / 3, right, floor, 0x00000000, NenUI.withAlpha(color, 34 + (int) (60 * energy)));
        g.fillGradient(left, floor, right, bottom, 0xFF1A1626, 0xFF0C0A14);
        g.fill(left, floor, right, floor + 1, NenUI.withAlpha(color, 90));
        int cx = (left + right) / 2;
        for (int i = -6; i <= 6; i++) NenUI.line(g, cx + i * 14, floor + 1, cx + i * 22, bottom - 1, 0x22FFFFFF);
        g.fill(left, top, right, top + 1, 0xFFB8860B);
    }

    /** Lo que se mueve el rival al recibir: tiembla y, si la técnica empuja, sale despedido y vuelve. */
    private float hitShake(float p) {
        float since = p - arrival();
        if (since < 0 || since > 0.6F || !hurts()) return 0;
        float shake = since < 0.2F ? Mth.sin(since * 120) * 1.5F : 0;
        return shake + (float) d.knockback() * 7 * Mth.sin(Math.min(1, since / 0.6F) * Mth.PI);
    }

    private boolean hurts() { return !(d.effects().size() == 1 && has(CustomEffect.DASH)); }

    /** Cuándo llega el golpe, de 0 a 1 del vuelo. Solo el proyectil tarda, y depende de su velocidad. */
    private float arrival() {
        return d.effects().size() == 1 && has(CustomEffect.PROJECTILE) ? projectileTime() : 0.1F;
    }

    private float projectileTime() { return Mth.clamp(0.5F / d.speed(), 0.16F, 0.75F); }

    // ── Lo que sale de la mano ────────────────────────────────────────────────

    private void effect(CustomEffect effect, float p, int floor) {
        switch (effect) {
            case PROJECTILE -> projectile(p, floor);
            case BEAM -> beam(p);
            case ZONE -> zone(p, floor);
            case IMPACT -> burst(rivalX, rivalY, p / 0.5F, 26, color);
            case PULL -> pull(p);
            case ENSNARE -> ensnare(p, floor);
            case CHAIN -> chain(p);
            case DASH -> afterimage(p, floor);
            case SEED -> seed(p, floor);
        }
    }

    /** Lo mismo, hacia atrás. */
    private void mirror(int x, int y, float p) {
        for (int i = 5; i >= 0; i--) {
            float at = p * 2 - i * 0.08F;
            if (at < 0 || at > 1.4F) continue;
            float bx = Mth.lerp(at, x, left);
            if (i > 0) dot(bx, y, 2, NenUI.withAlpha(color, 170 - i * 28));
            else ball(bx, y, 3, color);
        }
    }

    private void projectile(float p, int floor) {
        float arrive = projectileTime();
        int count = d.counterparts().contains(Counterpart.SINGLE_TARGET) ? 0 : d.multishot();
        for (int k = 0; k <= count; k++) {
            float q = p / arrive;
            if (q > (d.pierce() > 0 ? 1.5F : 1)) continue;
            // El mismo abanico que en el juego: 10, 16 y 22 grados a cada lado.
            double side = k == 0 ? 0 : Math.toRadians((k % 2 == 0 ? 1 : -1) * (10 + 6 * (k / 2)));
            for (int i = 5; i >= 0; i--) {
                float at = q - i * 0.06F;
                if (at < 0) continue;
                float bx = Mth.lerp(at, handX, rivalX), by = Mth.lerp(at, handY, rivalY) + (float) Math.tan(side) * (bx - handX) * 0.7F;
                if (k == 0 && d.homing()) by -= Mth.sin(Math.min(1, at) * Mth.PI) * 16;
                if (i > 0) dot(bx, by, 2, NenUI.withAlpha(color, 170 - i * 28));
                else ball(bx, by, (k == 0 ? 3 : 2) + (int) Math.min(3, d.damage() / 10), color); // cuanto más daño, más grande
            }
        }
        float after = (p - arrive) / 0.35F;
        burst(rivalX, rivalY, after, 10 + d.craterRadius() * 5, color);
        if (d.craterRadius() > 0 && after > 0 && after < 2) { // pedazos de suelo
            for (int i = 0; i < 4 + d.craterRadius() * 3; i++) {
                float vx = (i % 2 == 0 ? 1 : -1) * (4 + i * 2.3F);
                dot(rivalX + vx * after, floor - 22 * after * (1.4F - after) * (0.6F + i % 3 * 0.3F), 2, 0xFF6E5238);
            }
        }
        if (d.lifesteal() > 0 && after > 0.2F && after < 2) { // la vida que vuelve
            for (int i = 0; i < 3 + d.lifesteal() * 6; i++) {
                float back = (after - 0.2F) / 1.6F - i * 0.05F;
                if (back > 0 && back < 1) dot(Mth.lerp(back, rivalX, handX - 20), rivalY - 10 * Mth.sin(back * Mth.PI) + i % 3 * 3, 2, 0xFFFF4A5A);
            }
        }
    }

    /** Cae al suelo, espera latiendo y estalla. */
    private void seed(float p, int floor) {
        float wait = 0.45F, fall = Math.min(1, p / 0.15F);
        int x = (int) Mth.lerp(fall, handX, rivalX), y = (int) Mth.lerp(fall * fall, handY, floor - 2);
        if (p < wait) {
            ball(x, y, 2 + (p > 0.15F && (int) (p * 40) % 3 == 0 ? 1 : 0), color);
            int r = (int) Mth.clamp(6 + d.radius() * 3, 9, 40);
            if (fall >= 1) for (int i = -r; i <= r; i += 3) dot(rivalX + i, floor + (float) Math.sqrt(r * r - i * i) / 4, 1, NenUI.withAlpha(color, 130));
            return;
        }
        float after = (p - wait) / 0.35F;
        burst(rivalX, floor - 6, after, (int) Mth.clamp(16 + d.radius() * 3, 16, 44), color);
        if (d.echo() > 0) burst(rivalX, floor - 6, after - 0.7F, 14, NenUI.withAlpha(color, 150));
    }

    private void beam(float p) {
        if (p > 0.7F) return;
        double open = Math.tan(Math.toRadians(d.beamAngle()));
        int length = (int) ((rivalX - handX) * Mth.clamp(reach() / 14.0, 0.45, 1.5));
        float fade = 1 - p / 0.7F;
        for (int i = 0; i < length; i++) {
            int half = 1 + (int) Math.min(40, i * open * 0.7);
            float wave = 0.7F + 0.3F * Mth.sin(i * 0.35F - p * 60);
            int x = handX + i;
            g.fill(x, handY - half, x + 1, handY + half + 1, NenUI.withAlpha(color, (int) (100 * fade * wave)));
            int core = Math.max(1, half / 3);
            g.fill(x, handY - core, x + 1, handY + core + 1, NenUI.withAlpha(pale, (int) (170 * fade * wave)));
        }
    }

    private void zone(float p, int floor) {
        int tint = zoneColor(d.zoneKind());
        int rx = (int) Mth.clamp(8 + d.radius() * 3, 10, 44), ry = Math.max(3, rx / 4);
        float in = Math.min(1, p * 6), out = Math.min(1, (1 - p) * 4);
        for (int y = -ry; y <= ry; y++) {
            int half = (int) (rx * in * Math.sqrt(1 - y * y / (double) (ry * ry + 1)));
            g.fill(rivalX - half, floor + y, rivalX + half, floor + y + 1, NenUI.withAlpha(tint, (int) (110 * out)));
        }
        for (int i = 0; i < 12; i++) {
            float life = (p * 2.2F + i * 0.37F) % 1;
            float x = rivalX + (i * 37 % 100 / 50.0F - 1) * rx * 0.85F;
            boolean sinks = d.zoneKind() == NenZone.Kind.VOID;
            dot(sinks ? Mth.lerp(life, x, rivalX) : x, floor - 26 * (sinks ? 1 - life : life), 2, NenUI.withAlpha(tint, (int) (220 * (1 - life) * out)));
        }
    }

    public static int zoneColor(NenZone.Kind kind) {
        return switch (kind) {
            case FIRE -> 0xFFFF7A2A;
            case FROST -> 0xFF7ECBFF;
            case POISON -> 0xFF8FD44B;
            case VOID -> 0xFFB080FF;
        };
    }

    private void pull(float p) {
        double r = 14 + d.radius() * 3;
        for (int i = 0; i < 14; i++) {
            float life = (p * (1.2F + (float) d.pullStrength()) + i * 0.29F) % 1;
            double a = i * 0.9 + life * 1.4, at = r * (1 - life);
            dot(rivalX + (float) (Math.cos(a) * at), rivalY + (float) (Math.sin(a) * at * 0.8), 2, NenUI.withAlpha(color, (int) (230 * life * (1 - p))));
        }
        NenUI.glow(g, rivalX, rivalY, 3, color, (int) (120 * (1 - p)), 5);
    }

    private void ensnare(float p, int floor) {
        float close = Math.min(1, p * 5);
        for (int k = 0; k < 3; k++) {
            int y = floor - 12 - k * 16, rx = (int) Mth.lerp(close, 30, 13);
            for (int i = 0; i < 26; i++) {
                double a = i * Math.PI / 13 + p * 3 * (k % 2 == 0 ? 1 : -1);
                dot(rivalX + (float) Math.cos(a) * rx, y + (float) Math.sin(a) * 4, i % 2 == 0 ? 2 : 1,
                        NenUI.withAlpha(i % 2 == 0 ? pale : color, (int) (230 * Math.min(1, (1 - p) * 3))));
            }
        }
    }

    private void chain(float p) {
        if (p > 0.6F) return;
        int flicker = (int) (p * 24), jumps = d.counterparts().contains(Counterpart.SINGLE_TARGET) ? 0 : d.jumps();
        bolt(handX, handY, rivalX, rivalY, flicker);
        int px = rivalX, py = rivalY;
        for (int k = 1; k <= jumps; k++) {
            if (p * 14 < k * 0.6F) break;
            // Los siguientes están detrás del aspirante, cada vez más lejos.
            int nx = rivalX - 30 + k * 43 % 58, ny = rivalY - 12 - k * 6;
            bolt(px, py, nx, ny, flicker + k);
            NenUI.glow(g, nx, ny, 1, color, 120, 3);
            px = nx;
            py = ny;
        }
        NenUI.glow(g, rivalX, rivalY, 3, color, 130, 5);
    }

    private void bolt(int x0, int y0, int x1, int y1, int seed) {
        int parts = Math.max(2, (Math.abs(x1 - x0) + Math.abs(y1 - y0)) / 9), px = x0, py = y0;
        for (int i = 1; i <= parts; i++) {
            int jag = i == parts ? 0 : (i * 7919 + seed * 104729) % 11 - 5;
            int nx = x0 + (x1 - x0) * i / parts, ny = y0 + (y1 - y0) * i / parts + jag;
            NenUI.line(g, px, py + 1, nx, ny + 1, NenUI.withAlpha(color, 150));
            NenUI.line(g, px, py, nx, ny, pale);
            px = nx;
            py = ny;
        }
    }

    /** Estelas del cuerpo entre el sitio del que sale y al que llega. */
    private void afterimage(float p, int floor) {
        float fade = 1 - p * 2.5F;
        if (fade <= 0) return;
        for (int i = 0; i < 5; i++) {
            int x = (int) Mth.lerp(i / 5.0F, left + 44, handX - 24);
            g.fillGradient(x - 5, floor - 66, x + 5, floor, NenUI.withAlpha(color, 0), NenUI.withAlpha(color, (int) (fade * (30 + i * 18))));
        }
    }

    /** Rayos que se abren desde un punto y un aro. {@code p} de 0 a 1; fuera de ahí no se ve. */
    private void burst(int cx, int cy, float p, int radius, int tint) {
        if (p <= 0 || p >= 1) return;
        float out = 1 - (1 - p) * (1 - p);
        int alpha = (int) (235 * (1 - p));
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + 0.2;
            double far = radius * out * (i % 2 == 0 ? 1 : 0.7), near = far * 0.45;
            NenUI.line(g, cx + (int) (Math.cos(a) * near), cy + (int) (Math.sin(a) * near), cx + (int) (Math.cos(a) * far),
                    cy + (int) (Math.sin(a) * far), NenUI.withAlpha(i % 2 == 0 ? pale : tint, alpha));
        }
        NenUI.ring(g, cx, cy, Math.max(2, (int) (radius * out)), 1, NenUI.withAlpha(tint, alpha));
        NenUI.glow(g, cx, cy, Math.max(1, (int) (radius * 0.3F * (1 - p))), tint, alpha / 2, 5);
    }

    /** Lo que te haces a ti: cruces verdes si te cura, flechas si te mejora. */
    private void self(int cx, int mid, float p) {
        if (p > 0.85F) return;
        int alpha = (int) (240 * (1 - p));
        for (int i = 0; i < Math.min(6, Math.round(d.selfHeal())); i++) {
            int x = cx - 18 + i * 13 % 37, y = mid + 24 - (int) (50 * p) - i * 7 % 20;
            g.fill(x - 2, y, x + 3, y + 1, NenUI.withAlpha(0xFF6BE07A, alpha));
            g.fill(x, y - 2, x + 1, y + 3, NenUI.withAlpha(0xFF6BE07A, alpha));
        }
        if (!d.selfBuff()) return;
        for (int i = 0; i < 3; i++) {
            int y = mid + 26 - (int) (44 * p) - i * 10;
            for (int k = 0; k < 4; k++) {
                g.fill(cx - 22 + k, y - k, cx - 21 + k, y - k + 2, NenUI.withAlpha(0xFFFFD23C, alpha));
                g.fill(cx - 15 - k, y - k, cx - 14 - k, y - k + 2, NenUI.withAlpha(0xFFFFD23C, alpha));
            }
        }
    }

    /** El dibujo que deja el aura al soltar, igual que las partículas de {@code AnimStyleFx}. */
    private void style(AnimStyle style, int cx, int cy, float p) {
        float k = p / 0.5F;
        if (k >= 1) return;
        int tint = NenUI.withAlpha(pale, (int) (230 * (1 - k)));
        switch (style) {
            case SPIRAL -> {
                for (int i = 0; i < 26; i++) polar(cx, cy + 20 - i * 1.6F, i * 0.5 + k * 5, 8 + i * 0.8F, 0.4F, tint);
            }
            case BURST -> { for (int i = 0; i < 24; i++) polar(cx, cy, i * 0.26 + i % 3, 10 + 34 * k * (1 + i % 3 * 0.25F), 1, tint); }
            case RAY -> { for (int i = 0; i < 16; i++) dot(cx + 8 + (i * 5 + k * 60) % 84, cy - 6 + i % 3 - 1, 2, tint); }
            case ORBIT -> {
                for (int i = 0; i < 24; i++) polar(cx, cy + (float) Math.sin(i * 0.52) * 4, i * 0.26 + k * 4, 27, 0.35F, tint);
            }
            case DOME -> { for (int i = 0; i < 26; i++) polar(cx, cy + 34, Math.PI + i * Math.PI / 25, 40 * Math.min(1, k * 3), 1.4F, tint); }
            case RAIN -> { for (int i = 0; i < 20; i++) dot(cx - 30 + i * 17 % 61, cy - 46 + (i * 23 % 40 + k * 110) % 84, i % 2 + 1, tint); }
            case WAVE -> { for (int i = 0; i < 30; i++) polar(cx, cy + 36, i * 0.21, 8 + 42 * k, 0.28F, tint); }
            case PULSE -> {
                for (int ring = 0; ring < 3; ring++) {
                    for (int i = 0; i < 16; i++) polar(cx, cy, i * 0.39, (k * 40 + ring * 14) % 42, 1, tint);
                }
            }
        }
    }

    // ── Trazos ────────────────────────────────────────────────────────────────

    private double reach() { return d.counterparts().contains(Counterpart.SHORT_RANGE) ? d.range() / 2 : d.range(); }

    private void polar(float cx, float cy, double angle, float r, float squash, int tint) {
        dot(cx + (float) Math.cos(angle) * r, cy + (float) Math.sin(angle) * r * squash, 2, tint);
    }

    private void dot(float x, float y, int size, int tint) {
        int ix = Math.round(x), iy = Math.round(y);
        g.fill(ix, iy, ix + size, iy + size, tint);
    }

    private void ball(float x, float y, int r, int tint) {
        int ix = Math.round(x), iy = Math.round(y);
        NenUI.glow(g, ix, iy, r, tint, 150, 4);
        NenUI.disc(g, ix, iy, r, tint);
        NenUI.disc(g, ix, iy, Math.max(1, r - 1), 0xFFFFFFFF);
    }
}
