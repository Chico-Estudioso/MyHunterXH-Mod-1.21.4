package com.myhunterxh.client.speech;

import com.myhunterxh.client.NenKeyMappings;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.story.Speaker;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** El cuadro de quien te habla, a la derecha: la persona en 3D y lo que dice escribiéndose. */
public final class SpeechOverlay implements LayeredDraw.Layer {

    private static final int TEXT_W = 132, FACE_W = 54, H = 86, ROWS = 6, MARGIN = 6;
    /** Lo que deja libre por abajo: la barra, los corazones y los avisos. */
    private static final int ABOVE = 72;
    private static final int BACK = 0xDC0C0A14, INK = 0xFFEDEAF6, DIM = 0xFF8E8AA0, PHONE = 0x55CCFF;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        float partial = delta.getGameTimeDeltaPartialTick(false), open = ClientSpeech.open(partial);
        ClientSpeech.Line line = ClientSpeech.now();
        if (mc.player == null || mc.options.hideGui || line == null || open <= 0) return;
        Speaker who = line.who();
        boolean scene = who.kind() == Speaker.Kind.SCENE, phone = line.said().call();
        int w = TEXT_W + 14 + (scene ? 0 : FACE_W), h = scene ? 14 + rows(mc.font, line).size() * 10 : H;
        float in = 1 - open;
        g.pose().pushPose();
        g.pose().translate(in * in * (w + MARGIN), 0, 0);
        int x = g.guiWidth() - w - MARGIN, y = g.guiHeight() - ABOVE - h, color = 0xFF000000 | who.color();
        box(g, x, y, w, h, scene ? DIM : color);
        if (scene) {
            write(g, mc.font, line, partial, x + 7, y + 8, 0xFFC4C0D2);
        } else {
            int fx = x + w - FACE_W - 1;
            head(g, mc.font, who, phone, color, x + 7, y + 6);
            face(g, mc, who, phone, color, fx, y, partial);
            if (!ClientSpeech.writes() && !ClientSpeech.isRinging() && ClientSpeech.isTalking()) hint(g, mc.font, fx, y + h - 1);
            if (ClientSpeech.isRinging()) g.drawString(mc.font, Component.translatable("speech.myhunterxh.rings"), x + 7, y + 24, DIM, false);
            else write(g, mc.font, line, partial, x + 7, y + 20, INK);
        }
        g.pose().popPose();
    }

    private static void box(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, BACK);
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, NenUI.withAlpha(color, 90));
        g.fill(x, y, x + 2, y + h, color);
    }

    // ── Quién es ────────────────────────────────────────────────────────────────

    private static void head(GuiGraphics g, Font font, Speaker who, boolean phone, int color, int x, int y) {
        NenUI.fitText(g, font, who.kind() == Speaker.Kind.NEXT ? Component.translatable("speech.myhunterxh.next") : Component.literal(who.name()), x, y, phone ? TEXT_W - 42 : TEXT_W, color);
        if (!phone) return;
        // Cobertura y lo que se lleva hablando.
        for (int i = 0; i < 4; i++) g.fill(x + TEXT_W - 14 + i * 3, y + 6 - i * 2, x + TEXT_W - 12 + i * 3, y + 8, 0xFF000000 | PHONE);
        String time = ClientSpeech.seconds() / 60 + ":" + String.format("%02d", ClientSpeech.seconds() % 60);
        g.drawString(font, time, x + TEXT_W - 18 - font.width(time), y, DIM, false);
    }

    /** La cabeza asoma un poco por encima del cuadro. */
    private static void face(GuiGraphics g, Minecraft mc, Speaker who, boolean phone, int color, int x, int y, float partial) {
        int x2 = x + FACE_W, y2 = y + H - 1, cx = x + FACE_W / 2, cy = y + H / 2;
        g.fillGradient(x, y + 1, x2, y2, NenUI.withAlpha(color, 24), NenUI.withAlpha(color, 110));
        float age = ClientSpeech.age(partial);
        if (ClientSpeech.isRinging()) {
            rings(g, cx, cy, partial);
            return;
        }
        switch (who.kind()) {
            case PERSON -> {
                boolean talks = ClientSpeech.writes(), hidden = who.face().isEmpty();
                float turn = Mth.sin(age * 0.11F) * 7 + (talks ? Mth.sin(age * 0.37F) * 5 : 0), nod = talks ? Mth.sin(age * 0.62F) * 6 : Mth.sin(age * 0.09F) * 2;
                GuiActor actor = ClientSpeech.actor();
                if (hidden) g.setColor(0.05F, 0.04F, 0.08F, 1);
                boolean drawn = actor.bust(g, hidden ? "mafioso_armado" : who.face(), x, y - 16, x2, y2, turn - 14, nod);
                if (hidden) g.setColor(1, 1, 1, 1);
                if (hidden || !drawn) big(g, mc.font, "?", cx, cy - 12, 3, NenUI.withAlpha(color, 200));
                if (phone) scan(g, x, y + 1, x2, y2, age);
            }
            case VOICE -> {
                // Ondas: suben con cada palabra y se quedan en nada al callar.
                for (int i = -4; i <= 4; i++) {
                    float loud = ClientSpeech.writes() ? 1 : 0.18F, tall = (16 - Math.abs(i) * 2.6F) * loud * (0.55F + 0.45F * Mth.sin(age * 0.7F + i * 1.7F)) + 2;
                    g.fill(cx + i * 6 - 1, Math.round(cy - tall), cx + i * 6 + 2, Math.round(cy + tall), NenUI.withAlpha(color, 210));
                }
            }
            default -> {
                g.pose().pushPose();
                g.pose().translate(cx, cy + Mth.sin(age * 0.1F) * 1.5F, 0);
                g.pose().scale(2.4F, 2.4F, 1);
                g.renderItem(icon(who.kind()), -8, -8);
                g.pose().popPose();
            }
        }
    }

    /** Lo que se enseña de lo que no tiene cara. */
    public static ItemStack icon(Speaker.Kind kind) {
        return new ItemStack(switch (kind) {
            case TIP -> ModItems.NEN_BOOK.get();
            case NOTE -> Items.WRITABLE_BOOK;
            case VOICE -> Items.ECHO_SHARD;
            case NEXT -> Items.COMPASS;
            default -> Items.PAPER;
        });
    }

    /** El Teléfono, temblando, con el aro que se abre. */
    private static void rings(GuiGraphics g, int cx, int cy, float partial) {
        float left = ClientSpeech.ringing(partial);
        for (int i = 0; i < 2; i++) {
            float grown = (left * 0.09F + i * 0.5F) % 1;
            NenUI.ring(g, cx, cy, 12 + Math.round((1 - grown) * 15), 1, NenUI.withAlpha(PHONE, (int) (220 * grown)));
        }
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Mth.sin(left * 2.4F) * 11));
        g.pose().scale(1.8F, 1.8F, 1);
        g.renderItem(new ItemStack(ModItems.HUNTER_PHONE.get()), -8, -8);
        g.pose().popPose();
    }

    /** Las líneas de una pantalla: se le ve a través del Teléfono. */
    private static void scan(GuiGraphics g, int x1, int y1, int x2, int y2, float age) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 160);
        for (int y = y1 + (int) (age * 0.2F) % 3; y < y2; y += 3) g.fill(x1, y, x2, y + 1, 0x16000000 | PHONE);
        g.pose().popPose();
    }

    private static void big(GuiGraphics g, Font font, String text, int cx, int y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(cx, y, 160);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, -font.width(text) / 2, 0, color, false);
        g.pose().popPose();
    }

    // ── Lo que dice ─────────────────────────────────────────────────────────────

    private static List<FormattedText> rows(Font font, ClientSpeech.Line line) {
        Style style = line.who().kind() == Speaker.Kind.SCENE ? Style.EMPTY.withItalic(true) : Style.EMPTY;
        return font.getSplitter().splitLines(Component.literal(line.words()).withStyle(style), TEXT_W, Style.EMPTY);
    }

    /** Las últimas filas ya escritas: si no cabe todo, sube. */
    private static void write(GuiGraphics g, Font font, ClientSpeech.Line line, float partial, int x, int y, int color) {
        int left = ClientSpeech.letters(partial);
        List<FormattedText> shown = new ArrayList<>();
        for (FormattedText row : rows(font, line)) {
            if (left <= 0) break;
            shown.add(cut(row, left));
            left -= row.getString().length() + 1; // el espacio del corte
        }
        int first = Math.max(0, shown.size() - ROWS);
        for (int i = first; i < shown.size(); i++) {
            g.drawString(font, Language.getInstance().getVisualOrder(shown.get(i)), x, y + (i - first) * 10, color, false);
        }
    }

    /** Ya está entera: con qué tecla se pasa a la siguiente. */
    private static void hint(GuiGraphics g, Font font, int x, int bottom) {
        Component text = Component.literal("▶ ").append(NenKeyMappings.SPEECH_NEXT.getTranslatedKeyMessage());
        float scale = Math.min(0.75F, (FACE_W - 6F) / font.width(text));
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, bottom - 10, x + FACE_W, bottom, 0xB0080810);
        g.pose().translate(x + FACE_W / 2F, bottom - 8, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, -font.width(text) / 2, 0, INK, false);
        g.pose().popPose();
    }

    /** Las primeras letras de una fila, con sus colores. Un código de color no se parte. */
    private static FormattedText cut(FormattedText row, int most) {
        if (row.getString().length() <= most) return row;
        List<FormattedText> parts = new ArrayList<>();
        int[] left = {most};
        row.visit((style, text) -> {
            int take = Math.min(left[0], text.length());
            if (take > 0 && text.charAt(take - 1) == '§') take--;
            parts.add(FormattedText.of(text.substring(0, take), style));
            left[0] -= text.length();
            return left[0] > 0 ? Optional.empty() : FormattedText.STOP_ITERATION;
        }, Style.EMPTY);
        return FormattedText.composite(parts);
    }
}
