package com.myhunterxh.hatsu.clash;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.hatsu.Dust;
import com.myhunterxh.network.ClashPacket;
import com.myhunterxh.particle.GlowParticleOptions;
import com.myhunterxh.particle.SparkParticleOptions;
import com.myhunterxh.particle.WaveParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Dos Hatsus trabados en el aire. Entre los dos hay una esfera que se va hacia quien pierde. */
final class Clash {

    /** Ticks de más al final, para lo que llegue tarde por la red. */
    private static final int GRACE = 8;

    /** Más lejos que esto, a uno se lo han llevado. */
    private static final double FAR = 48;

    final Side a, b;
    final ServerLevel level;
    private final Rhythm clock;
    private final int every;
    private int t, beat;
    private NenProjectile orb;
    private double lean = 0.5;

    Clash(Side a, Side b) {
        this.a = a;
        this.b = b;
        level = (ServerLevel) a.body.level();
        NenConfig cfg = NenConfig.COMMON;
        every = a.isFast() || b.isFast() ? cfg.clashFast.get() : cfg.clashEvery.get();
        clock = rhythm();
    }

    Rhythm rhythm() { return new Rhythm(Rhythm.LEAD, every, NenConfig.COMMON.clashBeats.get()); }
    int every() { return every; }
    int time() { return t; }
    /** Lo que dura entero. */
    int length() { return clock.end() + GRACE; }
    Side against(Side s) { return s == a ? b : a; }

    void begin() {
        a.begin(this);
        b.begin(this);
        tellBoth(ClashPacket.State.START);
        Vec3 mid = chest(a).lerp(chest(b), 0.5);
        orb = NenProjectile.trainingBall(level, mid, Vec3.ZERO, Dust.mix(a.color, b.color, 0.5F), 0.9F).setPowerSphere(true);
        wave(mid, 3.0F);
        level.playSound(null, mid.x, mid.y, mid.z, ModSounds.CLASH_START.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** Ha pulsado, según su reloj, en el tick {@code at}. Se le cree si cabe en lo que tarda la red. */
    void press(Side.Human who, int at) {
        who.rhythm.press(Mth.clamp(at, t - 12, t + 1));
        tellBoth(ClashPacket.State.SCORE);
    }

    private void tellBoth(ClashPacket.State what) {
        a.tell(this, what);
        b.tell(this, what);
    }

    /** ¿Se decide en este tick, o se ha ido alguno? */
    boolean isOver() { return t + 1 >= length() || isBroken(); }

    private boolean isBroken() { return !a.isHere() || !b.isHere() || a.body.level() != level || b.body.level() != level || a.body.distanceToSqr(b.body) > FAR * FAR; }

    /** Si uno se va, no ha perdido nadie: el otro se queda libre. */
    void cancel() {
        close();
        a.drop();
        b.drop();
        tellBoth(ClashPacket.State.GONE);
    }

    void tick() {
        if (isBroken()) {
            cancel();
            return;
        }
        t++;
        if (beat < clock.beats() && t >= clock.at(beat + 1)) {
            beat++;
            int before = a.score() + b.score();
            a.beat(beat, clock.beats());
            b.beat(beat, clock.beats());
            if (a.score() + b.score() != before) tellBoth(ClashPacket.State.SCORE);
            if (orb != null) wave(orb.position(), 1.4F + 0.3F * beat);
        }
        show();
        if (t >= length()) resolve();
    }

    private void resolve() {
        Vec3 mid = orb != null ? orb.position() : chest(a).lerp(chest(b), 0.5);
        close();
        level.sendParticles(ParticleTypes.EXPLOSION, mid.x, mid.y, mid.z, 2, 0.3, 0.3, 0.3, 0);
        wave(mid, 5.0F);
        level.playSound(null, mid.x, mid.y, mid.z, ModSounds.CLASH_BREAK.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        int d = a.score() - b.score();
        if (d == 0) {
            a.tie(b);
            b.tie(a);
            tellBoth(ClashPacket.State.TIED);
            return;
        }
        Side won = d > 0 ? a : b, lost = against(won);
        won.tell(this, ClashPacket.State.WON);
        lost.tell(this, ClashPacket.State.LOST);
        lost.lose(won);
        won.win(lost);
    }

    /** Recoge la esfera. */
    void close() {
        if (orb != null) orb.discard();
        orb = null;
    }

    // ── Lo que se ve ──────────────────────────────────────────────────────────

    private static Vec3 chest(Side s) { return s.body.position().add(0, s.body.getBbHeight() * 0.62, 0); }

    private void show() {
        double goal = Mth.clamp(0.5 + (a.score() - b.score()) * 0.1, 0.15, 0.85);
        lean += (goal - lean) * 0.12;
        Vec3 from = chest(a), to = chest(b), at = from.lerp(to, lean);
        if (orb != null && orb.isRemoved()) orb = null;
        if (orb != null) {
            orb.tickCount = 0; // no se disipa sola
            orb.setPos(at);
            orb.setRenderScale(0.9F + 1.5F * t / length());
            orb.setColor(Dust.mix(b.color, a.color, (float) lean));
        }
        if (t % 2 == 0) {
            stream(from, at, a.color);
            stream(to, at, b.color);
        }
        if (t % 5 == 0) level.playSound(null, at.x, at.y, at.z, ModSounds.vanilla("entity.player.attack.strong"), SoundSource.PLAYERS, 0.35F, 1.2F + level.random.nextFloat() * 0.5F);
    }

    /** El chorro que empuja la esfera. */
    private void stream(Vec3 from, Vec3 to, int color) {
        double far = from.distanceTo(to);
        for (double d = 0.4; d < far; d += 0.45) {
            Vec3 q = from.lerp(to, d / far);
            level.sendParticles(Dust.of(color, 1.1F), q.x, q.y, q.z, 1, 0.07, 0.07, 0.07, 0);
        }
        Vec3 q = from.lerp(to, level.random.nextDouble());
        level.sendParticles(new GlowParticleOptions(color, 0.35F), q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0);
        level.sendParticles(new SparkParticleOptions(color, 0.4F), to.x, to.y, to.z, 2, 0.25, 0.25, 0.25, 0.12);
    }

    private void wave(Vec3 at, float size) {
        level.sendParticles(new WaveParticleOptions(a.color, size, false), at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(new WaveParticleOptions(b.color, size * 0.7F, false), at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }
}
