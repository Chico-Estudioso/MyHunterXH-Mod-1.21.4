package com.myhunterxh.exam;

/**
 * Fases del examen de Cazador.
 */
public enum ExamPhase {
    REGISTRATION(0, "Registro"),
    KNOWLEDGE(1, "Test de Conocimiento"),
    ENDURANCE(2, "Arena de Resistencia"),
    INGENUITY(3, "Ingenio: Crafting en Laberinto"),
    FINAL(4, "Final: Netero");

    private final int index;
    private final String displayName;

    ExamPhase(int index, String displayName) {
        this.index = index;
        this.displayName = displayName;
    }

    public int getIndex() {
        return index;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static ExamPhase byIndex(int index) {
        for (ExamPhase phase : values()) {
            if (phase.index == index) return phase;
        }
        return REGISTRATION;
    }

    public ExamPhase next() {
        int n = ordinal() + 1;
        return n < values().length ? values()[n] : FINAL;
    }
}
