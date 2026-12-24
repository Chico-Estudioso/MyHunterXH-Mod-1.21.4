package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.exam.QuestionBank;
import com.myhunterxh.network.SubmitExamAnswersPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Primera prueba del Examen de Cazador: el Examinador pregunta y tienes un minuto para cada respuesta, con el ratón o con las
 * teclas 1-4. Lo que no se contesta a tiempo cuenta como fallo, y cerrar la pantalla entrega lo que haya.
 */
public class ExamQuizScreen extends NenScreen {

    private static final int W = 440;
    private static final int H = 228;
    private static final int STAGE_W = 118;
    private static final int ROW = 28;
    private static final int SECONDS = 60;

    private final List<QuestionBank.Question> questions;
    private final int[] answers;
    /** Orden barajado de las opciones: lo que se ve en cada sitio → su índice de verdad, que es el que se envía. */
    private final List<List<Integer>> order = new ArrayList<>();
    private final GuiActor examiner = new GuiActor();
    private int current;
    private int ticks;
    private boolean submitted;

    public ExamQuizScreen(List<Integer> questionIds, List<QuestionBank.Question> questions) {
        super(Component.translatable("screen.myhunterxh.exam_quiz"));
        this.questions = questions;
        this.answers = new int[questions.size()];
        java.util.Arrays.fill(answers, -1);
        for (int q = 0; q < questions.size(); q++) {
            List<Integer> mixed = new ArrayList<>(List.of(0, 1, 2, 3));
            Collections.shuffle(mixed);
            order.add(mixed);
        }
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private int textX() { return left() + 8 + STAGE_W + 12; }
    private int textW() { return W - STAGE_W - 28; }
    private int rowY(int i) { return top() + H - 8 - (4 - i) * ROW; }

    private void answer(int choice) {
        if (current >= questions.size()) return;
        answers[current++] = choice;
        ticks = 0;
        if (current >= questions.size()) finish();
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
        if (current < questions.size() && ++ticks >= SECONDS * 20) answer(-1);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        if (current >= questions.size()) return;
        int l = left(), t = top(), x = textX(), w = textW();
        frame(g, l, t, W, H, this.title, closeLabel(), mouseX, mouseY);
        stage(g, l + 8, t + HEAD, STAGE_W, H - HEAD - 8, GOLD);
        examiner.render(g, "examiner", l + 8, t + HEAD + 4, l + 8 + STAGE_W, t + H - 12, mouseX, mouseY);

        // Por qué pregunta vas: una casilla por pregunta.
        int each = Math.min(20, w / questions.size());
        for (int i = 0; i < questions.size(); i++) {
            g.fill(x + i * each, t + 27, x + (i + 1) * each - 2, t + 31, i < current ? GOLD : i == current ? TEXT : 0xFF2C2838);
        }
        int left = SECONDS - ticks / 20;
        int color = left <= 10 ? BAD : left <= 20 ? 0xFFFFB040 : GOOD;
        String clock = left + " s";
        g.drawString(this.font, clock, x + w - this.font.width(clock), t + 26, color, false);
        bar(g, x, t + 37, w, 3, 1 - (ticks + partial) / (SECONDS * 20.0F), color);

        QuestionBank.Question q = questions.get(current);
        g.drawString(this.font, Component.translatable("screen.myhunterxh.exam_quiz.number", current + 1, questions.size()), x, t + 47, DIM, false);
        lines(g, Component.literal(q.prompt()), x, t + 60, w, 4, GOLD);
        for (int i = 0; i < 4; i++) {
            boolean hover = hit(mouseX, mouseY, x, rowY(i), w, ROW - 3);
            cell(g, x, rowY(i), w, ROW - 3, false, hover, hover ? GOLD : EDGE);
            g.drawString(this.font, "" + (i + 1), x + 8, rowY(i) + 8, hover ? GOLD : DIM, false);
            Component text = Component.literal(q.option(order.get(current).get(i)));
            if (this.font.width(text) <= w - 28) g.drawString(this.font, text, x + 20, rowY(i) + 8, hover ? GOLD : TEXT, false);
            else lines(g, text, x + 20, rowY(i) + 3, w - 26, 2, hover ? GOLD : TEXT);
        }
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            onClose();
            return true;
        }
        for (int i = 0; i < 4; i++) {
            if (hit(mx, my, textX(), rowY(i), textW(), ROW - 3)) return choose(i);
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int i = key - org.lwjgl.glfw.GLFW.GLFW_KEY_1;
        return i >= 0 && i < 4 ? choose(i) : super.keyPressed(key, scan, mods);
    }

    private boolean choose(int i) {
        if (current >= questions.size()) return true;
        click();
        answer(order.get(current).get(i));
        return true;
    }

    @Override
    public void onClose() {
        if (!submitted && !questions.isEmpty()) finish();
        else super.onClose();
    }
}
