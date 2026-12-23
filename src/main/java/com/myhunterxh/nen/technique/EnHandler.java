package com.myhunterxh.nen.technique;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * En: percepcion de aura. Toggle que permite sentir el Nen de las entidades cercanas
 * dentro de un radio que escala con el nivel. Drena aura por segundo mientras esta
 * activo (mas que Ten). El resaltado se renderiza solo en el cliente del que activa En.
 */
public final class EnHandler {

    private EnHandler() {}

    public static boolean toggle(LivingEntity entity, INenCapability cap) {
        return cap.isEnActive() ? deactivate(entity, cap) : activate(entity, cap);
    }

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!cap.isNenUnlocked()) return false;
        if (NenCombat.isLockedOut(cap)) return false;
        if (cap.getCurrentAura() <= 0.0F) return false;

        // Solo un overlay de percepcion a la vez: activar En cancela Gyo (En XOR Gyo).
        GyoHandler.deactivate(entity, cap);
        // No se puede percibir aura estando en supresion total: En levanta el Zetsu.
        if (cap.getActiveTechnique() == com.myhunterxh.nen.NenTechnique.ZETSU) {
            ZetsuHandler.deactivate(entity, cap);
        }

        cap.setNenActivated(true);
        cap.setEnActive(true);

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("block.enchantment_table.use"), SoundSource.PLAYERS, 0.5F, 1.3F);
        return true;
    }

    public static boolean deactivate(LivingEntity entity, INenCapability cap) {
        if (!cap.isEnActive()) return false;
        cap.setEnActive(false);

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("block.enchantment_table.use"), SoundSource.PLAYERS, 0.4F, 0.9F);
        return true;
    }

    /** Radio de percepcion en bloques, ya con el atributo Percepcion. */
    public static double perceptionRadius(INenCapability cap) {
        return perceptionRadius(cap.getHunterLevel())
                * com.myhunterxh.nen.system.HunterAttributes.perceptionMult(cap);
    }

    /** Radio por nivel: base al nivel 1, max al nivel 100. */
    private static double perceptionRadius(int hunterLevel) {
        int base = NenConfig.COMMON.enRadiusBase.get();
        int max = NenConfig.COMMON.enRadiusMax.get();
        float t = Math.max(0.0F, Math.min(1.0F, (hunterLevel - 1) / 99.0F));
        return base + (max - base) * t;
    }
}
