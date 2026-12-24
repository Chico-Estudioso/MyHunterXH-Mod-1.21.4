package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.world.entity.LivingEntity;

/**
 * Regeneracion/consumo de aura por tick. Las tasas de la config son por segundo;
 * aqui se aplican por tick (1/20 s). Logica 100% de servidor.
 */
public final class NenRegeneration {

    private static final float TICKS_PER_SECOND = 20.0F;

    private NenRegeneration() {}

    /**
     * Avanza un tick de aura para la entidad. Tambien decrementa el bloqueo de
     * Colapso de Aura. Devuelve true si el aura cambio (para sincronizar).
     */
    public static boolean tick(LivingEntity entity, INenCapability cap) {
        boolean changed = false;

        if (cap.getCollapseLockout() > 0) {
            cap.setCollapseLockout(cap.getCollapseLockout() - 1);
        }

        if (!cap.isNenUnlocked()) {
            return false;
        }

        float before = cap.getCurrentAura();
        float perTick = computeAuraDeltaPerTick(entity, cap);
        if (perTick != 0.0F) {
            cap.addAura(perTick);
            changed = cap.getCurrentAura() != before;
        }
        return changed;
    }

    /** Aura que entra (positiva) o sale (negativa) en un tick. */
    public static float computeAuraDeltaPerTick(LivingEntity entity, INenCapability cap) {
        NenConfig cfg = NenConfig.COMMON;
        // Atributo Control: las tecnicas sostenidas gastan menos.
        float upkeep = HunterAttributes.costMult(cap);
        float perSecond = switch (cap.getActiveTechnique()) {
            // Resistencia 90: Ken ya no gasta aura.
            case KEN -> HunterAttributes.has(cap, HunterAttribute.RESISTENCIA, 3) ? 0.0F
                    : -cfg.kenCostPerSecond.get().floatValue() * upkeep;
            case REN -> -cfg.renDrainPerSecond.get().floatValue() * upkeep;
            case RYU -> -cfg.ryuDrainPerSecond.get().floatValue() * upkeep;
            default -> recovery(cap);
        };
        // En: gasta por su cuenta y, mientras percibes, no recuperas.
        if (cap.isEnActive()) {
            perSecond = Math.min(0.0F, perSecond) - cfg.enCostPerSecond.get().floatValue() * upkeep;
        }
        if (perSecond > 0.0F) {
            // Ayuno de Nen (contraparte de un Hatsu propio) y Ojo de Aura con los nodos cerrados: no vuelve nada.
            if (com.myhunterxh.hatsu.custom.CustomHatsuCast.isNenFast(cap) || AuraEye.isClosed(cap)) return 0.0F;
            perSecond *= com.myhunterxh.items.AuraAppleItem.regenBoost(cap);
        }
        return perSecond / TICKS_PER_SECOND;
    }

    /**
     * Aura que vuelve por segundo en Ten, Zetsu o con el aura apagada. Es una parte del total, así que llenarse tarda lo
     * mismo a cualquier nivel: más deprisa fuera de combate, y en Zetsu más todavía, a cambio de no tener defensa.
     */
    private static float recovery(INenCapability cap) {
        NenConfig cfg = NenConfig.COMMON;
        float perSecond = cap.getMaxAura() / cfg.regenRefillSeconds.get()
                * ClanPassives.auraRegenMultiplier(cap)
                * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.regenMult(cap)
                * HunterAttributes.regenMult(cap);
        if (cap.innate().has(com.myhunterxh.nen.innate.InnateOath.AURA_LENTA)) {
            perSecond *= 1.0F - cfg.oathSlowAura.get().floatValue();
        }
        if (!com.myhunterxh.hatsu.custom.CustomHatsuCast.isInCombat(cap)) {
            perSecond *= cfg.regenOutOfCombat.get().floatValue();
        }
        if (cap.getActiveTechnique() == NenTechnique.ZETSU) return perSecond * cfg.regenZetsu.get().floatValue();
        if (cap.isNenActivated()) return perSecond;
        // Aura 30: con el aura apagada recuperas igual que encendida.
        return perSecond * (HunterAttributes.has(cap, HunterAttribute.AURA, 1)
                ? cfg.attrIdleRegen : cfg.regenAuraOff).get().floatValue();
    }

    /** Considera quieta a la entidad si su velocidad horizontal/vertical es despreciable. */
    public static boolean isMoving(LivingEntity entity) {
        double dx = entity.getX() - entity.xOld;
        double dy = entity.getY() - entity.yOld;
        double dz = entity.getZ() - entity.zOld;
        double sq = dx * dx + dy * dy + dz * dz;
        return sq > 1.0E-4;
    }
}
