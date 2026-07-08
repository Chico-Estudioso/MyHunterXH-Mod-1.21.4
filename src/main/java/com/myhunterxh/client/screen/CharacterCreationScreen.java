package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.exam.PersonalityTest;
import com.myhunterxh.nen.HunterClan;
import com.myhunterxh.network.StoryChoicePacket;
import com.myhunterxh.network.SubmitCharacterPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Creación de personaje en tres pantallas internas:
 * <ol>
 *   <li><b>Test de personalidad</b> (inspirado en Hisoka): preguntas de elección múltiple
 *       que orientan (sin revelar) hacia el tipo de Nen probable.</li>
 *   <li><b>Elección de clan/apellido</b>: cada clan otorga un bonus de atributo de inicio.</li>
 *   <li><b>Resumen</b>: nombre, clan, bonus y un texto de que el Nen aún no se conoce.</li>
 * </ol>
 * Al confirmar envía {@link SubmitCharacterPacket} (respuestas + clan). No asigna Nen.
 */
public class CharacterCreationScreen extends NenScreen {

    private static final int PANEL_W = 320;
    private static final int PANEL_H = 240;

    private enum Phase { TEST, CLAN, SUMMARY, STORY }
    private Phase phase = Phase.TEST;

    private final int[] answers = new int[PersonalityTest.size()];
    private int currentQuestion = 0;
    private HunterClan chosenClan = HunterClan.NONE;

    public CharacterCreationScreen() {
        super(Component.translatable("character.myhunterxh.title"));
        for (int i = 0; i < answers.length; i++) answers[i] = -1;
    }

    @Override
    protected void init() {
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        int cx = this.width / 2;
        int cy = this.height / 2;
        int left = cx - PANEL_W / 2;
        int top = cy - PANEL_H / 2;
        int bottom = top + PANEL_H;

        switch (phase) {
            case TEST -> buildTest(left, top, bottom);
            case CLAN -> buildClan(left, top, bottom);
            case SUMMARY -> buildSummary(cx, bottom);
            case STORY -> buildStory(cx, top);
        }
    }

    private void buildTest(int left, int top, int bottom) {
        PersonalityTest.Question q = PersonalityTest.questions().get(currentQuestion);
        List<PersonalityTest.Answer> ans = q.answers();
        int y = top + 50;
        for (int i = 0; i < ans.size(); i++) {
            final int choice = i;
            String key = "personality.myhunterxh." + q.key() + "." + ans.get(i).key();
            addRenderableWidget(Button.builder(Component.translatable(key), b -> {
                answers[currentQuestion] = choice;
                if (currentQuestion < PersonalityTest.size() - 1) {
                    currentQuestion++;
                } else {
                    phase = Phase.CLAN;
                }
                rebuild();
            }).bounds(left + 20, y, PANEL_W - 40, 18).build());
            y += 21;
        }
    }

    private void buildClan(int left, int top, int bottom) {
        HunterClan[] clans = HunterClan.selectable();
        int cols = 3;
        int bw = (PANEL_W - 40) / cols - 4;
        int startY = top + 40;
        for (int i = 0; i < clans.length; i++) {
            final HunterClan clan = clans[i];
            int col = i % cols;
            int row = i / cols;
            int bx = left + 20 + col * (bw + 6);
            int by = startY + row * 24;
            addRenderableWidget(Button.builder(
                    Component.translatable(clan.getTranslationKey()),
                    b -> { chosenClan = clan; phase = Phase.SUMMARY; rebuild(); })
                    .bounds(bx, by, bw, 20).build());
        }
        // Volver al test.
        addRenderableWidget(Button.builder(Component.literal("« Volver"),
                b -> { phase = Phase.TEST; currentQuestion = 0; rebuild(); })
                .bounds(left + 20, bottom - 26, 70, 18).build());
        // Clan aleatorio: alternativa a elegirlo a mano.
        addRenderableWidget(Button.builder(Component.literal("🎲 Clan aleatorio"),
                b -> {
                    HunterClan[] sel = HunterClan.selectable();
                    chosenClan = sel[new java.util.Random().nextInt(sel.length)];
                    phase = Phase.SUMMARY;
                    rebuild();
                })
                .bounds(left + PANEL_W - 150, bottom - 26, 130, 18).build());
    }

    private void buildSummary(int cx, int bottom) {
        addRenderableWidget(Button.builder(Component.translatable("character.myhunterxh.confirm"), b -> {
            List<Integer> list = new ArrayList<>(answers.length);
            for (int a : answers) list.add(a);
            PacketDistributor.sendToServer(new SubmitCharacterPacket(list, chosenClan.getSerialName()));
            phase = Phase.STORY; // tras confirmar, ofrece seguir o no la historia
            rebuild();
        }).bounds(cx - 70, bottom - 28, 140, 20).build());
        addRenderableWidget(Button.builder(Component.literal("« Cambiar clan"),
                b -> { phase = Phase.CLAN; rebuild(); })
                .bounds(cx - 70, bottom - 52, 140, 18).build());
    }

