package com.myhunterxh.nen.skills;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Habilidad base de todo usuario de Nen: encender/apagar el aura (nenActivated).
 * Con el aura encendida se consume aura pasivamente; al apagarla cesan las tecnicas.
 */
public final class AuraActivation {

    private AuraActivation() {}

    /** Alterna el aura base. Devuelve true si el estado cambio. */
    public static boolean toggle(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.AURA_ACTIVATION.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;

        boolean newState = !cap.isNenActivated();
        cap.setNenActivated(newState);

        if (!newState) {
            // Al apagar el aura se cancela cualquier tecnica activa.
            cap.setActiveTechnique(NenTechnique.NONE);
        }

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("block.enchantment_table.use"), SoundSource.PLAYERS, 0.7F, newState ? 1.0F : 0.8F);
        return true;
    }

    public static boolean canUse(INenCapability cap) {
        return SkillTree.AURA_ACTIVATION.isUnlocked(cap) && !NenCombat.isLockedOut(cap);
    }
}
