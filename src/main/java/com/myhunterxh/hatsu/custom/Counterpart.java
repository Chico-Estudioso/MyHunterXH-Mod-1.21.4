package com.myhunterxh.hatsu.custom;

import com.myhunterxh.hatsu.HatsuCastMode;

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
    ANNOUNCE(6),          // retardo obligatorio (la "declaras")
    /** No gasta aura: gasta vida. */
    BLOOD(8, Teaching.SANGRE),
    /** Fuera de compás sale a la mitad. */
    COMPASS(6, Teaching.COMPAS);

    private final int credit;
    /** Quién la enseña, o null si la sabe todo el mundo. */
    public final Teaching teaching;

    Counterpart(int credit) { this(credit, null); }

    Counterpart(int credit, Teaching teaching) {
        this.credit = credit;
        this.teaching = teaching;
    }

    public int credit() { return credit; }

    /**
     * ¿Le quita algo a esta técnica? Si no, no da puntos: un proyectil no pierde nada por tener «alcance corto», porque el
     * alcance no lo usa.
     */
    public boolean appliesTo(CustomHatsuData d) {
        return switch (this) {
            case HIGH_COST, OVERHEAT -> !d.counterparts().contains(BLOOD); // de aura no gasta nada
            case SNIPER -> d.castMode() != HatsuCastMode.INSTANT; // al instante no hay nada que preparar
            case FRAGILE -> d.castMode() == HatsuCastMode.CHANNELED || d.castMode() == HatsuCastMode.CAST_TIME;
            case LONG_CHARGE -> d.castMode() == HatsuCastMode.CHARGE;
            case COMPASS -> d.castMode() != HatsuCastMode.CHANNELED;
            case IMPRECISE -> d.effects().contains(CustomEffect.PROJECTILE);
            case SHORT_RANGE -> HatsuDial.RANGE.usedBy(d.effects());
            case SINGLE_TARGET -> d.effects().contains(CustomEffect.PROJECTILE) && d.multishot() > 0
                    || d.effects().contains(CustomEffect.CHAIN) && d.jumps() > 1;
            default -> true;
        };
    }

    /** Dos que juntas no dejan usarla nunca. */
    public Counterpart rival() {
        return switch (this) {
            case LOW_HP_ONLY -> FULL_HP_ONLY;
            case FULL_HP_ONLY -> LOW_HP_ONLY;
            case NIGHT_ONLY -> DAY_ONLY;
            case DAY_ONLY -> NIGHT_ONLY;
            default -> null;
        };
    }

    public String key() { return name().toLowerCase(Locale.ROOT); }

    public String displayKey() { return "hatsu.myhunterxh.custom.counterpart." + key(); }

    public static Counterpart byKey(String key) {
        for (Counterpart c : values()) if (c.key().equals(key)) return c;
        return null;
    }
}