    private void buildStory(int cx, int top) {
        addRenderableWidget(Button.builder(Component.literal("Seguir la historia"), b -> {
            PacketDistributor.sendToServer(new StoryChoicePacket(true));
            onClose();
        }).bounds(cx - 95, top + 90, 190, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Avanzar por mi cuenta"), b -> {
            PacketDistributor.sendToServer(new StoryChoicePacket(false));
            onClose();
        }).bounds(cx - 95, top + 120, 190, 22).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        NenUI.screenBackdrop(g, this.width, this.height);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int left = cx - PANEL_W / 2;
        int top = cy - PANEL_H / 2;
        Language lang = Language.getInstance();

        NenUI.screenPanel(g, left, top, PANEL_W, PANEL_H, NenUI.GOLD_DARK);
        NenUI.headerBanner(g, left + 1, top + 1, PANEL_W - 2, 20);

        switch (phase) {
            case TEST -> {
                g.drawCenteredString(font, "✦ TEST DE PERSONALIDAD ✦", cx, top + 7, NenUI.GOLD);
                g.drawCenteredString(font, "Pregunta " + (currentQuestion + 1) + "/" + PersonalityTest.size(),
                        cx, top + 24, 0xFFAAAAAA);
                PersonalityTest.Question q = PersonalityTest.questions().get(currentQuestion);
                String qText = lang.getOrDefault("personality.myhunterxh." + q.key());
                g.drawCenteredString(font, qText, cx, top + 36, 0xFFFFFFFF);
            }
            case CLAN -> {
                g.drawCenteredString(font, "✦ ELIGE TU CLAN ✦", cx, top + 7, NenUI.GOLD);
                g.drawCenteredString(font, "Cada clan otorga un bonus de inicio", cx, top + 24, 0xFFAAAAAA);
                // Bonus del clan bajo el cursor.
                HunterClan[] clans = HunterClan.selectable();
                int cols = 3, bw = (PANEL_W - 40) / cols - 4, startY = top + 40;
                for (int i = 0; i < clans.length; i++) {
                    int col = i % cols, row = i / cols;
                    int bx = left + 20 + col * (bw + 6), by = startY + row * 24;
                    if (mouseX >= bx && mouseX <= bx + bw && mouseY >= by && mouseY <= by + 20) {
                        g.drawCenteredString(font, lang.getOrDefault(clans[i].getBonusKey()),
                                cx, top + PANEL_H - 44, 0xFF9EE6FF);
                    }
                }
            }
            case SUMMARY -> {
                g.drawCenteredString(font, "✦ RESUMEN ✦", cx, top + 7, NenUI.GOLD);
                int y = top + 32;
                net.minecraft.client.player.LocalPlayer lp = net.minecraft.client.Minecraft.getInstance().player;
                String name = lp != null ? lp.getGameProfile().getName() : "Cazador";
                g.drawString(font, "Nombre: §e" + name, left + 24, y, 0xFFFFFFFF, true); y += 14;
                g.drawString(font, "Clan: §6" + lang.getOrDefault(chosenClan.getTranslationKey()),
                        left + 24, y, 0xFFFFFFFF, true); y += 14;
                g.drawString(font, "Bonus: §b" + lang.getOrDefault(chosenClan.getBonusKey()),
                        left + 24, y, 0xFFFFFFFF, true); y += 20;
                for (net.minecraft.util.FormattedCharSequence line :
                        font.split(Component.translatable("character.myhunterxh.summary_flavor"), PANEL_W - 48)) {
                    g.drawString(font, line, left + 24, y, 0xFFCCCCCC);
                    y += 11;
                }
            }
            case STORY -> {
                g.drawCenteredString(font, "✦ TU CAMINO ✦", cx, top + 7, NenUI.GOLD);
                int y = top + 32;
                for (net.minecraft.util.FormattedCharSequence line : font.split(Component.literal(
                        "Gon e Isaac Netero te observan. ¿Quieres seguir su historia o forjar tu propio camino?"),
                        PANEL_W - 48)) {
                    g.drawString(font, line, left + 24, y, 0xFFFFFFFF, false);
                    y += 11;
                }
                g.drawCenteredString(font, "§7\"Seguir la historia\": intro + diálogos guiados.", cx, top + 64, 0xFFAAAAAA);
                g.drawCenteredString(font, "§7\"Avanzar por mi cuenta\": mundo libre, sin intro.", cx, top + 152, 0xFFAAAAAA);
                g.drawCenteredString(font, "§8La historia es opcional: misma experiencia de juego.", cx, top + PANEL_H - 18, 0xFF777788);
            }
        }

        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    /** No se cierra con ESC accidentalmente durante la creación inicial. */
    @Override
    public boolean shouldCloseOnEsc() { return phase == Phase.SUMMARY || phase == Phase.STORY; }
}
