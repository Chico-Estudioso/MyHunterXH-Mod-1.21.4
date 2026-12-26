package com.myhunterxh.entity.ai;

import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Quien no pelea se aparta de los golpes, y no vuelve a lo suyo hasta un rato después del último. */
public final class FleeGoal extends Goal {

    /** Respecto a su velocidad, que ya es la de quien corre. */
    private static final double SPEED = 0.95;

    private final WorldNpcEntity npc;
    private int next;

    public FleeGoal(WorldNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() { return npc.isAlarmed() && !StoryEncounters.belongsToStory(npc); }

    @Override
    public void start() { next = 0; }

    @Override
    public void tick() {
        if (--next > 0 && !npc.getNavigation().isDone()) return;
        next = adjustedTickDelay(20);
        Vec3 to = DefaultRandomPos.getPosAway(npc, 16, 7, npc.alarmedFrom());
        if (to != null) npc.getNavigation().moveTo(to.x, to.y, to.z, SPEED);
    }

    @Override
    public void stop() { npc.getNavigation().stop(); }
}
