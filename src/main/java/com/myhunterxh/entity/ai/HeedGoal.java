package com.myhunterxh.entity.ai;

import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.happening.Talk;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/** La gente ha oído hablar de ti: si es para bien, se para y te saluda; si es para mal, se aparta. Quien vende no se va de su sitio. */
public final class HeedGoal extends Goal {

    private static final double SEES = 7;
    private static final int LASTS = 50, REST = 500;

    private final WorldNpcEntity npc;
    private final boolean stays;
    private @Nullable Player who;
    private Talk.Word word = Talk.Word.NONE;
    private int rest, left;

    public HeedGoal(WorldNpcEntity npc, boolean stays) {
        this.npc = npc;
        this.stays = stays;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (--rest > 0) return false;
        rest = reducedTickDelay(20);
        Player p = npc.level().getNearestPlayer(npc, SEES);
        INenCapability cap = p == null || p.isSpectator() ? null : NenCapabilityProvider.getOrNull(p);
        word = cap == null ? Talk.Word.NONE : cap.talk().word(npc.level().getGameTime());
        if (word == Talk.Word.NONE || stays && word == Talk.Word.BAD || StoryEncounters.belongsToStory(npc)) return false;
        who = p;
        return true;
    }

    @Override
    public boolean canContinueToUse() { return left > 0 && who != null && who.isAlive() && !npc.isAlarmed(); }

    @Override
    public void start() {
        left = adjustedTickDelay(LASTS);
        npc.getNavigation().stop();
        if (word == Talk.Word.GOOD) npc.triggerAnim("greet");
        else {
            Vec3 to = DefaultRandomPos.getPosAway(npc, 10, 5, who.position());
            if (to != null) npc.getNavigation().moveTo(to.x, to.y, to.z, 0.7);
        }
    }

    @Override
    public void tick() {
        left--;
        if (word == Talk.Word.GOOD) npc.getLookControl().setLookAt(who, 30, 30);
    }

    @Override
    public void stop() {
        who = null;
        rest = reducedTickDelay(word == Talk.Word.GOOD ? REST : 40);
    }
}
