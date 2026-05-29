package com.myhunterxh.nen.technique;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Zetsu: supresion total del aura. Apaga el aura (no regenera), elimina la resistencia
 * de Ten y vuelve al usuario indetectable para los mobs hostiles. Funciona como toggle.
 */
public final class ZetsuHandler {

    private static final double DEAGGRO_RADIUS = 32.0;

    private ZetsuHandler() {}

    /** Alterna Zetsu. Devuelve true si el estado cambio. */
    public static boolean toggle(LivingEntity entity, INenCapability cap) {
        return isSuppressed(cap) ? deactivate(cap) : activate(entity, cap);
    }

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.ZETSU.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;

        // El aura queda suprimida: tecnica Zetsu, aura base apagada, percepcion En off.
        cap.setActiveTechnique(NenTechnique.ZETSU);
        cap.setNenActivated(false);
        cap.setEnActive(false);

        // Los mobs hostiles que ya nos perseguian pierden el objetivo.
        if (!entity.level().isClientSide()) {
            for (Mob mob : entity.level().getEntitiesOfClass(Mob.class,
                    entity.getBoundingBox().inflate(DEAGGRO_RADIUS))) {
                if (mob instanceof Enemy && mob.getTarget() == entity) {
                    mob.setTarget(null);
                }
            }
        }

        entity.level().playSound(null, entity.blockPosition(),
                ModSounds.ZETSU_ACTIVATE.get(), SoundSource.PLAYERS, 0.3F, 1.2F);
        return true;
    }

    public static boolean deactivate(INenCapability cap) {
        if (cap.getActiveTechnique() != NenTechnique.ZETSU) return false;
        cap.setActiveTechnique(NenTechnique.NONE);
        return true;
    }

    /** True si la entidad esta en Zetsu (indetectable / invisible al Gyo). */
    public static boolean isSuppressed(INenCapability cap) {
        return cap.getActiveTechnique() == NenTechnique.ZETSU;
    }
}
