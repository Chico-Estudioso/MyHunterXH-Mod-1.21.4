package com.myhunterxh.nen.technique;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Zetsu: supresion total del aura. Con los nodos cerrados el cuerpo descansa: es como antes vuelve
 * el aura, pero sin ninguna defensa. Vuelve al usuario indetectable para los mobs hostiles. Toggle.
 */
public final class ZetsuHandler {

    private static final double DEAGGRO_RADIUS = 32.0;
    private static final ResourceLocation SPEED_MOD_ID = MyHunterXH.id("zetsu_speed");
    private static final AttributeModifier SPEED_BOOST =
            new AttributeModifier(SPEED_MOD_ID, 0.30, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

    private ZetsuHandler() {}

    /** Alterna Zetsu. Devuelve true si el estado cambio. */
    public static boolean toggle(LivingEntity entity, INenCapability cap) {
        return isSuppressed(cap) ? deactivate(entity, cap) : activate(entity, cap);
    }

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.ZETSU.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;
        if (cap.innate().has(com.myhunterxh.nen.innate.InnateOath.SIN_ZETSU)) return false;

        // El aura queda suprimida: tecnica Zetsu, aura base apagada, percepcion En/Gyo off.
        Stances.off(entity, cap);
        cap.setActiveTechnique(NenTechnique.ZETSU);
        GyoHandler.deactivate(entity, cap);

        // Los mobs hostiles que ya nos perseguian pierden el objetivo.
        if (!entity.level().isClientSide()) {
            for (Mob mob : entity.level().getEntitiesOfClass(Mob.class,
                    entity.getBoundingBox().inflate(DEAGGRO_RADIUS))) {
                if (mob instanceof Enemy && mob.getTarget() == entity) {
                    mob.setTarget(null);
                }
            }
        }

        // Speed boost: Zetsu elimina la carga del aura, liberando el cuerpo fisico.
        var speedAttr = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.removeModifier(SPEED_MOD_ID);
            speedAttr.addTransientModifier(SPEED_BOOST);
        }

        // Limpia la impregnación de Nen del item en mano (Zetsu suprime toda el aura).
        if (!entity.level().isClientSide()) {
            com.myhunterxh.items.NenImbuedItem.clearImbue(entity.getMainHandItem());
        }

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.enderman.teleport"), SoundSource.PLAYERS, 0.4F, 1.4F);
        return true;
    }

    /** Al salir de Zetsu el aura vuelve a rodear el cuerpo. */
    public static boolean deactivate(LivingEntity entity, INenCapability cap) {
        if (cap.getActiveTechnique() != NenTechnique.ZETSU) return false;
        Stances.rest(entity, cap);
        return true;
    }

    /** Quita la ligereza del Zetsu. Solo lo llama {@link Stances}. */
    static void release(LivingEntity entity) {
        var speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED_MOD_ID);
    }

    /** True si la entidad esta en Zetsu (indetectable / invisible al Gyo). */
    public static boolean isSuppressed(INenCapability cap) {
        return cap.getActiveTechnique() == NenTechnique.ZETSU;
    }
}
