package com.myhunterxh.entity.ai;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;
import java.util.List;

/**
 * Meta de IA para Cazadores de Élite aliados: en cada tick buscan un mob cercano
 * que esté atacando a un jugador con reputaciónAsociación > 100 y lo marcan como
 * objetivo. Se ejecuta solo en servidor.
 */
public class ReputationAllyGoal extends Goal {

    private static final int REP_THRESHOLD = 100;
    private static final double SCAN_RADIUS = 16.0;
    private static final int RECALC_INTERVAL = 20;

    private final PathfinderMob hunter;
    private int tickDelay = 0;

    public ReputationAllyGoal(PathfinderMob hunter) {
        this.hunter = hunter;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (tickDelay-- > 0) return false;
        tickDelay = RECALC_INTERVAL;
        return findTarget() != null;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = hunter.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public void start() {
        LivingEntity target = findTarget();
        hunter.setTarget(target);
    }

    private LivingEntity findTarget() {
        AABB box = hunter.getBoundingBox().inflate(SCAN_RADIUS);
        List<Mob> candidates = hunter.level().getEntitiesOfClass(Mob.class, box,
                e -> e != hunter && e.isAlive() && isThreateningAlly(e));
        if (candidates.isEmpty()) return null;
        candidates.sort((a, b) -> Double.compare(
                hunter.distanceToSqr(a), hunter.distanceToSqr(b)));
        return candidates.get(0);
    }

    private boolean isThreateningAlly(Mob candidate) {
        LivingEntity target = candidate.getTarget();
        if (!(target instanceof Player player)) return false;
        INenCapability cap = player.getData(ModCapabilities.NEN);
        return cap.getReputationAssociation() > REP_THRESHOLD;
    }
}
