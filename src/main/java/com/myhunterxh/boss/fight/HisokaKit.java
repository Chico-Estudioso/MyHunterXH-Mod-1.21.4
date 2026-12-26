package com.myhunterxh.boss.fight;

import com.myhunterxh.boss.fight.Move.Pose;
import net.minecraft.world.phys.Vec3;

/**
 * Hisoka: te engaña. La goma te trae hacia él, el combo cambia de ritmo en el tercer golpe y el amago avisa por un lado para
 * pegar por el otro: con En o Gyo se ve cuál es el de verdad. También esconde goma en el suelo con In y, desde la mitad, su barra
 * no dice la verdad.
 */
final class HisokaKit extends BossKit {

    private CueArea real;
    private boolean caught;
    /** Tick en el que tira de la goma escondida, desde que la pone. */
    private int snap;
    /** Lo último que se le vio de vida mirándolo de verdad. */
    private float seen = 1.0F;

    HisokaKit() {
        super(2, 7, 0.33, 0xFF5FA8);
        move("hisoka_strike", 12, 12, 30).range(0, 3.8)
                .cue(b -> b.mark(CueArea.cone(b.self(), b.aim(), 3.6, 100)))
                .strike(b -> b.hitMarks(1.0, false));
        move("card_fan", 14, 16, 80).range(0, 20).back(6).pose(Pose.THROW)
                .cue(b -> b.mark(CueArea.cone(b.self(), b.aim(), 16, 34)))
                .active((b, t) -> {
                    if (t % 9 == 1 && t < 25) {
                        b.turn(35);
                        b.boss.triggerAnim(Pose.THROW.hit);
                        for (int i = -1; i <= 1; i++) b.shoot(b.aim() + i * 9, 1.25, 0.8, "disc", 0.8F);
                        b.sound("item.trident.throw", 0.6F, 1.8F);
                    }
                    return t < 26;
                });
        move("bungee_gum", 17, 24, 140).range(0, 17).back(7).pose(Pose.AIM).weight(14).clash(1.8)
                .cue(b -> b.mark(CueArea.line(b.self(), b.aim(), 17, 1.8)))
                .strike(this::pull)
                .active((b, t) -> {
                    if (!caught) return false;
                    if (t == 7) {
                        b.turn(180);
                        b.boss.triggerAnim(Pose.JAB.wind);
                        b.blast(CueArea.circle(b.self(), 3.4), 13, 1.8, true, () -> b.push(1.1, 0.35));
                    }
                    if (t == 7 + b.ticks(13)) b.boss.triggerAnim(Pose.JAB.hit);
                    return t < 9 + b.ticks(13);
                });
        move("feint", 24, 20, 160).range(0, 7).pose(Pose.GATHER).weight(12).cue(this::feint)
                .during(b -> {
                    // Sin En ni Gyo, el golpe de verdad solo se ve al final.
                    if (!b.marks().contains(real) && left(b) <= 10) {
                        b.marks().add(real);
                        b.cue(real, left(b), BossBrain.DANGER, false);
                    }
                })
                .strike(b -> {
                    b.wave(b.self(), 6.0F);
                    if (real.contains(b.player().position()) && b.hit(1.6, true)) b.push(0.9, 0.3);
                });
        move("hidden_gum", 12, 26, 260).range(0, 15).pose(Pose.AIM).when(BossBrain::canVeil)
                .strike(b -> {
                    caught = false;
                    snap = b.prick();
                    b.veil(CueArea.circle(b.feet(), 2.4), snap, 0.4, false, () -> {
                        caught = true;
                        b.shove(b.self().subtract(b.feet()).normalize(), Math.min(1.9, b.distance() * 0.21), 0.25);
                        b.sound("block.slime_block.place", 1.2F, 0.7F);
                    });
                })
                .active((b, t) -> {
                    b.face(b.yawToPlayer());
                    if (t <= snap) return true;
                    if (!caught) return false;
                    if (t == snap + 6) {
                        b.turn(180);
                        b.boss.triggerAnim(Pose.JAB.wind);
                        b.blast(CueArea.circle(b.self(), 3.4), 13, 1.5, true, () -> b.push(1.1, 0.35));
                    }
                    if (t == snap + 6 + b.ticks(13)) b.boss.triggerAnim(Pose.JAB.hit);
                    return t < snap + 8 + b.ticks(13);
                });
        move("combo", 8, 26, 130).range(0, 11).flurry().pose(Pose.CROUCH).active(this::combo);
    }

    /** Tapa sus heridas: desde la segunda fase, la barra se queda en lo último que se le vio con En o Gyo. */
    @Override
    protected float shownHealth(BossBrain b) {
        if (b.phase() < 2 || b.revealed()) seen = b.health();
        return seen;
    }

    private int feintEnd;

    private int left(BossBrain b) {
        return feintEnd - b.age();
    }

    private void feint(BossBrain b) {
        int ticks = b.ticks(24);
        feintEnd = b.age() + ticks;
        CueArea front = CueArea.cone(b.self(), b.aim(), 6.5, 180), back = CueArea.cone(b.self(), b.aim() + 180, 6.5, 180);
        boolean trick = b.random().nextInt(10) < 6;
        real = trick ? back : front;
        if (!trick) {
            b.mark(front);
        } else if (b.revealed()) {
            b.cue(front, ticks, BossBrain.FAKE, false);
            b.mark(back);
        } else {
            b.cue(front, ticks, BossBrain.DANGER, false);
        }
    }

    private void pull(BossBrain b) {
        caught = b.inMarks() && b.sees();
        Vec3 from = b.boss.getBoundingBox().getCenter(), to = caught ? b.player().getBoundingBox().getCenter()
                : from.add(BossBrain.forward(b.aim()).scale(16));
        for (int i = 0; i <= 14; i++) b.burst(from.lerp(to, i / 14.0), 1, 0.02);
        if (!caught) return;
        b.hit(0.4, false);
        b.shove(b.self().subtract(b.feet()).normalize(), Math.min(1.9, b.distance() * 0.21), 0.25);
        b.sound("block.slime_block.place", 1.2F, 0.7F);
    }

    /** Tres golpes (cuatro en la segunda fase). El penúltimo hace esperar y el último, el fuerte, da tiempo a salir. */
    private static final int[] BEATS = {1, 15, 37, 51};
    private Vec3 start, goal;
    private int beat;

    private boolean combo(BossBrain b, int t) {
        int last = b.phase() > 1 ? 4 : 3;
        if (t == 1) beat = 0;
        if (beat < last && t == BEATS[beat]) {
            start = b.self();
            Vec3 lead = b.player().getDeltaMovement().multiply(4, 0, 4);
            goal = b.free(b.feet().add(lead.length() > 2 ? lead.normalize().scale(2) : lead));
            boolean finisher = beat == last - 1;
            b.blast(CueArea.circle(goal, 2.5), finisher ? 19 : 12, finisher ? 1.6 : 1.0, false, null);
            beat++;
        }
        int wait = b.ticks(beat == last ? 19 : 12);
        if (start != null) {
            int since = t - BEATS[beat - 1];
            if (since > 0 && since <= wait) b.leap(start, goal, since, wait, 0.0);
            if (since == wait) {
                b.turn(180);
                b.boss.triggerAnim(Pose.JAB.hit);
                b.sparks(goal.add(0, 1, 0), 8, 0.4);
                start = null;
            }
        }
        return t < BEATS[last - 1] + b.ticks(19) + 1;
    }
}
