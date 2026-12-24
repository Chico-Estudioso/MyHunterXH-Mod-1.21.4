package com.myhunterxh.hatsu.custom;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import static com.myhunterxh.hatsu.custom.CustomEffect.*;

/**
 * Los ajustes de un Hatsu propio, con sus límites y los efectos que de verdad los usan (es lo que hace
 * {@link CustomHatsuTechnique}). Uno que no usa ningún efecto elegido no se enseña y vale {@link #neutral}: ni hace nada
 * ni cuesta puntos.
 */
public enum HatsuDial {
    DAMAGE(AdvantageDim.DAMAGE, 1, 40, 1, 4, CustomHatsuData::damage, PROJECTILE, BEAM, ZONE, IMPACT, CHAIN),
    RANGE(AdvantageDim.RANGE, 4, 60, 2, 12, CustomHatsuData::range, BEAM, ZONE, IMPACT, PULL, ENSNARE, CHAIN, DASH),
    RADIUS(AdvantageDim.RADIUS, 1, 12, 1, 2, CustomHatsuData::radius, ZONE, PULL, ENSNARE),
    SPEED(AdvantageDim.SPEED, 0.4, 3.5, 0.1, 1, CustomHatsuData::speed, PROJECTILE),
    MULTISHOT(AdvantageDim.MULTISHOT, 0, 4, 1, 0, CustomHatsuData::multishot, PROJECTILE),
    PIERCE(AdvantageDim.PIERCE, 0, 8, 1, 0, CustomHatsuData::pierce, PROJECTILE),
    HOMING(AdvantageDim.HOMING, 0, 1, 1, 0, d -> d.homing() ? 1 : 0, PROJECTILE),
    LIFESTEAL(AdvantageDim.LIFESTEAL, 0, 1, 0.1, 0, CustomHatsuData::lifesteal, PROJECTILE),
    CRATER(AdvantageDim.CRATER, 0, 4, 1, 0, CustomHatsuData::craterRadius, PROJECTILE),
    BEAM_ANGLE(AdvantageDim.BEAM_ANGLE, 10, 50, 4, 22, CustomHatsuData::beamAngle, BEAM),
    DURATION(AdvantageDim.DURATION, 20, 240, 10, 40, CustomHatsuData::durationTicks, ZONE, ENSNARE),
    PULL_FORCE(AdvantageDim.PULL, 0.2, 3, 0.2, 0, CustomHatsuData::pullStrength, PULL),
    JUMPS(AdvantageDim.JUMPS, 1, 8, 1, 1, CustomHatsuData::jumps, CHAIN),
    CHAIN_RANGE(AdvantageDim.CHAIN_RANGE, 3, 12, 1, 6, CustomHatsuData::chainRange, CHAIN),
    KNOCKBACK(AdvantageDim.KNOCKBACK, 0, 3, 0.5, 0, CustomHatsuData::knockback),
    SELF_HEAL(AdvantageDim.SELF_HEAL, 0, 8, 1, 0, CustomHatsuData::selfHeal),
    SELF_BUFF(AdvantageDim.SELF_BUFF, 0, 1, 1, 0, d -> d.selfBuff() ? 1 : 0),
    AURA_COST(AdvantageDim.CHEAP, 2, 60, 2, 20, CustomHatsuData::baseCost),
    COOLDOWN(AdvantageDim.FAST_COOLDOWN, 0, 200, 10, 60, CustomHatsuData::cooldownTicks);

    public final AdvantageDim dim;
    public final double min, max, step;
    /** Valor de partida: no cuesta puntos. */
    public final double neutral;
    private final ToDoubleFunction<CustomHatsuData> value;
    /** Vacío = lo usa cualquier técnica. */
    private final Set<CustomEffect> effects;

    HatsuDial(AdvantageDim dim, double min, double max, double step, double neutral, ToDoubleFunction<CustomHatsuData> value,
              CustomEffect... effects) {
        this.dim = dim;
        this.min = min;
        this.max = max;
        this.step = step;
        this.neutral = neutral;
        this.value = value;
        this.effects = effects.length == 0 ? EnumSet.noneOf(CustomEffect.class) : EnumSet.copyOf(Arrays.asList(effects));
    }

    public String key() { return "screen.myhunterxh.creator.dial." + name().toLowerCase(java.util.Locale.ROOT); }

    public double of(CustomHatsuData data) { return value.applyAsDouble(data); }

    public boolean usedBy(Collection<CustomEffect> chosen) {
        return effects.isEmpty() || chosen.stream().anyMatch(effects::contains);
    }

    public boolean isSwitch() { return min == 0 && max == 1 && step == 1; }

    /** Al paso más cercano y dentro de los límites. */
    public double snap(double v) {
        double steps = Math.round((v - min) / step);
        return Math.round(Math.clamp(min + steps * step, min, max) * 100.0) / 100.0;
    }

    /** De dónde se parte al añadir un efecto que lo usa. */
    public double start() { return Math.max(min, neutral); }
}
