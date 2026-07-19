package com.myhunterxh.nen;

import com.myhunterxh.common.config.NenConfig;

/**
 * Tier de poder del usuario de Nen según su hunterLevel.
 * Controla los multiplicadores de Ko (ofensivo) y las resistencias de Ten/Ken (defensivo).
 * Todos los valores base son configurables en NenConfig.
 */
public enum NenTier {
    /** hunterLevel 0–4: equivalencia hierro. Ko×6, defensa limitada. */
    PRINCIPIANTE,
    /** hunterLevel 5–14: equivalencia netherita. Ko×12, defensa sólida. */
    AVANZADO,
    /** hunterLevel 15–29: sobrehumano. Ko×20, casi inmune a no-Nen. */
    EXPERTO,
    /** hunterLevel 30+: nivel Meruem. Ko×40, defensa rozando el límite. */
    ELITE;

    public static NenTier fromLevel(int hunterLevel) {
        if (hunterLevel >= 30) return ELITE;
        if (hunterLevel >= 15) return EXPERTO;
        if (hunterLevel >= 5)  return AVANZADO;
        return PRINCIPIANTE;
    }

    /** Multiplicador de Ko para un puño desnudo (base 1 dmg). */
    public float koMultiplier() {
        return switch (this) {
            case PRINCIPIANTE -> NenConfig.COMMON.koTierPrincipiante.get().floatValue();
            case AVANZADO     -> NenConfig.COMMON.koTierAvanzado.get().floatValue();
            case EXPERTO      -> NenConfig.COMMON.koTierExperto.get().floatValue();
            case ELITE        -> NenConfig.COMMON.koTierElite.get().floatValue();
        };
    }

    /**
     * Coste de activar Ko como fracción del aura <b>máxima</b> (no la actual), escalado por tier: a
     * mayor tier (más daño de Ko) más caro, para que Ko siga siendo una decisión táctica puntual y no
     * DPS sostenido barato. Ver {@code BALANCE.md} §2.
     */
    public float koAuraCost() {
        return switch (this) {
            case PRINCIPIANTE -> NenConfig.COMMON.koCostPrincipiante.get().floatValue();
            case AVANZADO     -> NenConfig.COMMON.koCostAvanzado.get().floatValue();
            case EXPERTO      -> NenConfig.COMMON.koCostExperto.get().floatValue();
            case ELITE        -> NenConfig.COMMON.koCostElite.get().floatValue();
        };
    }

    /** Reducción de daño entrante con TEN activo (0–1). */
    public float tenResistance() {
        return switch (this) {
            case PRINCIPIANTE -> NenConfig.COMMON.tenResistPrincipiante.get().floatValue();
            case AVANZADO     -> NenConfig.COMMON.tenResistAvanzado.get().floatValue();
            case EXPERTO      -> NenConfig.COMMON.tenResistExperto.get().floatValue();
            case ELITE        -> NenConfig.COMMON.tenResistElite.get().floatValue();
        };
    }

    /** Reducción de daño entrante con KEN o REN activo (0–1). */
    public float kenResistance() {
        return switch (this) {
            case PRINCIPIANTE -> NenConfig.COMMON.kenResistPrincipiante.get().floatValue();
            case AVANZADO     -> NenConfig.COMMON.kenResistAvanzado.get().floatValue();
            case EXPERTO      -> NenConfig.COMMON.kenResistExperto.get().floatValue();
            case ELITE        -> NenConfig.COMMON.kenResistElite.get().floatValue();
        };
    }
}
