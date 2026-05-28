package com.myhunterxh.client.screen;

import com.myhunterxh.exam.QuestionBank;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Pantalla del test de conocimiento (Fase 1). Presenta las preguntas con opciones
 * A/B/C/D y un temporizador por pregunta. Recoge las respuestas del jugador; la
 * validacion final es responsabilidad del servidor (se enviara via paquete).
 */
public class ExamQuizScreen extends Screen {

    private final List<QuestionBank.Question> questions;
    private final int[] answers;
    private int current;
    private int secondsLeft;
    private int tickAccumulator;

    public ExamQuizScreen(List<QuestionBank.Question> questions) {
        super(Component.translatable("screen.myhunterxh.exam_quiz"));
        this.questions = questions;
        this.answers = new int[questions.size()];
        java.util.Arrays.fill(this.answers, -1);
        this.secondsLeft = 60;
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
        int by = this.height / 2 - 10;
        for (int i = 0; i < 4; i++) {
            final int choice = i;
            String prefix = switch (i) { case 0 -> "A) "; case 1 -> "B) "; case 2 -> "C) "; default -> "D) "; };
            addRenderableWidget(Button.builder(Component.literal(prefix + q.option(i)), b -> answer(choice))
                    .bounds(bx, by + i * 24, bw, 20)
                    .build());
        }
    }

    private void answer(int choice) {
        answers[current] = choice;
        current++;
        secondsLeft = 60;
        if (current >= questions.size()) {
            finish();
        } else {
            rebuildOptions();
        }
    }

    private void finish() {
        // El recuento local es informativo; la validacion autoritativa la hace el
        // servidor al recibir las respuestas (paquete de envio, fase posterior).
        onClose();
    }

    public int correctCount() {
        int correct = 0;
        for (int i = 0; i < questions.size(); i++) {
            if (answers[i] == questions.get(i).answer()) correct++;
        }
        return correct;
    }

    @Override
    public void tick() {
        if (current >= questions.size()) return;
        if (++tickAccumulator >= 20) {
            tickAccumulator = 0;
            if (--secondsLeft <= 0) {
                answer(-1); // sin respuesta: cuenta como incorrecta
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (current >= questions.size()) return;

        int cx = this.width / 2;
        QuestionBank.Question q = questions.get(current);
        graphics.drawCenteredString(this.font,
                Component.literal("Pregunta " + (current + 1) + " / " + questions.size()), cx, 30, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font,
                Component.literal(q.prompt()), cx, 55, 0xFFFFD700);
        graphics.drawCenteredString(this.font,
                Component.literal("Tiempo: " + secondsLeft + "s"), cx, this.height / 2 - 30,
                secondsLeft <= 10 ? 0xFFFF4040 : 0xFFAAAAAA);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
