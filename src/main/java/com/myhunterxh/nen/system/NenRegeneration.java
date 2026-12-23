package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.world.entity.LivingEntity;

/**
 * Regeneracion/consumo de aura por tick. Las tasas de la config estan en aura/segundo;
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

    /**
     * Calcula el delta de aura por tick combinando regeneracion, coste de tecnica y
     * coste pasivo del aura activa, escalado por el multiplicador de nivel.
     */
    public static float computeAuraDeltaPerTick(LivingEntity entity, INenCapability cap) {
        NenConfig cfg = NenConfig.COMMON;
        NenTechnique tech = cap.getActiveTechnique();

        // Zetsu: el aura esta suprimida, no regenera ni se consume pasivamente.
        if (tech == NenTechnique.ZETSU) {
            return 0.0F;
        }

        float delta;
        // Atributo Control: las tecnicas sostenidas gastan menos y el aura vuelve antes.
        float upkeep = HunterAttributes.costMult(cap);
        if (tech == NenTechnique.KEN && HunterAttributes.has(cap, HunterAttribute.RESISTENCIA, 3)) {
            delta = 0.0F; // Resistencia 90: Ken ya no gasta aura
        } else if (tech == NenTechnique.KEN) {
            // Ken: defensa sostenida que drena aura (sin regen pasiva).
            float drain = cfg.regenAuraActiveCost.get().floatValue() + cfg.kenCostPerSecond.get().floatValue();
            delta = -drain * upkeep / TICKS_PER_SECOND;
        } else if (tech == NenTechnique.REN) {
            // Ren: estado sostenido que drena aura mientras se aguanta (sin regen pasiva).
            delta = -cfg.renDrainPerSecond.get().floatValue() * upkeep / TICKS_PER_SECOND;
        } else if (tech == NenTechnique.RYU) {
            // Ryu: redistribucion sostenida (ataque + defensa) que drena aura sin regen pasiva.
            delta = -cfg.ryuDrainPerSecond.get().floatValue() * upkeep / TICKS_PER_SECOND;
        } else if (!cap.isNenActivated()) {
            // Aura 30: con el aura apagada conservas parte de la regeneracion.
            delta = HunterAttributes.has(cap, HunterAttribute.AURA, 1)
                    ? passiveRegen(cap) * cfg.attrIdleRegen.get().floatValue() / TICKS_PER_SECOND : 0.0F;
        } else {
            // Aura activa (con o sin Ten): regen pasiva - coste del aura - coste de Ten.
            float regenPerSecond = passiveRegen(cap);
            float costPerSecond = cfg.regenAuraActiveCost.get().floatValue();
            if (tech == NenTechnique.TEN) {
                costPerSecond += cfg.regenTenCost.get().floatValue();
            }
            delta = (regenPerSecond - costPerSecond) / TICKS_PER_SECOND;
        }

        // En: coste adicional de percepcion mientras esta activo.
        if (cap.isEnActive()) {
            delta -= cfg.enCostPerSecond.get().floatValue() * upkeep / TICKS_PER_SECOND;
        }

        // Ayuno de Nen (contraparte de un Hatsu propio): no regeneras aura un rato.
        if (delta > 0.0F && com.myhunterxh.hatsu.custom.CustomHatsuCast.isNenFast(cap)) {
            delta = 0.0F;
        }

        // Ojo de Aura: con los nodos cerrados no vuelve nada.
        if (delta > 0.0F && AuraEye.isClosed(cap)) {
            delta = 0.0F;
        }

        // Manzana de Nen: acelera la regeneracion de aura mientras el buff este activo.
        if (delta > 0.0F) {
            delta *= com.myhunterxh.items.AuraAppleItem.regenBoost(cap);
        }
        return delta;
    }

    /** Regeneracion por segundo con el aura activa, antes de costes. */
    private static float passiveRegen(INenCapability cap) {
        // Netero (MARTIAL_FLOW): el aura fluye mas rapido, regen aumentada.
        return NenConfig.COMMON.regenBasePassive.get().floatValue() * levelMult(cap)
                * ClanPassives.auraRegenMultiplier(cap)
                * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.regenMult(cap)
                * HunterAttributes.regenMult(cap);
    }

    private static float levelMult(INenCapability cap) {
        return NenProgression.regenMultiplierForLevel(cap.getHunterLevel());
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
