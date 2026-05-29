package com.myhunterxh.nen.technique;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Ren: estallido temporal de aura. Aumenta el pool de aura un 50% durante 30s
 * (configurable) y luego entra en cooldown de 60s. Mientras dura, las particulas
 * de aura son mas intensas (lo gestiona el cliente segun la tecnica activa).
 */
public final class RenHandler {

    private RenHandler() {}

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.REN.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;
        if (cap.getRenActiveTicks() > 0 || cap.getRenCooldownTicks() > 0) return false;

        cap.setNenActivated(true);
        cap.setActiveTechnique(NenTechnique.REN);
        cap.setRenActiveTicks(NenConfig.COMMON.renDurationTicks.get());
        // Recalcula maxAura con el boost aplicado y llena el pool ampliado.
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.lightning_bolt.thunder"), SoundSource.PLAYERS, 0.5F, 0.4F);
        return true;
    }

    /**
     * Avanza la duracion/cooldown del Ren. Al expirar el buff revierte el pool de
     * aura e inicia el cooldown. Devuelve true en las transiciones (para sincronizar).
     */
    public static boolean tick(LivingEntity entity, INenCapability cap) {
        if (cap.getRenActiveTicks() > 0) {
            cap.setRenActiveTicks(cap.getRenActiveTicks() - 1);
            if (cap.getRenActiveTicks() == 0) {
                // Fin del boost: revierte maxAura (clamp del aura actual) y arranca cooldown.
                NenProgression.recalculate(cap);
                cap.setRenCooldownTicks(NenConfig.COMMON.renCooldownTicks.get());
                if (cap.getActiveTechnique() == NenTechnique.REN) {
                    cap.setActiveTechnique(cap.isNenActivated() ? NenTechnique.TEN : NenTechnique.NONE);
                }
                return true;
            }
            return false;
        }
        if (cap.getRenCooldownTicks() > 0) {
            cap.setRenCooldownTicks(cap.getRenCooldownTicks() - 1);
            return cap.getRenCooldownTicks() == 0;
        }
        return false;
    }
}
