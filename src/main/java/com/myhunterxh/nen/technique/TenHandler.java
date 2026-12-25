package com.myhunterxh.nen.technique;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.world.entity.LivingEntity;

/**
 * Ten: capa de aura defensiva estable y tecnica pasiva por defecto. Funciona como
 * interruptor del aura: activarla enciende el aura (coste minimo por segundo) y
 * desactivarla la apaga. Otorga resistencia base a ataques de Nen.
 */
public final class TenHandler {

    private TenHandler() {}

    /** Alterna Ten/aura. Devuelve true si el estado cambio. */
    public static boolean toggle(LivingEntity entity, INenCapability cap) {
        return cap.getActiveTechnique() == NenTechnique.TEN
                ? deactivate(entity, cap)
                : activate(entity, cap);
    }

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.TEN.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;

        Stances.enter(entity, cap, NenTechnique.TEN);

        ModSounds.play(entity, ModSounds.TEN, 0.8F, 1.0F);
        return true;
    }

    /** Apaga Ten y el aura base. */
    public static boolean deactivate(LivingEntity entity, INenCapability cap) {
        if (cap.getActiveTechnique() != NenTechnique.TEN && !cap.isNenActivated()) return false;
        Stances.off(entity, cap);

        ModSounds.play(entity, ModSounds.AURA_OFF, 0.8F, 1.0F);
        return true;
    }
}
