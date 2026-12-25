package com.myhunterxh.nen.technique;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.world.entity.LivingEntity;

/**
 * Ken: defensa total. Cubre el cuerpo con aura reduciendo el dano recibido, a costa
 * de un consumo de aura por segundo. Los golpes no llevan aura: es para aguantar. Al soltarlo vuelve Ten.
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

        Stances.enter(entity, cap, NenTechnique.KEN);

        ModSounds.play(entity, ModSounds.KEN, 0.8F, 1.0F);
        return true;
    }

    public static boolean deactivate(LivingEntity entity, INenCapability cap) {
        if (cap.getActiveTechnique() != NenTechnique.KEN) return false;
        Stances.rest(entity, cap);

        ModSounds.play(entity, ModSounds.STANCE_OFF, 0.7F, 0.9F);
        return true;
    }
}
