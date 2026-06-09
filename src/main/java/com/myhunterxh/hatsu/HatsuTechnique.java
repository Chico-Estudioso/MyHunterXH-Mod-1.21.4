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

    /**
     * Escala un valor de dano base por el multiplicador global de Hatsu de {@link NenConfig}.
     * Todas las tecnicas pasan su dano por aqui para ser "mas destructivas" sin hardcodear.
     */
    protected static float scaled(float baseDamage) {
        return baseDamage * NenConfig.COMMON.hatsuDamageMultiplier.get().floatValue();
    }
}
