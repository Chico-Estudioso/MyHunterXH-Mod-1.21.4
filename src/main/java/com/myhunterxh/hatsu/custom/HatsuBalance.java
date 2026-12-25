package com.myhunterxh.hatsu.custom;

import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.nen.NenType;

/**
 * Economía de puntos del Creador de Hatsus. Calcula el <b>coste de las ventajas</b> (según los
 * parámetros elegidos y la <b>afinidad</b> de tu tipo con el origen de cada ventaja) y el <b>crédito
 * de las contrapartes</b>. Una técnica es válida si su <b>saldo ≤ 0</b> (balanceada) y su coste de
 * ventajas no supera el <b>techo</b> de quien la crea ({@link Craft#budget}). Cuánto pega, y el aura y la recarga que eso pide,
 * salen de {@link #power}: es lo que impide que un Hatsu creado deje sin sentido a los demás.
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
        for (AdvantageDim a : AdvantageDim.values()) sum += dimCost(a, data, player);
        return sum;
    }

    /** Puntos que aportan las contrapartes elegidas. Las que no le quitan nada a la técnica no cuentan. */
    public static double counterpartCredit(CustomHatsuData data) {
        double c = 0.0;
        for (Counterpart cp : data.counterparts()) if (cp.appliesTo(data)) c += cp.credit();
        return c;
    }

    /** Saldo = coste de ventajas − crédito de contrapartes − puntos regalados. ≤ 0 = balanceada. */
    public static double balance(CustomHatsuData data, NenType player, Craft craft) {
        return advantageCost(data, player) - counterpartCredit(data) - craft.gift();
    }

    // ── Cuánto pega ───────────────────────────────────────────────────────────
    // En lo mismo en que se mide el daño de las demás técnicas: una de Principiante pega 7 a 9; una Avanzada, 14; las más fuertes, 28 a 33.

    /** El golpe que da el ajuste de daño: 4 a la salida, 11 con el tope de quien no ha superado ninguna Calamidad, 13 con las cinco. */
    public static double hit(CustomHatsuData d) { return 3 + 0.2 * d.damage(); }

    /** La parte del golpe que se lleva cada efecto. Con varios se reparte: entre todos pegan un 8 % más por cada uno de más. */
    public static double share(CustomHatsuData d) {
        int n = (int) d.effects().stream().filter(CustomEffect.HARMFUL::contains).count();
        return n < 2 ? 1 : (1 + 0.08 * (n - 1)) / n;
    }

    /** Lo que quita una zona a quien se queda dentro hasta el final. Canalizada sale una en cada pulso, así que cada una quita menos. */
    public static double zoneTotal(CustomHatsuData d) { return d.castMode() == HatsuCastMode.CHANNELED ? 1 : 0.9 + d.durationTicks() / 400.0; }

    /** Una semilla hay que plantarla y que la pisen: a cambio, pega más. */
    public static final double SEED = 1.25;

    /** Lo que le quita a un solo enemigo si le da todo. */
    public static double power(CustomHatsuData d) {
        double sum = 0;
        for (CustomEffect e : d.effects()) if (CustomEffect.HARMFUL.contains(e)) sum += e == CustomEffect.ZONE ? zoneTotal(d) : e == CustomEffect.SEED ? SEED : 1;
        return hit(d) * share(d) * sum * (1 + d.echo());
    }

    /** El aura que cuesta: la elegida, y nunca menos de lo que pide lo que hace. */
    public static float aura(CustomHatsuData d) {
        double least = (d.mirror() ? 2.5 : 2) * power(d) + 1.5 * d.selfHeal() + 4 * d.shield() + (d.selfBuff() ? 5 : 0) + (d.effects().contains(CustomEffect.DASH) ? d.range() / 4 : 0);
        return (float) Math.max(d.baseCost(), Math.round(least));
    }

    /** Los ticks que tarda en recargarse: los elegidos, y nunca menos de los que pide lo que hace. */
    public static int rest(CustomHatsuData d) {
        double least = 7 * power(d) + 8 * d.selfHeal() + 40 * d.shield() + 200 * d.mark() + 200 * d.ember() + (d.selfBuff() ? 60 : 0);
        if (d.effects().contains(CustomEffect.DASH)) least = Math.max(least, 20 + d.range());
        if (d.effects().contains(CustomEffect.PULL)) least = Math.max(least, 40);
        if (d.effects().contains(CustomEffect.ENSNARE)) least = Math.max(least, d.durationTicks() * 1.25); // que nadie se quede clavado para siempre
        if (d.castMode() == HatsuCastMode.CHANNELED) least *= 1.5; // aguantada pega varias veces
        return (int) Math.max(d.cooldownTicks(), Math.round(least));
    }

    /** {@code null} si la técnica es válida; si no, la clave de lang del motivo del rechazo. */
    public static String validate(CustomHatsuData data, NenType player, Craft craft) {
        if (data.effects().isEmpty()) return "hatsu.myhunterxh.custom.err_no_effect";
        if (advantageCost(data, player) > craft.budget() + 0.01) {
            return "hatsu.myhunterxh.custom.err_over_rank";
        }
        if (balance(data, player, craft) > 0.01) return "hatsu.myhunterxh.custom.err_unbalanced";
        return null;
    }
}
