package com.myhunterxh.hatsu;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tecnica Hatsu aprendible de un mentor. Diseño extensible: cada tecnica nueva solo
 * crea una subclase (o instancia) y se registra en {@link HatsuRegistry}; entonces
 * queda disponible automaticamente para aprender y aparece en la rueda de Hatsu.
 *
 * El coste de aura final depende del tipo del jugador respecto al tipo de la tecnica
 * (hexagono de adyacencia). Las tecnicas de tipo opuesto exigen nivel alto.
 */
public abstract class HatsuTechnique {

    /** Nivel minimo para aprender/usar una tecnica de tipo opuesto al del jugador. */
    public static final int OPPOSITE_TYPE_MIN_LEVEL = 80;

    private final String id;
    private final NenType type;
    private final MentorRank rank;
    private final float baseNenCost;
    private final int cooldownTicks;
    private final float trainingCost;

    protected HatsuTechnique(String id, NenType type, MentorRank rank,
                            float baseNenCost, int cooldownTicks, float trainingCost) {
        this.id = id;
        this.type = type;
        this.rank = rank;
        this.baseNenCost = baseNenCost;
        this.cooldownTicks = cooldownTicks;
        this.trainingCost = trainingCost;
    }

    public String id() { return id; }
    public NenType type() { return type; }
    public MentorRank rank() { return rank; }
    public float baseNenCost() { return baseNenCost; }
    public int cooldownTicks() { return cooldownTicks; }
    /** Aura que se invierte (de una vez) para aprender la tecnica. */
    public float trainingCost() { return trainingCost; }

    public String nameKey() { return "hatsu.myhunterxh." + id; }
    public String descKey() { return "hatsu.myhunterxh." + id + ".desc"; }

    /** Categoria del loadout (pagina) en la que aparece la tecnica. Por defecto, su tipo. */
    public HatsuCategory category() { return HatsuCategory.forType(type); }

    /** Coste de aura final para un jugador de tipo {@code playerType} (hexagono). */
    public float costFor(NenType playerType) {
        return baseNenCost * playerType.costMultiplier(type);
    }

    /**
     * Ejecuta el efecto de la tecnica en el servidor. El coste de aura y el cooldown
     * los gestiona el invocador; aqui solo va el efecto. Devuelve true si se ejecuto.
     */
    public abstract boolean execute(ServerPlayer player, INenCapability cap);

    // ── Casteo cargado (Fase 2) ──────────────────────────────────────────────
    // Por defecto las tecnicas son instantaneas (maxChargeTicks = 0). Una tecnica
    // cargable sobreescribe maxChargeTicks() (>0) y executeCharged() para escalar su
    // efecto con la fraccion de carga. Mantener pulsada la tecla carga; al soltar se lanza.

    /** Ticks maximos de carga (0 = no cargable, instantanea). */
    public int maxChargeTicks() { return 0; }

    /** True si la tecnica admite mantener pulsado para cargar. */
    public boolean isChargeable() { return maxChargeTicks() > 0; }

    /**
     * Ejecuta la tecnica con una fraccion de carga (0..1). Por defecto ignora la carga y
     * delega en {@link #execute}. Las tecnicas cargables la sobreescriben para escalar.
     */
    public boolean executeCharged(ServerPlayer player, INenCapability cap, float chargePct) {
        return execute(player, cap);
    }

    /** Coste de aura final segun la carga: mas carga, mas aura (config). */
    public float chargedCostFor(NenType playerType, float chargePct) {
        float mult = NenConfig.COMMON.hatsuChargeCostMult.get().floatValue();
        return costFor(playerType) * (1.0F + Math.max(0.0F, chargePct) * mult);
    }

    /**
     * Escala un valor de dano base por el multiplicador global de Hatsu de {@link NenConfig}.
     * Todas las tecnicas pasan su dano por aqui para ser "mas destructivas" sin hardcodear.
     * Aplica ademas el bonus de maestria del cast en curso (ver {@link #beginCast}).
     */
    protected static float scaled(float baseDamage) {
        return baseDamage * NenConfig.COMMON.hatsuDamageMultiplier.get().floatValue() * castDamageMult;
    }

    /** Como {@link #scaled} pero ademas multiplica por la carga (config charge_damage_mult). */
    protected static float scaledCharged(float baseDamage, float chargePct) {
        float mult = NenConfig.COMMON.hatsuChargeDamageMult.get().floatValue();
        return scaled(baseDamage) * (1.0F + Math.max(0.0F, chargePct) * mult);
    }

    // ── Contexto de maestria del cast en curso ───────────────────────────────
    // El servidor procesa los casts secuencialmente en su hilo principal, asi que un
    // multiplicador estatico fijado justo antes de execute() y restaurado despues es
    // seguro (no hay reentrada ni concurrencia entre casts). Lo lee {@link #scaled}.
    private static float castDamageMult = 1.0F;

    /** Fija el multiplicador de dano por maestria para el cast inmediato. */
    public static void beginCast(float damageMult) { castDamageMult = damageMult; }

    /** Restaura el multiplicador de dano a 1.0 tras el cast (usar en finally). */
    public static void endCast() { castDamageMult = 1.0F; }
}
