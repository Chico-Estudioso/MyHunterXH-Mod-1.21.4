package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.network.RebornPacket;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * Cero: la ficha se abre sola y el hexágono se encoge, vértice a vértice, mientras habla el Primero. Después, negro, un
 * latido y la voz de Netero. Al acabar (o al saltarla) se elige la habilidad nata. Todo está ya guardado cuando se abre.
 */
public class ZeroScreen extends NenScreen {

    private static final int W = 320;
    private static final int H = 224;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFE4E4EE;
    private static final int DIM = 0xFF9A9AAC;
    /** Lo que dice el Primero cada vez que se renace. La primera la hace él; las demás se las piden. */
    private static final String[][] FIRST = {
            {"No voy a matarte. Sería desperdiciarte.",
                    "Aprendiste bien, pero aprendiste lo de otros. Los tipos, los rangos, las estrellas... Reglas de una era que se acaba esta noche.",
                    "Empieza otra vez. Y esta vez, tráeme algo que no haya visto."},
            {"Esto no lo había visto.",
                    "La primera vez te lo quité yo. Ahora lo sueltas tú. Conocí reyes que murieron sin aprender a hacerlo.",
                    "Otra vez, entonces. Lo que buscas está más hondo de lo que has cavado."},
            {"Has vuelto. Ya no estaba seguro de que alguien volviera.",
                    "No miras lo que pierdes. Me miras las manos, para ver cómo lo hago. No hago nada: eres tú quien deja de sujetarlo.",
                    "Sigue. Te queda menos de lo que te queda por perder."},
            {"Cuatro veces cero. Eso no lo había contado nunca.",
                    "Los que vinieron antes que tú querían llegar a alguna parte. Tú ya no preguntas adónde.",
                    "Falta una. La última que puedo pedirte, y la única que me da miedo."},
            {"Esto no lo ha visto nadie. Ni siquiera yo.",
                    "Ya no tengo nada que quitarte, ni nada que pedirte. Es una sensación rara. Se parece a descansar.",
                    "Cuando el mar se retire, ve tú delante. Yo ya sé cómo acaba lo que empieza en cero."}};
    private static final String[] NETERO = {"Siempre hay alguien por encima. Se me olvidó decirte la segunda parte.",
            "También lo hay por debajo, justo antes de saltar."};

    /** Milisegundos de cada momento desde que se abre. */
    private static final int SPEAK_1 = 600, SPEAK_2 = 4200, SHRINK = 10_500, VERTEX = 750, SPEAK_3 = 15_600, FADE = 20_000,
            DARK = 21_500, VOICE_1 = 23_000, VOICE_2 = 28_000, ECHO = 32_500, END = 36_000;
    private static final int MS_PER_LETTER = 24;
    private static final int HEART_MS = 1300;
    /** Lo que queda del hexágono: un punto. */
    private static final double DOT = 3.0;

    private final RebornPacket lost;
    private final String[] words;
    private final long openedAt;
    private int heartbeats;
    private boolean done;

    public ZeroScreen(RebornPacket lost) { this(lost, 0); }

    /** Empezada por el milisegundo {@code from}, para enseñar un momento concreto. */
    public ZeroScreen(RebornPacket lost, int from) {
        super(Component.translatable("screen.myhunterxh.zero.title"));
        this.lost = lost;
        this.words = FIRST[Mth.clamp(lost.rebirths() - 1, 0, FIRST.length - 1)];
        this.openedAt = Util.getMillis() - from;
    }

