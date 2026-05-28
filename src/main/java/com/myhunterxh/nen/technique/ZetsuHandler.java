package com.myhunterxh.nen.technique;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Zetsu: supresion total del aura. Vuelve al usuario invisible para Gyo, elimina
 * toda resistencia a ataques de Nen y "apaga" el ambiente sonoro (efecto cliente).
 */
public final class ZetsuHandler {

    private ZetsuHandler() {}

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.ZETSU.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;

        // El aura queda suprimida: tecnica Zetsu, aura base apagada para combate.
        cap.setActiveTechnique(NenTechnique.ZETSU);
        cap.setNenActivated(false);

        entity.level().playSound(null, entity.blockPosition(),
                ModSounds.ZETSU_ACTIVATE.get(), SoundSource.PLAYERS, 0.3F, 1.2F);
        return true;
    }

    public static boolean deactivate(INenCapability cap) {
        if (cap.getActiveTechnique() != NenTechnique.ZETSU) return false;
        cap.setActiveTechnique(NenTechnique.NONE);
        return true;
    }

    /** True si la entidad esta en Zetsu (invisible al Gyo). */
    public static boolean isSuppressed(INenCapability cap) {
        return cap.getActiveTechnique() == NenTechnique.ZETSU;
    }
}
