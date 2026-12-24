package com.myhunterxh.boss.fight;

import com.myhunterxh.boss.fight.Move.Pose;
import com.myhunterxh.entity.NenProjectile;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Razor: balón prisionero. Su saque se devuelve con un golpe: aguanta el peloteo y el balón acabará dándole a él, que es
 * la mejor forma de romperle la guardia.
 */
final class RazorKit extends BossKit {

    private int rally, needed;
    private int balls;

    RazorKit() {
        super(7, 13, 0.26, 0xFF7A2A);
        move("razor_shove", 14, 14, 40).range(0, 4)
                .cue(b -> b.mark(CueArea.cone(b.self(), b.aim(), 3.9, 120)))
                .strike(b -> {
                    if (b.hitMarks(1.0, false)) b.push(1.2, 0.35);
                });
        serve("serve", 1).weight(18);
        serve("double_serve", 2).from(2).weight(14);
        move("spike", 18, 20, 110).range(0, 24).back(5).pose(Pose.SLAM)
                .cue(b -> {
                    b.mark(CueArea.circle(b.feet(), 3.0));
                    b.boss.setDeltaMovement(0, 0.62, 0);
                    b.boss.hasImpulse = true;
                })
                .strike(b -> {
                    Vec3 at = center(b.marks().getFirst());
                    b.wave(at, 4.0F);
                    b.sparks(at.add(0, 0.4, 0), 24, 0.8);
                    b.sound("entity.generic.explode", 0.7F, 1.4F);
                    if (b.hitMarks(1.7, true)) b.push(0.8, 0.45);
                });
        move("ball_rain", 14, 22, 210).range(0, 26).pose(Pose.GATHER).active((b, t) -> {
            if (t % 5 == 1 && t < 31) {
                CueArea area = CueArea.circle(t < 8 ? b.feet() : b.around(5.0), 2.2);
                b.blast(area, 20, 1.3, false, null);
                Vec3 at = center(area);
                int wait = b.ticks(20);
                b.spawned().add(NenProjectile.trainingBall(b.level, at.add(0, 0.55 * wait, 0), new Vec3(0, -0.55, 0), color, 1.4F));
                b.later(wait, () -> b.wave(at, 2.6F));
            }
            return t < 32 + b.ticks(20);
        });
    }

    private static Vec3 center(CueArea a) {
        return new Vec3(a.x(), a.y(), a.z());
    }

    private Move serve(String id, int count) {
        return move(id, 22, 22, 90).range(0, 26).back(9).pose(Pose.THROW)
                .cue(b -> b.mark(CueArea.line(b.self(), b.aim(), 27, 2.2)))
                .strike(b -> {
                    rally = 0;
                    needed = b.random().nextInt(b.phase() + 1);
                    balls = 0;
                    throwBall(b);
                })
                .active((b, t) -> {
                    if (count > 1 && t == 18) {
                        b.turn(180);
                        b.boss.triggerAnim(Pose.THROW.hit);
                        throwBall(b);
                    }
                    b.face(b.yawToPlayer());
                    return (balls > 0 || count > 1 && t <= 18) && t < 160;
                });
    }

    private void throwBall(BossBrain b) {
        balls++;
        NenProjectile ball = b.shoot(b.aim(), 0.72, 2.0, "orb", 2.4F).setPowerSphere(true);
        ball.onStrike(who -> struck(b, ball, who)).returnable(who -> returned(b, ball, who));
        b.sound("entity.breeze.shoot", 1.2F, 0.7F);
        watch(b, ball);
    }

    /** Cuenta el balón como perdido cuando desaparece, le dé a quien le dé. */
    private void watch(BossBrain b, NenProjectile ball) {
        b.later(1, () -> {
            if (ball.isRemoved()) balls--;
            else watch(b, ball);
        });
    }

    private void returned(BossBrain b, NenProjectile ball, LivingEntity who) {
        rally++;
        Vec3 dir = b.boss.getBoundingBox().getCenter().subtract(ball.position()).normalize();
        ball.redirect(who, dir.scale(0.95 + 0.12 * rally));
        b.sound("entity.player.attack.sweep", 1.0F, 0.8F + 0.15F * rally);
        b.sound("block.note_block.bell", 1.0F, 0.8F + 0.2F * rally);
        b.sparks(ball.position(), 12, 0.3);
    }

    private void struck(BossBrain b, NenProjectile ball, LivingEntity who) {
        if (who == b.player()) {
            if (b.hit(2.0, true)) b.push(1.2, 0.4);
            return;
        }
        if (who != b.boss) return;
        if (rally <= needed) {
            // Lo devuelve, cada vez más rápido.
            b.turn(180);
            b.boss.triggerAnim(Pose.JAB.hit);
            Vec3 dir = b.player().getBoundingBox().getCenter().subtract(ball.position()).normalize();
            ball.redirect(b.boss, dir.scale(0.78 + 0.10 * rally));
            b.sound("entity.breeze.deflect", 1.0F, 1.0F);
            return;
        }
        b.boss.hurtServer(b.level, b.player().damageSources().thrown(ball, b.player()), 20.0F);
        b.stagger(65);
    }

    @Override
    protected void onPhase(BossBrain b, int phase) {
        balls = 0;
    }

    @Override
    public double scale() {
        return 1.12;
    }
}
