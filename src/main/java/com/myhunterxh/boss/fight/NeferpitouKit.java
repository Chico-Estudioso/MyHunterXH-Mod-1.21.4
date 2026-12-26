package com.myhunterxh.boss.fight;

import com.myhunterxh.boss.fight.Move.Pose;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/**
 * Neferpitou: velocidad. Salta encima, encadena zarpazos y, si le dejas, llama a Doctor Blythe para curarse: hay que
 * pegarle para que pare. Al final baila Terpsícora y va todavía más deprisa.
 */
final class NeferpitouKit extends BossKit {

    /** Parte de su vida que hay que quitarle mientras se cura para cortarlo. */
    private static final double INTERRUPT = 0.03;
    private Vec3 from, to;
    private int jumps;
    private double before;

    NeferpitouKit() {
        super(2, 7, 0.38, 0xFF4F9A);
        move("pitou_claw", 11, 10, 25).range(0, 4)
                .cue(b -> b.mark(CueArea.cone(b.self(), b.aim(), 3.8, 110)))
                .strike(b -> b.hitMarks(0.9, false));
        move("pounce", 13, 20, 60).range(0, 24).back(7).pose(Pose.CROUCH).weight(18).clash(1.6)
                .cue(b -> {
                    aimJump(b);
                    b.mark(CueArea.circle(to, 2.7));
                    jumps = 0;
                })
                .active(this::pounce);
        move("flurry", 10, 28, 110).range(0, 6).flurry().weight(14)
                .cue(b -> b.mark(CueArea.cone(b.self(), b.aim(), 4.6, 90)))
                .active((b, t) -> {
                    int hits = b.phase() > 1 ? 5 : 4;
                    int n = (t - 1) / 9;
                    if ((t - 1) % 9 == 0 && n < hits) {
                        b.boss.triggerAnim(Pose.JAB.hit);
                        b.sound("entity.player.attack.sweep", 0.9F, 1.4F);
                        b.sparks(b.boss.position().add(BossBrain.forward(b.aim()).scale(2)).add(0, 1, 0), 6, 0.6);
                        if (CueArea.cone(b.self(), b.aim(), 4.6, 90).contains(b.player().position())) b.hit(0.75, false);
                        if (n < hits - 1) {
                            b.turn(55);
                            b.dash(BossBrain.forward(b.aim()), 1.0);
                            b.cue(CueArea.cone(b.self(), b.aim(), 4.6, 90), 9, BossBrain.DANGER, false);
                        }
                    }
                    return t < hits * 9;
                });
        move("tail", 20, 18, 90).range(0, 5).pose(Pose.GATHER)
                .cue(b -> b.mark(CueArea.circle(b.self(), 4.7)))
                .strike(b -> {
                    b.wave(b.self(), 5.0F);
                    if (b.hitMarks(1.4, true)) b.push(1.2, 0.35);
                });
        move("doctor_blythe", 14, 16, 620).range(0, 40).back(8).pose(Pose.GATHER).weight(40)
                .when(b -> b.health() < 0.75F)
                .strike(b -> {
                    before = b.damageTaken();
                    b.boss.triggerAnim(Pose.GATHER.wind);
                    b.cue(CueArea.circle(b.self(), 2.6), 110, BossBrain.HEAL, true);
                    b.player().displayClientMessage(net.minecraft.network.chat.Component.translatable("boss.myhunterxh.blythe"), true);
                })
                .active(this::heal);
    }

    private void aimJump(BossBrain b) {
        from = b.self();
        to = b.free(b.feet());
    }

    private boolean pounce(BossBrain b, int t) {
        if (t <= 7) {
            b.leap(from, to, t, 7, 2.2);
            if (t == 7) {
                b.wave(to, 3.2F);
                b.sound("entity.goat.long_jump", 1.0F, 0.7F);
                if (CueArea.circle(to, 2.7).contains(b.player().position()) && b.hit(1.6, false)) b.push(0.7, 0.3);
                jumps++;
            }
            return true;
        }
        if (jumps >= b.phase()) return false;
        // Encadena otro salto: se vuelve a avisar, más corto.
        if (t == 9) {
            b.turn(180);
            b.boss.triggerAnim(Pose.CROUCH.wind);
            aimJump(b);
            int wait = b.ticks(11);
            CueArea area = CueArea.circle(to, 2.7);
            b.blast(area, 11 + 5, 1.6, false, () -> b.push(0.7, 0.3));
            b.later(wait, () -> b.boss.triggerAnim(Pose.CROUCH.hit));
            jumps++;
        }
        int land = 9 + b.ticks(16), leave = land - 6;
        if (t > leave && t <= land) b.leap(from, to, t - leave, 6, 1.8);
        return t < land;
    }

    private boolean heal(BossBrain b, int t) {
        if (b.damageTaken() - before >= INTERRUPT) {
            b.stagger(55);
            return true;
        }
        b.boss.heal(b.boss.getMaxHealth() * 0.0014F);
        if (t % 5 == 0) {
            b.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, b.boss.getX(), b.boss.getY() + 1.4, b.boss.getZ(), 4, 0.5, 0.6, 0.5, 0);
            b.level.sendParticles(ParticleTypes.CRIT, b.boss.getX(), b.boss.getY() + 2.8, b.boss.getZ(), 6, 0.4, 0.3, 0.4, 0.05);
        }
        return t < 110;
    }

    @Override
    public float[] phases() {
        return new float[]{0.65F, 0.3F};
    }

    @Override
    protected void onPhase(BossBrain b, int phase) {
        if (phase == 3) b.rage(1.12, 0.78);
    }

    @Override
    protected void tick(BossBrain b) {
        if (b.phase() < 3 || b.age() % 3 != 0) return;
        Vec3 c = b.boss.position();
        b.level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 1.6, c.z, 2, 0.4, 0.6, 0.4, 0.01);
        b.burst(c.add(0, 2.2, 0), 1, 0.3);
    }
}
