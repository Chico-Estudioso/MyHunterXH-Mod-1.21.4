package com.myhunterxh.nen.technique;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Ken: defensa total. Cubre el cuerpo con aura reduciendo el dano recibido, a costa
 * de un consumo de aura por segundo mientras esta activo. Funciona como toggle.
 */
public final class KenHandler {

    private KenHandler() {}

    public static boolean toggle(LivingEntity entity, INenCapability cap) {
        return cap.getActiveTechnique() == NenTechnique.KEN
                ? deactivate(entity, cap)
                : activate(entity, cap);
    }

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.KEN.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;
        if (cap.getCurrentAura() <= 0.0F) return false;

        cap.setNenActivated(true);
        cap.setActiveTechnique(NenTechnique.KEN);

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("item.shield.block"), SoundSource.PLAYERS, 0.7F, 0.7F);
        return true;
    }

    public static boolean deactivate(LivingEntity entity, INenCapability cap) {
        if (cap.getActiveTechnique() != NenTechnique.KEN) return false;
        cap.setActiveTechnique(NenTechnique.NONE);
        cap.setNenActivated(false);

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("item.shield.block"), SoundSource.PLAYERS, 0.4F, 0.6F);
        return true;
    }

    /** Reduccion (0-1) de dano recibido mientras Ken esta activo. */
    public static float damageReduction(INenCapability cap) {
        return cap.getActiveTechnique() == NenTechnique.KEN
                ? NenConfig.COMMON.kenDamageReduction.get().floatValue()
                : 0.0F;
    }
}
