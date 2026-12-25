package com.myhunterxh.hatsu.custom;

import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.nen.NenType;

import java.util.function.ToDoubleFunction;

/**
 * Dimensiones de <b>ventaja</b> del Creador de Hatsus. Cada una lee un valor de la {@link CustomHatsuData}
 * y cobra puntos por lo que supere su <b>nivel base gratuito</b> ({@code baseline}), a razón de
 * {@code costPerUnit} por unidad, multiplicado por la <b>afinidad</b> de tu tipo con su(s) tipo(s) de
 * origen ({@code homeA}/{@code homeB}; {@code null} = neutra, coste plano). Añadir una ventaja nueva es
 * <b>una sola entrada</b> aquí (con su getter). El cálculo lo hace {@link HatsuBalance}.
 */
public enum AdvantageDim {
    DAMAGE(4.0, 0.6, null, null, d -> d.damage()),
    EXTRA_EFFECTS(1.0, 6.0, null, null, d -> d.effects().size()),
    RANGE(12.0, 0.15, NenType.EMITTER, null, CustomHatsuData::range),
    RADIUS(2.0, 0.5, NenType.CONJURER, null, CustomHatsuData::radius),
    SPEED(1.0, 3.0, NenType.EMITTER, null, d -> d.speed()),
    DURATION(40.0, 0.05, NenType.CONJURER, null, d -> d.durationTicks()),
    PIERCE(0.0, 2.0, NenType.EMITTER, null, d -> d.pierce()),
    /** El primer salto viene con la cadena. */
    JUMPS(1.0, 2.0, NenType.EMITTER, NenType.SPECIALIST, d -> d.jumps()),
    HOMING(0.0, 4.0, NenType.EMITTER, NenType.MANIPULATOR, d -> d.homing() ? 1 : 0),
    LIFESTEAL(0.0, 10.0, NenType.ENHANCER, null, d -> d.lifesteal()),
    CRATER(0.0, 3.0, NenType.ENHANCER, NenType.TRANSMUTER, d -> d.craterRadius()),
    PULL(0.0, 4.0, NenType.MANIPULATOR, null, d -> d.pullStrength()),
    /** Cuanto MÁS bajo el enfriamiento (bajo 60 ticks), más ventaja. Cuenta el de verdad: por debajo de lo que pide lo que pega no baja. */
    FAST_COOLDOWN(0.0, 0.1, null, null, d -> Math.max(0, 60 - HatsuBalance.rest(d))),
    /** Cuanto MÁS bajo el coste de aura (bajo 20), más ventaja. */
    CHEAP(0.0, 0.3, null, null, d -> Math.max(0, 20 - HatsuBalance.aura(d))),
    /** Lanzar al instante (vs cargado/canalizado) es una ventaja. */
    INSTANT(0.0, 5.0, null, null, d -> d.castMode() == HatsuCastMode.INSTANT ? 1 : 0),
    KNOCKBACK(0.0, 2.5, NenType.ENHANCER, null, d -> d.knockback()),
    MULTISHOT(0.0, 3.0, NenType.EMITTER, null, d -> d.multishot()),
    SELF_HEAL(0.0, 1.5, NenType.CONJURER, NenType.ENHANCER, d -> d.selfHeal()),
    SELF_BUFF(0.0, 5.0, NenType.ENHANCER, NenType.TRANSMUTER, d -> d.selfBuff() ? 1 : 0),
    /** Cono del rayo más ancho de lo normal (22°) = más ventaja. */
    BEAM_ANGLE(22.0, 0.15, NenType.EMITTER, null, CustomHatsuData::beamAngle),
    /** Alcance de salto de la cadena por encima de lo normal (6 bloques) = más ventaja. */
    CHAIN_RANGE(6.0, 0.6, NenType.EMITTER, null, CustomHatsuData::chainRange),
    ECHO(0.0, 25.0, NenType.TRANSMUTER, NenType.SPECIALIST, d -> d.echo()),
    MARK(0.0, 40.0, NenType.MANIPULATOR, NenType.SPECIALIST, d -> d.mark()),
    SHIELD(0.0, 3.0, NenType.ENHANCER, NenType.CONJURER, d -> d.shield()),
    EMBER(0.0, 40.0, NenType.TRANSMUTER, NenType.ENHANCER, d -> d.ember()),
    MIRROR(0.0, 5.0, NenType.CONJURER, NenType.MANIPULATOR, d -> d.mirror() ? 1 : 0);

    private final double baseline;
    private final double costPerUnit;
    private final NenType homeA;
    private final NenType homeB;
    private final ToDoubleFunction<CustomHatsuData> value;

    AdvantageDim(double baseline, double costPerUnit, NenType homeA, NenType homeB,
                 ToDoubleFunction<CustomHatsuData> value) {
        this.baseline = baseline;
        this.costPerUnit = costPerUnit;
        this.homeA = homeA;
        this.homeB = homeB;
        this.value = value;
    }

    public double baseline() { return baseline; }
    public double costPerUnit() { return costPerUnit; }
    public NenType homeA() { return homeA; }
    public NenType homeB() { return homeB; }
    public double valueOf(CustomHatsuData data) { return value.applyAsDouble(data); }

    /** Unidades por encima del nivel base gratuito (nunca negativas). */
    public double unitsAbove(CustomHatsuData data) {
        return Math.max(0.0, valueOf(data) - baseline);
    }
}
