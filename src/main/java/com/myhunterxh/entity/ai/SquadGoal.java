package com.myhunterxh.entity.ai;

import com.myhunterxh.entity.WorldNpcEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Lo que hace alguien de un grupo cuando no está atacando: quedarse en su sitio mientras no pasa nada, y rodear a quien pelea con los suyos
 * hasta que le toca. Va por delante de las metas de atacar: mientras esta corre, aquellas no.
 */
public class SquadGoal extends Goal {

    private static final double CLOSE = 7, RANGED = 12;

    private final WorldNpcEntity mob;
    private int next;

    public SquadGoal(WorldNpcEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean waits() { return mob.squad() != null && mob.squad().waits(mob); }

    @Override
    public boolean canUse() { return mob.squad() != null && (waits() || mob.squad().restsLookingAt(mob) != null); }

    @Override
    public boolean canContinueToUse() { return canUse(); }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void start() { next = 0; }

    @Override
    public void tick() {
        if (mob.squad() == null) return;
        Vec3 still = mob.squad().restsLookingAt(mob);
        if (still != null) {
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(still.x, still.y, still.z, 10, 10);
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target == null) return;
        mob.getLookControl().setLookAt(target, 30, 30);
        if (--next > 0) return;
        next = 14 + mob.getRandom().nextInt(8);
        // Cada uno por su lado, y girando despacio: que no se amontonen ni se queden clavados.
        double angle = mob.getId() * 2.4 + mob.level().getGameTime() * 0.01, far = mob.shoots() ? RANGED : CLOSE;
        Vec3 to = target.position().add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
        mob.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
    }

    @Override
    public void stop() { mob.getNavigation().stop(); }
}
