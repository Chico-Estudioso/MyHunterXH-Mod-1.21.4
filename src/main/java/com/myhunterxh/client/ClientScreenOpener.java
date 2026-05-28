package com.myhunterxh.client;

import com.myhunterxh.client.screen.ExamQuizScreen;
import com.myhunterxh.client.screen.NenRevealScreen;
import com.myhunterxh.exam.QuestionBank;
import com.myhunterxh.nen.NenType;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * Punto de entrada de cliente para abrir las pantallas del mod. Aislado en el paquete
 * cliente para que el codigo comun no cargue clases de cliente en el servidor dedicado.
 */
public final class ClientScreenOpener {

    private ClientScreenOpener() {}

    public static void openReveal(NenType type) {
        Minecraft.getInstance().setScreen(new NenRevealScreen(type));
    }

    public static void openQuiz(List<QuestionBank.Question> questions) {
        Minecraft.getInstance().setScreen(new ExamQuizScreen(questions));
    }
}
