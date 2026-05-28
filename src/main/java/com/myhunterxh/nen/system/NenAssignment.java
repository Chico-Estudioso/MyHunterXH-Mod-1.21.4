package com.myhunterxh.nen.system;

import com.myhunterxh.nen.NenType;

import java.util.random.RandomGenerator;

/**
 * Asignacion aleatoria del tipo de Nen al desbloquearlo. Probabilidades:
 * ENHANCER 35%, TRANSMUTER 25%, EMITTER 15%, CONJURER 10%, MANIPULATOR 10%, SPECIALIST 5%.
 */
public final class NenAssignment {

    private record Weighted(NenType type, int weight) {}

    private static final Weighted[] TABLE = {
            new Weighted(NenType.ENHANCER, 35),
            new Weighted(NenType.TRANSMUTER, 25),
            new Weighted(NenType.EMITTER, 15),
            new Weighted(NenType.CONJURER, 10),
            new Weighted(NenType.MANIPULATOR, 10),
            new Weighted(NenType.SPECIALIST, 5),
    };

    private static final int TOTAL_WEIGHT;

    static {
        int sum = 0;
        for (Weighted w : TABLE) sum += w.weight();
        TOTAL_WEIGHT = sum;
    }

    private NenAssignment() {}

    /** Elige un tipo de Nen segun la tabla de pesos. */
    public static NenType roll(RandomGenerator random) {
        int roll = random.nextInt(TOTAL_WEIGHT);
        int cursor = 0;
        for (Weighted w : TABLE) {
            cursor += w.weight();
            if (roll < cursor) return w.type();
        }
        return NenType.ENHANCER;
    }

    /** Probabilidad (0-1) de obtener un tipo concreto, util para tooltips/wiki. */
    public static float probabilityOf(NenType type) {
        for (Weighted w : TABLE) {
            if (w.type() == type) return (float) w.weight() / TOTAL_WEIGHT;
        }
        return 0.0F;
    }
}
