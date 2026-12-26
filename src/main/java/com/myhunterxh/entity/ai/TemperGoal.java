package com.myhunterxh.entity.ai;

import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.boss.fight.CueArea;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.network.BossCuePacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.EnumSet;

/**
 * El genio de una presa enorme: te sigue, te pega de cerca y de vez en cuando se para, escarba y embiste. La embestida se avisa
 * en el suelo y ya no gira: con apartarse basta. Vale para cualquier animal, sepa pelear o no.
 */
public final class TemperGoal extends Goal {

    private static final int WINDUP = 24, RUN = 12, REST = 110, BITE = 26;
    private static final double SPEED = 1.0;

    private final Mob beast;
    private final float damage;
    private int rest = REST / 2, bite, aim, run;
    private float yaw;
    private boolean landed;

    public TemperGoal(Mob beast, float damage) {
        this.beast = beast;
        this.damage = damage;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() { return beast.getTarget() != null && beast.getTarget().isAlive(); }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void stop() {
        aim = run = 0;
        beast.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = beast.getTarget();
        if (target == null || !(beast.level() instanceof ServerLevel level)) return;
        if (bite > 0) bite--;
        if (run > 0) {
            charge(level);
            return;
        }
        if (aim > 0) {
            beast.getNavigation().stop();
            face();
            if (--aim == 0) {
                run = RUN;
                landed = false;
            }
            return;
        }
        beast.getLookControl().setLookAt(target, 30, 30);
        beast.getNavigation().moveTo(target, 1.1);
        if (bite == 0 && beast.isWithinMeleeAttackRange(target)) {
            bite = BITE;
            beast.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            target.hurt(beast.damageSources().mobAttack(beast), damage);
        }
        if (--rest <= 0 && beast.onGround() && beast.distanceTo(target) < 14 && beast.hasLineOfSight(target)) aim(level, target);
    }

    /** Se para, escarba y avisa por dónde va a pasar. */
    private void aim(ServerLevel level, LivingEntity target) {
        Vec3 to = target.position().subtract(beast.position());
        yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        aim = WINDUP;
        rest = REST;
        level.playSound(null, beast.blockPosition(), ModSounds.vanilla("entity.goat.screaming.prepare_ram"), beast.getSoundSource(), 1.6F, 0.5F);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, beast.getX(), beast.getY() + 0.2, beast.getZ(), 10, beast.getBbWidth() / 2, 0.1, beast.getBbWidth() / 2, 0.01);
        if (!NenConfig.COMMON.bossCues.get()) return;
        BossCuePacket cue = new BossCuePacket(CueArea.line(beast.position(), yaw, RUN * SPEED + beast.getBbWidth(), 1.0 + beast.getBbWidth()), WINDUP, BossBrain.DANGER, false);
        for (ServerPlayer p : level.players()) if (p.distanceToSqr(beast) < 48 * 48) PacketDistributor.sendToPlayer(p, cue);
    }

    private void face() {
        beast.setYRot(yaw);
        beast.yBodyRot = beast.yHeadRot = yaw;
    }

    private void charge(ServerLevel level) {
        run--;
        face();
        double rad = Math.toRadians(yaw);
        beast.setDeltaMovement(-Math.sin(rad) * SPEED, beast.getDeltaMovement().y, Math.cos(rad) * SPEED);
        beast.hasImpulse = true;
        if (landed) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, beast.getBoundingBox().inflate(0.5), e -> e != beast && e.isAlive())) {
            if (e != beast.getTarget() && !(e instanceof ServerPlayer)) continue;
            landed = true;
            e.hurt(beast.damageSources().mobAttack(beast), damage * 1.6F);
            e.knockback(1.4, Math.sin(rad), -Math.cos(rad));
        }
    }
}
