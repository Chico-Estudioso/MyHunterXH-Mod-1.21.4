package com.myhunterxh.hatsu.custom;

import java.util.Locale;

/**
 * Catálogo de <b>contrapartes / juramentos</b> del Creador de Hatsus. Cada una <b>otorga puntos</b>
 * (crédito) que sirven para saldar el coste de las ventajas (el saldo debe quedar ≤ 0). Añadir una
 * nueva contraparte es <b>una sola entrada</b> aquí (más su lang y, cuando toque, su efecto al castear).
 *
 * <p>El {@code credit} son los puntos que aporta. La aplicación real del efecto (Sniper te inmoviliza,
 * autodaño, condición de uso…) se conecta en el casteo por fases; aquí queda su valor para el balance.
 */
public enum Counterpart {
    // ── Desventajas de manejo / riesgo ──
    SNIPER(8),            // inmóvil mientras castea
    SELF_DAMAGE(6),       // te haces daño al lanzar
    KNOCKBACK_SELF(4),    // te empuja hacia atrás
    FRAGILE(5),           // se cancela si te golpean durante el cast
    IMPRECISE(4),         // dispersión aleatoria del disparo
    FRIENDLY_FIRE(4),     // también te daña a ti/aliados
    OVERHEAT(5),          // cada uso encadenado cuesta más aura
    NEN_FAST(8),          // no regeneras aura un rato tras usarla
    NO_WEAPON(5),         // solo a mano vacía
    SINGLE_TARGET(4),     // solo un objetivo
    SHORT_RANGE(3),       // alcance recortado
    LONG_COOLDOWN(5),     // enfriamiento largo
    HIGH_COST(5),         // coste de aura alto
    LONG_CHARGE(5),       // carga larga obligatoria
    // ── Juramentos / condiciones (dan más) ──
    LOW_HP_ONLY(10),      // solo con poca vida (<30%)
    FULL_HP_ONLY(7),      // solo con vida casi llena (>90%)
    NIGHT_ONLY(6),        // solo de noche
    DAY_ONLY(6),          // solo de día
    STORM_ONLY(7),        // solo bajo lluvia/tormenta
    ONCE_PER_FIGHT(9),    // una vez por combate
    POST_LOCK(7),         // bloqueo de otras técnicas tras usarla
    ANNOUNCE(6);          // retardo obligatorio (la "declaras")

    private final int credit;

    Counterpart(int credit) { this.credit = credit; }

    public int credit() { return credit; }

    public String key() { return name().toLowerCase(Locale.ROOT); }

    public String displayKey() { return "hatsu.myhunterxh.custom.counterpart." + key(); }

    public static Counterpart byKey(String key) {
        for (Counterpart c : values()) if (c.key().equals(key)) return c;
        return null;
    }
}
