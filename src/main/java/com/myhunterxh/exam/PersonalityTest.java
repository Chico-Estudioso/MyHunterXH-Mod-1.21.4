package com.myhunterxh.exam;

import com.myhunterxh.nen.NenType;

import java.util.List;

/**
 * Test de personalidad (inspirado en Hisoka) de la creación de personaje. Cada pregunta
 * tiene varias respuestas; cada respuesta inclina hacia un tipo de Nen probable. NO asigna
 * el Nen: solo se guardan las respuestas como datos para la prueba posterior de la Copa.
 *
 * <p>El banco vive en cliente y servidor (texto por clave de traducción). El cómputo de la
 * inclinación se hace con {@link #leaning(int[])} a partir de los índices elegidos.</p>
 */
public final class PersonalityTest {

    private PersonalityTest() {}

    /** Una pregunta con sus respuestas; cada respuesta apunta a un tipo de Nen. */
    public record Question(String key, List<Answer> answers) {}
    public record Answer(String key, NenType leaning) {}

    private static final List<Question> QUESTIONS = List.of(
            new Question("q.fight", List.of(
                    new Answer("a.head_on", NenType.ENHANCER),
                    new Answer("a.trick", NenType.TRANSMUTER),
                    new Answer("a.range", NenType.EMITTER),
                    new Answer("a.plan", NenType.CONJURER),
                    new Answer("a.control", NenType.MANIPULATOR),
                    new Answer("a.unpredictable", NenType.SPECIALIST))),
            new Question("q.value", List.of(
                    new Answer("a.loyalty", NenType.ENHANCER),
                    new Answer("a.freedom", NenType.TRANSMUTER),
                    new Answer("a.power", NenType.EMITTER),
                    new Answer("a.rules", NenType.CONJURER),
                    new Answer("a.influence", NenType.MANIPULATOR),
                    new Answer("a.mystery", NenType.SPECIALIST))),
            new Question("q.problem", List.of(
                    new Answer("a.force", NenType.ENHANCER),
                    new Answer("a.adapt", NenType.TRANSMUTER),
                    new Answer("a.distance", NenType.EMITTER),
                    new Answer("a.tools", NenType.CONJURER),
                    new Answer("a.others", NenType.MANIPULATOR),
                    new Answer("a.unique", NenType.SPECIALIST))),
            new Question("q.trust", List.of(
                    new Answer("a.everyone", NenType.ENHANCER),
                    new Answer("a.fun", NenType.TRANSMUTER),
                    new Answer("a.few", NenType.EMITTER),
                    new Answer("a.contracts", NenType.CONJURER),
                    new Answer("a.useful", NenType.MANIPULATOR),
                    new Answer("a.noone", NenType.SPECIALIST))),
            new Question("q.desire", List.of(
                    new Answer("a.strength", NenType.ENHANCER),
                    new Answer("a.thrill", NenType.TRANSMUTER),
                    new Answer("a.destruction", NenType.EMITTER),
                    new Answer("a.creation", NenType.CONJURER),
                    new Answer("a.dominion", NenType.MANIPULATOR),
                    new Answer("a.transcend", NenType.SPECIALIST)))
    );

    public static List<Question> questions() { return QUESTIONS; }
    public static int size() { return QUESTIONS.size(); }

    /**
     * Calcula el tipo de Nen hacia el que más se inclinan las respuestas (índices por
     * pregunta). Solo informativo/orientativo; no se usa para asignar el tipo real.
     */
    public static NenType leaning(int[] answerIndices) {
        int[] tally = new int[NenType.values().length];
        for (int q = 0; q < QUESTIONS.size() && q < answerIndices.length; q++) {
            List<Answer> answers = QUESTIONS.get(q).answers();
            int idx = answerIndices[q];
            if (idx >= 0 && idx < answers.size()) {
                tally[answers.get(idx).leaning().ordinal()]++;
            }
        }
        int best = -1, bestCount = -1;
        for (NenType type : NenType.values()) {
            if (type == NenType.UNKNOWN) continue;
            if (tally[type.ordinal()] > bestCount) {
                bestCount = tally[type.ordinal()];
                best = type.ordinal();
            }
        }
        return best < 0 ? NenType.ENHANCER : NenType.values()[best];
    }
}
