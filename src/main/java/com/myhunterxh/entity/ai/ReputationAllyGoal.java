package com.myhunterxh.entity.ai;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

/**
 * Meta de IA para Cazadores de Élite aliados: atacan a cualquier mob que esté
 * atacando a un jugador con reputaciónAsociación > 100, en un radio de 16 bloques.
 */
public class ReputationAllyGoal extends NearestAttackableTargetGoal<LivingEntity> {

    private static final int REP_THRESHOLD = 100;
    private static final int SCAN_RADIUS = 16;

    public ReputationAllyGoal(PathfinderMob mob) {
        super(mob, LivingEntity.class, 10, true, false,
                candidate -> isThreateningAlly(mob, candidate));
    }

    private static boolean isThreateningAlly(PathfinderMob hunter, LivingEntity candidate) {
        if (candidate instanceof Player) return false;
        LivingEntity target = candidate.getTarget();
        if (!(target instanceof Player player)) return false;
        INenCapability cap = player.getData(ModCapabilities.NEN);
        if (cap.getReputationAssociation() <= REP_THRESHOLD) return false;
        return hunter.distanceTo(player) <= SCAN_RADIUS;
    }
}