    private int now() { return (int) (Util.getMillis() - openedAt); }
    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }

    @Override
    public void tick() {
        int dark = now() - DARK;
        if (dark >= 0 && dark / HEART_MS >= heartbeats) {
            heartbeats = dark / HEART_MS + 1;
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_HEARTBEAT, 0.9F, 1.0F));
        }
        if (now() >= END) onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int now = now();
        g.fill(0, 0, this.width, this.height, 0xFF000000);
        if (now < DARK) {
            sheet(g, now, mouseX, mouseY);
            int white = Mth.clamp(255 - now * 255 / 900, 0, 255);
            if (white > 0) g.fill(0, 0, this.width, this.height, white << 24 | 0xFFFFFF);
            int black = Mth.clamp((now - FADE) * 255 / (DARK - FADE), 0, 255);
            if (black > 0) g.fill(0, 0, this.width, this.height, black << 24);
        } else {
            echo(g, now);
        }
        drawBackChip(g, 6, 6, mouseX, mouseY, Component.translatable("screen.myhunterxh.zero.skip").getString());
    }

    // ── La ficha ──────────────────────────────────────────────────────────────

    /** Cuánto se ha ido ya el vértice {@code i}: 0 entero, 1 nada. */
    private static double gone(int now, int i) {
        double t = Mth.clamp((now - SHRINK - i * VERTEX) / (double) VERTEX, 0.0, 1.0);
        return t * t * (3 - 2 * t);
    }

    private void sheet(GuiGraphics g, int now, int mouseX, int mouseY) {
        int l = left(), t = top();
        NenUI.cardPanel(g, l, t, W, H);
        g.drawCenteredString(this.font, this.title, l + W / 2, t + 7, GOLD);

        double all = Mth.clamp((now - SHRINK) / (6.0 * VERTEX), 0.0, 1.0);
        int bright = NenUI.lerp(0xFFE4E4EE, 0xFF4A4658, (float) all);
        g.fill(l + 10, t + 26, l + 90, t + 126, 0xFF0A0A12);
        g.fill(l + 10, t + 125, l + 90, t + 126, bright);
        NenUI.glow(g, l + 50, t + 78, 18, 0xFFFFFF, (int) (90 * (1 - all)), 6);
        NenUI.playerModel(g, l + 50, t + 122, 44, mouseX, mouseY);

        int cx = l + 200, cy = t + 78, r = 42;
        int[] shape = new int[HunterAttribute.COUNT];
        for (int i = 0; i < shape.length; i++) {
            shape[i] = (int) Math.round(Mth.lerp(gone(now, i), Math.max(DOT, lost.hexagon()[i]), DOT));
        }
        NenUI.radarGrid(g, cx, cy, r, 4, 0xFF46425C, 0xFF322F44);
        NenUI.radarShape(g, cx, cy, r, shape, NenUI.withAlpha(bright, 120), bright);
        for (HunterAttribute a : HunterAttribute.values()) {
            int i = a.ordinal();
            int x = NenUI.radarVertexX(cx, i, r + 6), y = NenUI.radarVertexY(cy, i, r + 6);
            int value = (int) Math.round(Mth.lerp(gone(now, i), lost.hexagon()[i], 0));
            String label = Component.translatable(a.key() + ".short").getString() + " " + value;
            int tx = i == 0 || i == 3 ? x - this.font.width(label) / 2 : i < 3 ? x : x - this.font.width(label);
            g.drawString(this.font, label, tx, i == 0 ? y - 8 : i == 3 ? y + 1 : y - 4, value == 0 ? 0xFF5A5668 : TEXT, false);
        }

        int y = t + 139;
        stat(g, "level", (int) Math.round(Mth.lerp(all, lost.level(), 1)), l + 12, y, all);
        stat(g, "hatsus", (int) Math.round(Mth.lerp(all, lost.hatsus(), lost.kept().isEmpty() ? 0 : 1)), l + 112, y, all);
        stat(g, "jenny", (int) Math.round(Mth.lerp(all, lost.jenny(), lost.jenny() / 2.0)), l + 212, y, all);
        if (!lost.kept().isEmpty() && all >= 1) {
            g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.zero.kept", lost.kept()), l + W / 2, y + 12, GOLD);
        }
        g.fill(l + 10, t + 164, l + W - 10, t + 165, 0xFF46425C);
        int line = now >= SPEAK_3 ? 2 : now >= SPEAK_2 ? 1 : 0;
        int since = now - (line == 2 ? SPEAK_3 : line == 1 ? SPEAK_2 : SPEAK_1);
        g.drawString(this.font, Component.translatable("entity.myhunterxh.el_primero"), l + 12, t + 170, 0xFFFFFFFF, false);
        speech(g, words[line], since, l + 12, t + 182, W - 24, false, TEXT);
    }

    private void stat(GuiGraphics g, String key, int value, int x, int y, double gone) {
        Component label = Component.translatable("screen.myhunterxh.zero." + key);
        g.drawString(this.font, label, x, y, DIM, false);
        g.drawString(this.font, String.valueOf(value), x + this.font.width(label) + 5, y, gone >= 1 ? 0xFF8A8698 : GOLD, false);
    }

    private void speech(GuiGraphics g, String text, int since, int x, int y, int w, boolean centered, int color) {
        int letters = Mth.clamp(since / MS_PER_LETTER, 0, text.length());
        // Se parte la frase entera y se enseña hasta donde va: si no, las palabras saltarían de línea al escribirse.
        int start = 0;
        for (FormattedText part : this.font.getSplitter().splitLines(text, w, Style.EMPTY)) {
            String full = part.getString();
            String shown = full.substring(0, Mth.clamp(letters - start, 0, full.length()));
            int tx = centered ? x - this.font.width(full) / 2 : x;
            g.drawString(this.font, shown, tx, y, color, false);
            start += full.length() + 1;
            y += 11;
        }
    }

    // ── El eco ────────────────────────────────────────────────────────────────

    private void echo(GuiGraphics g, int now) {
        int cx = this.width / 2, cy = this.height / 2 - 24;
        float beat = (now - DARK) % HEART_MS / (float) HEART_MS;
        float strength = (1 - beat) * (1 - beat);
        NenUI.glow(g, cx, cy, 6 + (int) (10 * strength), 0xFFD9A0, (int) (60 + 150 * strength), 8);
        NenUI.disc(g, cx, cy, 2 + Math.round(2 * strength), 0xFFFFF3D0);
        NenUI.ring(g, cx, cy, 6 + (int) (54 * beat), 1, NenUI.withAlpha(0xFFFFE9A0, (int) (160 * (1 - beat))));
        int y = this.height / 2 + 50;
        if (now >= ECHO) {
            speech(g, Component.translatable("screen.myhunterxh.zero.echo").getString(), now - ECHO, cx, y, 300, true, GOLD);
        } else if (now >= VOICE_1) {
            boolean second = now >= VOICE_2;
            g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.zero.netero"), cx, y - 14, 0xFFB8860B);
            speech(g, NETERO[second ? 1 : 0], now - (second ? VOICE_2 : VOICE_1), cx, y, 300, true, TEXT);
        }
    }

    // ── Entrada ───────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, 6, 6, Component.translatable("screen.myhunterxh.zero.skip").getString())) {
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void onClose() {
        if (done) return;
        done = true;
        this.minecraft.setScreen(new InnateCreatorScreen());
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
