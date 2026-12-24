package com.myhunterxh.hatsu.custom;

import com.myhunterxh.nen.NenType;

/**
 * Economía de puntos del Creador de Hatsus. Calcula el <b>coste de las ventajas</b> (según los
 * parámetros elegidos y la <b>afinidad</b> de tu tipo con el origen de cada ventaja) y el <b>crédito
 * de las contrapartes</b>. Una técnica es válida si su <b>saldo ≤ 0</b> (balanceada) y su coste de
 * ventajas no supera el <b>techo por rango de Cazador</b> (para que no sea más fuerte que los Hatsus
 * existentes salvo a rango alto).
 *
 * <p>Todo es data-driven: el catálogo vive en {@link AdvantageDim} y {@link Counterpart}; añadir una
 * ventaja o contraparte no toca esta clase.
 */
public final class HatsuBalance {

    private HatsuBalance() {}

    /** Multiplicador de coste por afinidad de tipo (d0 ×0.7, adyacente ×0.9, 2 ×1.15, opuesto ×1.4). */
    public static double affinityMult(NenType player, NenType homeA, NenType homeB) {
        if (homeA == null) return 1.0; // ventaja neutra: coste plano
        int d = player.hexDistance(homeA);
        if (homeB != null) d = Math.min(d, player.hexDistance(homeB));
        if (player == NenType.SPECIALIST) d = Math.min(d, 1); // comodín: nunca paga lejanía
        return switch (d) {
            case 0 -> 0.7;
            case 1 -> 0.9;
            case 2 -> 1.15;
            default -> 1.4;
        };
    }

    /** Coste en puntos de una sola dimensión de ventaja (para mostrarlo por parámetro en la GUI). */
    public static double dimCost(AdvantageDim a, CustomHatsuData data, NenType player) {
        double units = a.unitsAbove(data);
        if (units <= 0) return 0.0;
        return units * a.costPerUnit() * affinityMult(player, a.homeA(), a.homeB());
    }

    /** Coste total en puntos de las ventajas de la técnica para {@code player}. */
    public static double advantageCost(CustomHatsuData data, NenType player) {
        double sum = 0.0;
        for (AdvantageDim a : AdvantageDim.values()) {
            double units = a.unitsAbove(data);
            if (units <= 0) continue;
            sum += units * a.costPerUnit() * affinityMult(player, a.homeA(), a.homeB());
        }
        return sum;
    }

    /** Puntos que aportan las contrapartes elegidas. Las que no le quitan nada a la técnica no cuentan. */
    public static double counterpartCredit(CustomHatsuData data) {
        double c = 0.0;
        for (Counterpart cp : data.counterparts()) if (cp.appliesTo(data)) c += cp.credit();
        return c;
    }

    /** Saldo = coste de ventajas − crédito de contrapartes. ≤ 0 = balanceada. */
    public static double balance(CustomHatsuData data, NenType player) {
        return advantageCost(data, player) - counterpartCredit(data);
    }

    /** Presupuesto máximo de ventajas según el nivel de Cazador (techo de poder). */
    public static double maxBudget(int hunterLevel) {
        return 8.0 + Math.max(0, hunterLevel) * 1.5; // ~8 a nivel 0, ~23 a 10, ~53 a 30
    }

    /** {@code null} si la técnica es válida; si no, la clave de lang del motivo del rechazo. */
    public static String validate(CustomHatsuData data, NenType player, int hunterLevel) {
        if (data.effects().isEmpty()) return "hatsu.myhunterxh.custom.err_no_effect";
        if (advantageCost(data, player) > maxBudget(hunterLevel) + 0.01) {
            return "hatsu.myhunterxh.custom.err_over_rank";
        }
        if (balance(data, player) > 0.01) return "hatsu.myhunterxh.custom.err_unbalanced";
        return null;
    }
}
