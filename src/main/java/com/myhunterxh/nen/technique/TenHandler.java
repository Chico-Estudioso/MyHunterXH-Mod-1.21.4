package com.myhunterxh.nen.technique;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Ten: capa de aura defensiva estable. Coste pasivo bajo, compatible con el
 * movimiento normal y otorga resistencia base a ataques de Nen.
 */
public final class TenHandler {

    private TenHandler() {}

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.TEN.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;

        // Ten requiere el aura encendida.
        cap.setNenActivated(true);
        cap.setActiveTechnique(NenTechnique.TEN);

        entity.level().playSound(null, entity.blockPosition(),
                ModSounds.TEN_ACTIVATE.get(), SoundSource.PLAYERS, 0.5F, 1.0F);
        return true;
    }

    public static boolean deactivate(INenCapability cap) {
        if (cap.getActiveTechnique() != NenTechnique.TEN) return false;
        cap.setActiveTechnique(NenTechnique.NONE);
        return true;
    }

    /** Resistencia (0-1) a dano de Nen mientras Ten esta activo. */
    public static float damageResistance(INenCapability cap) {
        return cap.getActiveTechnique() == NenTechnique.TEN ? 0.30F : 0.0F;
    }
}
