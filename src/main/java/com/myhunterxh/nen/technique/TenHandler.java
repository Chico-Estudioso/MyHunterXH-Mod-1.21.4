package com.myhunterxh.nen.technique;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.sounds.SoundSource;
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

        // Ten requiere el aura encendida.
        cap.setNenActivated(true);
        cap.setActiveTechnique(NenTechnique.TEN);

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("ambient.cave"), SoundSource.PLAYERS, 0.4F, 1.6F);
        return true;
    }

    /** Apaga Ten y el aura base. */
    public static boolean deactivate(LivingEntity entity, INenCapability cap) {
        if (cap.getActiveTechnique() != NenTechnique.TEN && !cap.isNenActivated()) return false;
        cap.setActiveTechnique(NenTechnique.NONE);
        cap.setNenActivated(false);

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("ambient.cave"), SoundSource.PLAYERS, 0.3F, 0.9F);
        return true;
    }

    /** Resistencia (0-1) a dano de Nen mientras Ten esta activo. */
    public static float damageResistance(INenCapability cap) {
        return cap.getActiveTechnique() == NenTechnique.TEN ? 0.30F : 0.0F;
    }
}
