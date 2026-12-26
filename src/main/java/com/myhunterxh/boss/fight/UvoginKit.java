package com.myhunterxh.boss.fight;

import com.myhunterxh.boss.fight.Move.Pose;
import com.myhunterxh.entity.NenProjectile;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Uvogin: fuerza bruta. Avisa mucho y pega como nadie. Su carga no sabe frenar: que se estampe contra una roca o contra el
 * muro y quedará aturdido.
 */
final class UvoginKit extends BossKit {

    private boolean ran;

    UvoginKit() {
        super(0, 4, 0.28, 0xFFC83C);
        move("uvogin_strike", 15, 14, 30).range(0, 4.4)
                .cue(b -> b.mark(CueArea.cone(b.self(), b.aim(), 4.2, 110)))
                .strike(b -> {
                    if (b.hitMarks(1.1, false)) b.push(0.9, 0.3);
                });
        move("big_bang", 32, 36, 170).range(0, 8).pose(Pose.SLAM).weight(16).clash(2.5)
                .cue(b -> b.mark(CueArea.circle(b.arena.clamp(b.self().add(BossBrain.forward(b.aim()).scale(2.5)), 1), 5.6)))
                .during(b -> b.sparks(b.boss.position().add(0, 2.6, 0), 2, 0.4))
                .strike(b -> {
                    CueArea a = b.marks().getFirst();
                    quake(b, new Vec3(a.x(), a.y(), a.z()), 6.5F);
                    if (b.hitMarks(2.5, true)) b.push(1.7, 0.6);
                });
        move("bull_charge", 22, 24, 150).range(0, 28).back(8).pose(Pose.CROUCH).weight(16).clashOn(1.9)
                .cue(b -> {
                    ran = false;
                    b.mark(CueArea.line(b.self(), b.aim(), 28, 3.2));
                })
                .active((b, t) -> {
                    b.sparks(b.boss.position().add(0, 0.2, 0), 2, 0.3);
                    if (t % 4 == 0) b.sound("entity.ravager.step", 1.0F, 0.7F);
                    if (!b.dash(BossBrain.forward(b.aim()), 0.95)) {
                        quake(b, b.self(), 3.5F);
                        b.stagger(60);
                        return true;
                    }
                    if (!ran && b.distance() < 1.9) {
                        ran = true;
                        if (b.hit(1.9, true)) b.push(1.9, 0.5);
                        return false;
                    }
                    return t < 40;
                });
        move("boulder", 22, 22, 120).range(0, 26).back(8).pose(Pose.SLAM)
                .strike(b -> {
                    CueArea area = CueArea.circle(b.feet(), 3.2);
                    int wait = b.ticks(22);
                    b.blast(area, 22, 1.7, true, () -> b.push(0.7, 0.45));
                    Vec3 from = b.boss.position().add(0, 2.4, 0), to = new Vec3(area.x(), area.y(), area.z());
                    b.spawned().add(NenProjectile.trainingBall(b.level, from, to.subtract(from).scale(1.0 / wait), 0xB4552D, 3.0F)
                            .setShape("bomb"));
                    b.later(wait, () -> quake(b, to, 3.6F));
                })
                .active((b, t) -> t < b.ticks(22) + 1);
        move("roar", 28, 16, 280).range(0, 7).pose(Pose.GATHER)
                .cue(b -> b.mark(CueArea.circle(b.self(), 5.5)))
                .strike(b -> {
                    b.sound("entity.ravager.roar", 1.4F, 0.7F);
                    b.wave(b.self(), 6.5F);
                    if (!b.hitMarks(0.6, true)) return;
                    b.push(1.6, 0.4);
                    b.player().addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
                });
        move("double_ring", 24, 30, 200).from(2).range(0, 9).pose(Pose.SLAM).weight(16)
                .cue(b -> b.mark(CueArea.circle(b.self(), 4.4)))
                .strike(b -> {
                    quake(b, b.self(), 5.0F);
                    if (b.hitMarks(1.7, true)) b.push(1.3, 0.4);
                    CueArea a = b.marks().getFirst();
                    b.blast(CueArea.ring(new Vec3(a.x(), a.y(), a.z()), 4.4, 10.5), 17, 1.7, true, () -> b.push(0.8, 0.5));
                    b.later(b.ticks(17), () -> quake(b, b.self(), 11.0F));
                })
                .active((b, t) -> t < b.ticks(17) + 1);
    }

    private static void quake(BossBrain b, Vec3 at, float size) {
        b.wave(at, size);
        b.sparks(at.add(0, 0.3, 0), 30, size * 0.25);
        b.level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 4, size * 0.2, 0.2, size * 0.2, 0);
        b.level.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.2, at.z, 10, size * 0.25, 0.1, size * 0.25, 0.02);
        b.sound("entity.generic.explode", 1.2F, 0.7F);
    }

    @Override
    public double scale() {
        return 1.25;
    }
}
