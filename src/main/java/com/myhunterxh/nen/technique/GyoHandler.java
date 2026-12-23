package com.myhunterxh.nen.technique;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Gyo: concentra el Nen en los ojos. Durante un tiempo limitado revela las auras
 * ocultas (jugadores en Zetsu, Nen oculto) y el tipo de las entidades cercanas. Tiene
 * duracion y cooldown; el efecto visual (revelado + vineta) lo aplica el cliente.
 * Puede cancelarse antes de que expire la duracion.
 */
public final class GyoHandler {

    private GyoHandler() {}

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.GYO.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;
        if (cap.getGyoActiveTicks() > 0 || cap.getGyoCooldownTicks() > 0) return false;

        // Solo un overlay de percepcion a la vez: activar Gyo cancela En (En XOR Gyo).
        EnHandler.deactivate(entity, cap);
        // Concentrar aura en los ojos es incompatible con la supresion total: Gyo levanta el Zetsu.
        if (cap.getActiveTechnique() == com.myhunterxh.nen.NenTechnique.ZETSU) {
            ZetsuHandler.deactivate(entity, cap);
        }

        cap.setGyoActiveTicks(Math.round(NenConfig.COMMON.gyoDurationTicks.get()
                * com.myhunterxh.nen.system.HunterAttributes.perceptionMult(cap)));

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("block.enchantment_table.use"), SoundSource.PLAYERS, 0.5F, 1.6F);
        return true;
    }

    /** Cancela Gyo si estaba activo e inicia el cooldown. Devuelve true si habia algo que cancelar. */
    public static boolean deactivate(LivingEntity entity, INenCapability cap) {
        if (cap.getGyoActiveTicks() <= 0) return false;
        cap.setGyoActiveTicks(0);
        cap.setGyoCooldownTicks(NenConfig.COMMON.gyoCooldownTicks.get());
        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("block.enchantment_table.use"), SoundSource.PLAYERS, 0.3F, 0.8F);
        return true;
    }

    /** Toggle: cancela si activo, activa si no lo esta. */
    public static boolean toggle(LivingEntity entity, INenCapability cap) {
        return cap.getGyoActiveTicks() > 0
                ? deactivate(entity, cap)
                : activate(entity, cap);
    }

    /** Avanza duracion/cooldown. Devuelve true en las transiciones (para sincronizar). */
    public static boolean tick(INenCapability cap) {
        if (cap.getGyoActiveTicks() > 0) {
            cap.setGyoActiveTicks(cap.getGyoActiveTicks() - 1);
            if (cap.getGyoActiveTicks() == 0) {
                cap.setGyoCooldownTicks(NenConfig.COMMON.gyoCooldownTicks.get());
                return true;
            }
            return false;
        }
        if (cap.getGyoCooldownTicks() > 0) {
            cap.setGyoCooldownTicks(cap.getGyoCooldownTicks() - 1);
            return cap.getGyoCooldownTicks() == 0;
        }
        return false;
    }

    public static boolean isActive(INenCapability cap) {
        return cap.getGyoActiveTicks() > 0;
    }
}
