package com.myhunterxh.fusion;

import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.NenControl;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Dos ráfagas que se encuentran: se traban un rato y gana quien lleve mejor el compás. Contra un jefe, el compás del jefe es fijo. */
final class Clash {

    /** Ticks de margen a cada lado del compás. */
    private static final int MARGIN = 3;

    private final Fusion a;
    @Nullable private final Fusion b;
    @Nullable private final BossBrain boss;
    final long start;
    private int t;
    private final int[] score = new int[2], beaten = {-1, -1};

    Clash(Fusion a, @Nullable Fusion b, @Nullable BossBrain boss) {
        this.a = a;
        this.b = b;
        this.boss = boss;
        this.start = a.level().getGameTime();
    }

    void begin() {
        int ticks = NenConfig.COMMON.fusionClashTicks.get();
        for (Fusion f : both()) {
            NenControl.bind(f.p, ticks);
            f.setUntouchable(ticks + 2);
            f.refresh();
        }
        a.sound("block.anvil.land", 0.6F, 1.6F);
    }

    private Fusion[] both() { return b == null ? new Fusion[] {a} : new Fusion[] {a, b}; }

    /** Pulsa: suma si cae en un compás que no había marcado ya, y resta si no. */
    void beat(Fusion f) {
        int who = f == a ? 0 : 1, every = NenConfig.COMMON.fusionClashBeat.get(), near = Math.round(t / (float) every);
        boolean good = near > 0 && Math.abs(t - near * every) <= MARGIN && beaten[who] != near;
        if (good) {
            beaten[who] = near;
            score[who]++;
        } else {
            score[who] = Math.max(0, score[who] - 1);
        }
        f.sound(good ? "block.note_block.bell" : "block.note_block.bass", 0.8F, good ? 1.0F + near * 0.12F : 0.7F);
    }

    /** Lo mueve el primero de los dos. */
    void tick(Fusion f) {
        if (f != a) return;
        t++;
        Vec3 other = b != null ? b.p.getEyePosition() : boss.boss.getEyePosition(), middle = a.p.getEyePosition().lerp(other, 0.5);
        if (t % 2 == 0) {
            a.sparks(middle, 5, 0.5);
            a.show(ParticleTypes.CRIT, middle, 5, 0.5, 0.4);
            a.sound("entity.player.attack.strong", 0.4F, 1.3F + a.random().nextFloat() * 0.5F);
        }
        if (t < NenConfig.COMMON.fusionClashTicks.get() + MARGIN) return;
        int mine = score[0], theirs = b != null ? score[1] : NenConfig.COMMON.fusionClashBoss.get();
        a.show(ParticleTypes.EXPLOSION, middle, 2, 0.4, 0);
        a.sound("entity.generic.explode", 0.8F, 1.3F);
        boolean lostA = mine <= theirs, lostB = theirs <= mine;
        finish();
        if (lostA) thrown(a, other);
        if (b != null && lostB) thrown(b, a.p.position());
        if (boss != null && lostB) boss.stagger(lostA ? 25 : 60);
        a.say(lostA ? lostB ? "clash_tie" : "clash_lost" : "clash_won");
        if (b != null) b.say(lostB ? lostA ? "clash_tie" : "clash_lost" : "clash_won");
    }

    private static void thrown(Fusion f, Vec3 from) {
        Vec3 d = f.p.position().subtract(from).multiply(1, 0, 1);
        d = d.lengthSqr() < 1.0E-4 ? f.p.getLookAngle().multiply(-1, 0, -1) : d;
        d = d.normalize();
        f.launch(new Vec3(d.x * 1.5, 0.5, d.z * 1.5));
    }

    private void finish() {
        if (boss != null) boss.lock(false);
        for (Fusion f : both()) {
            f.p.removeEffect(com.myhunterxh.common.registry.ModEffects.BOUND);
            f.strikes.endClash();
        }
    }

    /** Uno de los dos se va: no gana nadie. */
    void cancel() { finish(); }
}
