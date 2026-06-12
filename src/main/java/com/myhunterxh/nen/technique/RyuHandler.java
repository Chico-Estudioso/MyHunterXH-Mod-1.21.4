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
 * Ryu: "flujo". Redistribucion del aura en tiempo real. Es la aplicacion avanzada que
 * combina ataque y defensa en una sola postura sostenida: mientras esta activa los golpes
 * pegan mas fuerte (menos que Ren) y el cuerpo conserva la resistencia base de Ten, a costa
 * de un drenaje de aura por segundo. Deliberadamente simple: una sola tecla, sin microgestion.
 * Funciona como toggle y es mutuamente excluyente con las demas posturas (Ten/Ren/Zetsu/Ken).
 */
public final class RyuHandler {

    private RyuHandler() {}

    public static boolean toggle(LivingEntity entity, INenCapability cap) {
        return cap.getActiveTechnique() == NenTechnique.RYU
                ? deactivate(entity, cap)
                : activate(entity, cap);
    }

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.RYU.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;
        if (cap.getCurrentAura() <= 0.0F) return false;

        cap.setNenActivated(true);
        cap.setActiveTechnique(NenTechnique.RYU);

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("item.trident.riptide_1"),
                SoundSource.PLAYERS, 0.5F, 1.2F);
        return true;
    }

    public static boolean deactivate(LivingEntity entity, INenCapability cap) {
        if (cap.getActiveTechnique() != NenTechnique.RYU) return false;
        cap.setActiveTechnique(NenTechnique.NONE);
        cap.setNenActivated(false);

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("item.trident.riptide_1"),
                SoundSource.PLAYERS, 0.3F, 0.8F);
        return true;
    }

    /** Multiplicador de dano ofensivo de los golpes mientras Ryu esta activo. */
    public static float offenseMultiplier() {
        return NenConfig.COMMON.ryuOffenseMultiplier.get().floatValue();
    }
}
