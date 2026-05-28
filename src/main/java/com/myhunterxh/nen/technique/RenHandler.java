package com.myhunterxh.nen.technique;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import com.myhunterxh.nen.system.NenRegeneration;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Ren: carga intensa de aura. Requiere quietud absoluta; si la entidad se mueve se
 * interrumpe y el aura cargada hasta ese punto se conserva (cae a Ten).
 */
public final class RenHandler {

    private RenHandler() {}

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.REN.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;
        if (NenRegeneration.isMoving(entity)) return false; // debe iniciarse quieto

        cap.setNenActivated(true);
        cap.setActiveTechnique(NenTechnique.REN);

        entity.level().playSound(null, entity.blockPosition(),
                ModSounds.REN_ACTIVATE.get(), SoundSource.PLAYERS, 1.0F, 0.6F);
        return true;
    }

    /**
     * Comprueba en cada tick si el Ren debe interrumpirse por movimiento.
     * Devuelve true si se interrumpio (el aura ya cargada se mantiene; cae a Ten).
     */
    public static boolean tickInterrupt(LivingEntity entity, INenCapability cap) {
        if (cap.getActiveTechnique() != NenTechnique.REN) return false;
        if (NenRegeneration.isMoving(entity)) {
            cap.setActiveTechnique(NenTechnique.TEN);
            return true;
        }
        return false;
    }
}
