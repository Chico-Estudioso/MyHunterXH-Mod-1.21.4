package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.exam.QuestionBank;
import com.myhunterxh.network.SubmitExamAnswersPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Pantalla del test de conocimiento (Fase 1). Presenta las preguntas con opciones
 * A/B/C/D y un temporizador por pregunta. Recoge las respuestas y, al terminar, las
 * envía al servidor; la validación (aprobado/suspenso) es siempre del servidor.
 */
public class ExamQuizScreen extends NenScreen {

    private static final int PANEL_W = 320;
    private static final int PANEL_H = 200;

    private final List<Integer> questionIds;
    private final List<QuestionBank.Question> questions;
    private final int[] answers;
    /** Orden barajado de las opciones por pregunta (posición mostrada → índice original A/B/C/D). */
    private final int[][] optionOrder;
    private int current;
    private int secondsLeft;
    private int tickAccumulator;
    private boolean submitted;

    public ExamQuizScreen(List<Integer> questionIds, List<QuestionBank.Question> questions) {
        super(Component.translatable("screen.myhunterxh.exam_quiz"));
        this.questionIds = questionIds;
        this.questions = questions;
        this.answers = new int[questions.size()];
        java.util.Arrays.fill(this.answers, -1);
        this.secondsLeft = 60;
        // Baraja las opciones de cada pregunta una vez (que la correcta no sea siempre la "A").
        this.optionOrder = new int[questions.size()][];
        java.util.Random rng = new java.util.Random();
        for (int q = 0; q < questions.size(); q++) {
            java.util.List<Integer> idx = new ArrayList<>(List.of(0, 1, 2, 3));
            java.util.Collections.shuffle(idx, rng);
            int[] arr = new int[4];
            for (int i = 0; i < 4; i++) arr[i] = idx.get(i);
            this.optionOrder[q] = arr;
        }
    }

    @Override
    protected void init() {
        rebuildOptions();
    }

    private void rebuildOptions() {
        clearWidgets();
        if (current >= questions.size()) return;
        QuestionBank.Question q = questions.get(current);
        int bw = 220;
        int bx = this.width / 2 - bw / 2;
        int panelTop = this.height / 2 - PANEL_H / 2;
        int by = panelTop + 80;
        int[] order = optionOrder[current];
        for (int i = 0; i < 4; i++) {
            final int original = order[i]; // índice real A/B/C/D que se valida en el servidor
            String prefix = switch (i) { case 0 -> "A) "; case 1 -> "B) "; case 2 -> "C) "; default -> "D) "; };
            addRenderableWidget(Button.builder(Component.literal(prefix + q.option(original)), b -> answer(original))
                    .bounds(bx, by + i * 24, bw, 20)
                    .build());
        }
    }

    private void answer(int choice) {
        if (current < answers.length) answers[current] = choice;
        current++;
        secondsLeft = 60;
        if (current >= questions.size()) {
            finish();
        } else {
            rebuildOptions();
        }
    }

    private void finish() {
        if (submitted) return;
        submitted = true;
        List<Integer> payload = new ArrayList<>(answers.length);
        for (int a : answers) payload.add(a);
        PacketDistributor.sendToServer(new SubmitExamAnswersPacket(payload));
        onClose();
    }

    @Override
    public void tick() {
        if (current >= questions.size()) return;
        if (++tickAccumulator >= 20) {
            tickAccumulator = 0;
            if (--secondsLeft <= 0) {
                answer(-1);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        NenUI.screenBackdrop(g, this.width, this.height);
        if (current >= questions.size()) return;

        int cx = this.width / 2;
        int cy = this.height / 2;
        int panelLeft = cx - PANEL_W / 2;
        int panelTop  = cy - PANEL_H / 2;

        // Panel con cabecera dorada
        NenUI.panel(g, panelLeft, panelTop, PANEL_W, PANEL_H, NenUI.PANEL_BG, NenUI.GOLD_DARK);
        NenUI.headerBanner(g, panelLeft + 1, panelTop + 1, PANEL_W - 2, 18);

        // Progreso de preguntas
        g.drawCenteredString(this.font,
                Component.literal("✦ Examen de Cazador — Pregunta " + (current + 1) + " / " + questions.size()),
                cx, panelTop + 6, NenUI.GOLD);

        // Separador bajo cabecera
        g.fill(panelLeft + 4, panelTop + 20, panelLeft + PANEL_W - 4, panelTop + 21, NenUI.GOLD_DARK);

        // Temporizador con barra visual
        float timeFrac = secondsLeft / 60f;
        int timerColor = secondsLeft <= 10 ? 0xFFFF4040 : (secondsLeft <= 20 ? 0xFFFFAA00 : 0xFF44DDAA);
        int timerW = PANEL_W - 20;
        g.fill(panelLeft + 10, panelTop + 24, panelLeft + 10 + timerW, panelTop + 28, 0xFF1A1A1A);
        g.fill(panelLeft + 10, panelTop + 24, panelLeft + 10 + (int)(timerW * timeFrac), panelTop + 28, timerColor);
        g.drawString(this.font, secondsLeft + "s", panelLeft + PANEL_W - 28, panelTop + 24, timerColor, true);

        // Pregunta
        QuestionBank.Question q = questions.get(current);
        // Dividir texto largo en líneas
        int textW = PANEL_W - 20;
        int qy = panelTop + 36;
        for (net.minecraft.util.FormattedCharSequence line : font.split(Component.literal(q.prompt()), textW)) {
            g.drawCenteredString(this.font, line, cx, qy, NenUI.GOLD);
            qy += font.lineHeight + 1;
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (!submitted && !questions.isEmpty()) {
            finish();
            return;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
