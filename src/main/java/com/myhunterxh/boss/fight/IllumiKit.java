package com.myhunterxh.boss.fight;

import com.myhunterxh.boss.fight.Move.Pose;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.technique.ZetsuHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Illumi: pelea de lejos y con agujas. Se esconde en Zetsu para salir por la espalda, y ahí es cuando más vulnerable está:
 * con En o Gyo se le ve, y un golpe lo descubre. Las agujas que entierra con In solo se ven así.
 */
final class IllumiKit extends BossKit {

    private static final int HIDDEN = 50;
    private boolean hidden;
    /** Tick en el que saltan las agujas enterradas, desde que las pone. */
    private int spring;

    IllumiKit() {
        super(6, 12, 0.30, 0x9B30FF);
        move("illumi_strike", 13, 12, 40).range(0, 3.8)
                .cue(b -> b.mark(CueArea.cone(b.self(), b.aim(), 3.6, 100)))
                .strike(b -> b.hitMarks(1.0, false));
        move("needle_fan", 18, 18, 70).range(0, 18).back(7).pose(Pose.THROW).weight(14).clash(1.4)
                .cue(b -> b.mark(CueArea.cone(b.self(), b.aim(), 14, 46)))
                .strike(b -> {
                    for (int i = -2; i <= 2; i++) b.shoot(b.aim() + i * 10, 1.35, 1.0, "dart", 0.9F);
                    b.sound("entity.arrow.shoot", 1.0F, 1.5F);
                });
        move("shadow_needle", 10, 20, 150).range(0, 24).back(6).pose(Pose.AIM).active((b, t) -> {
            if (t % 11 == 1 && t < 34) {
                b.blast(CueArea.circle(b.feet(), 1.9), 17, 0.8, false, () -> {
                    b.player().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 26, 5));
                    b.sound("block.chain.place", 1.0F, 0.7F);
                });
            }
            return t < 42;
        });
        move("buried_needles", 12, 22, 280).range(0, 24).pose(Pose.CROUCH).when(BossBrain::canVeil)
                .strike(b -> {
                    spring = b.prick();
                    double turn = b.random().nextDouble() * 360;
                    needles(b, b.feet(), spring);
                    for (int i = 0; i < 4; i++) needles(b, b.arena.clamp(b.feet().add(BossBrain.forward((float) (turn + i * 90)).scale(3.6)), 1.0), spring);
                    b.later(spring, () -> b.sound("block.chain.place", 1.2F, 0.6F));
                })
                .active((b, t) -> t <= spring + 1);
        move("vanish", 12, 24, 260).range(0, 24).pose(Pose.CROUCH).active(this::hide);
        move("puppets", 22, 20, 520).from(2).range(0, 30).pose(Pose.GATHER).weight(30)
                .when(b -> b.spawned().stream().noneMatch(e -> e instanceof WorldNpcEntity))
                .strike(this::summon);
    }

    private static void needles(BossBrain b, Vec3 at, int fall) {
        b.veil(CueArea.circle(at, 1.6), fall, 0.9, false, () -> b.player().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 5)));
        b.later(fall, () -> b.sparks(at.add(0, 0.4, 0), 8, 0.4));
    }

    private boolean hide(BossBrain b, int t) {
        INenCapability cap = NenCapabilityProvider.get(b.boss);
        if (t == 1) {
            hidden = true;
            b.burst(b.boss.getBoundingBox().getCenter(), 30, 0.5);
            ZetsuHandler.activate(b.boss, cap);
            b.boss.setInvisible(true);
        }
        if (hidden) {
            boolean seen = b.revealed();
            b.boss.setInvisible(!seen);
            b.boss.setGlowingTag(seen);
            if (!seen && t % 9 == 4) {
                // Sus pasos suenan donde él no está.
                Vec3 elsewhere = b.around(6);
                b.level.playSound(null, elsewhere.x, elsewhere.y, elsewhere.z, net.minecraft.sounds.SoundEvents.STONE_STEP, net.minecraft.sounds.SoundSource.HOSTILE, 0.9F, 0.9F);
            }
            if (t % 8 == 1) {
                Vec3 behind = b.arena.clamp(b.feet().subtract(BossBrain.forward(b.player().getYRot()).scale(3)), 1.5);
                b.boss.getNavigation().moveTo(behind.x, behind.y, behind.z, 1.25);
            }
            if (t == HIDDEN) {
                b.boss.getNavigation().stop();
                Vec3 to = b.free(b.feet().subtract(BossBrain.forward(b.player().getYRot()).scale(2.0)));
                b.boss.setPos(to);
                reveal(b);
                b.turn(180);
                b.boss.triggerAnim(Pose.JAB.wind);
                b.blast(CueArea.circle(b.self(), 3.2), 14, 1.9, true, () -> b.push(0.9, 0.3));
            }
            return true;
        }
        int hit = HIDDEN + b.ticks(14);
        if (t == hit) b.boss.triggerAnim(Pose.JAB.hit);
        return t < hit + 2;
    }

    private void reveal(BossBrain b) {
        if (!hidden) return;
        hidden = false;
        b.boss.setInvisible(false);
        b.boss.setGlowingTag(false);
        ZetsuHandler.deactivate(b.boss, NenCapabilityProvider.get(b.boss));
        b.burst(b.boss.getBoundingBox().getCenter(), 24, 0.5);
    }

    @Override
    protected float onHurt(BossBrain b, float amount) {
        if (hidden) {
            reveal(b);
            b.stagger(55);
        }
        return amount;
    }

    @Override
    protected void onPhase(BossBrain b, int phase) {
        reveal(b);
    }

    private void summon(BossBrain b) {
        for (int side : new int[]{-1, 1}) {
            Vec3 at = b.free(b.boss.position().add(BossBrain.forward(b.aim() + 90 * side).scale(3)));
            WorldNpcEntity puppet = ModWorldNpcs.MAFIOSO_ARMADO.get().spawn(b.level, BlockPos.containing(at), MobSpawnType.EVENT);
            if (puppet == null) continue;
            puppet.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(b.damage(1.2));
            puppet.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.30);
            puppet.setCustomName(net.minecraft.network.chat.Component.translatable("boss.myhunterxh.puppet"));
            puppet.setTarget(b.player());
            b.own(puppet);
            b.burst(puppet.getBoundingBox().getCenter(), 12, 0.3);
        }
    }
}
