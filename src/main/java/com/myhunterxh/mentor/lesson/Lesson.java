package com.myhunterxh.mentor.lesson;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.AbstractNenNpc;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Una lección en marcha: medio minuto con el instructor delante. Empieza con una cuenta atrás, avanza por ticks y acaba con una
 * marca. No hace daño y si sale mal se repite. {@link Lessons} la crea, la vigila y reparte lo que da.
 */
public abstract class Lesson {

    /** Se deja a medias al alejarse más de esto. */
    private static final double LEASH = 26;
    private static final int COUNTDOWN = 60;

    public final ServerPlayer player;
    public final AbstractNenNpc teacher;
    protected final ServerLevel level;
    /** Donde se empezó. */
    protected final Vec3 middle;
    protected final RandomSource random;
    final LessonKind kind;
    private final ServerBossEvent bar;
    private int countdown = COUNTDOWN;
    /** Ticks desde la salida. */
    protected int ticks;
    protected int score;

    protected Lesson(ServerPlayer player, AbstractNenNpc teacher, LessonKind kind) {
        this.player = player;
        this.teacher = teacher;
        this.kind = kind;
        this.level = player.serverLevel();
        this.middle = teacher.position();
        this.random = player.getRandom();
        this.bar = new ServerBossEvent(kind.label(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
        bar.addPlayer(player);
    }

    // ── Lo que define cada una ────────────────────────────────────────────────

    /** Al acabar la cuenta atrás. */
    protected void begin() {}

    protected abstract void step();

    /** Quien aprende le ha dado a una entidad de la lección. */
    protected void struck(AbstractNenNpc who) {}

    protected int length() { return NenConfig.COMMON.lessonSeconds.get() * 20; }

    /** Quita lo que haya puesto en el mundo. Se llama siempre. */
    protected void cleanup() {}

    // ── Motor ─────────────────────────────────────────────────────────────────

    final boolean tick() {
        if (countdown > 0) {
            if (countdown == COUNTDOWN) player.displayClientMessage(kind.how(), false);
            if (countdown % 20 == 0) {
                player.displayClientMessage(Component.literal("§6§l" + countdown / 20), true);
                sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.0F);
            }
            face(player.position());
            if (--countdown > 0) return false;
            player.displayClientMessage(Component.translatable("training.myhunterxh.go"), true);
            sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.4F);
            begin();
        }
        ticks++;
        step();
        if (ticks % 5 == 0) {
            bar.setName(Component.translatable("lesson.myhunterxh.status", kind.label(), score, goal(), Math.max(0, (length() - ticks) / 20)));
            bar.setProgress(Mth.clamp(1.0F - ticks / (float) length(), 0, 1));
        }
        return ticks >= length();
    }

    /** La siguiente marca que tiene por delante. */
    private int goal() { return kind.marks()[Math.min(2, kind.grade(score))].get(); }

    final int grade() { return kind.grade(score); }

    /** Un golpe de quien aprende a una entidad de la lección. */
    public final void hit(AbstractNenNpc who) { struck(who); }

    public final boolean hasBegun() { return ticks > 0; }
    public final int score() { return score; }

    final boolean lost() {
        return !player.isAlive() || player.hasDisconnected() || !teacher.isAlive() || player.level() != level
                || player.position().distanceTo(middle) > LEASH;
    }

    final void close() {
        cleanup();
        bar.removeAllPlayers();
        ((Coach) teacher).setLesson(null);
        teacher.getNavigation().stop();
        if (teacher.isAlive() && teacher.position().distanceTo(middle) > 3) blink(teacher, middle);
    }

    // ── Ayudas ────────────────────────────────────────────────────────────────

    protected final INenCapability cap() { return NenCapabilityProvider.get(player); }

    protected final boolean auraOn() { return cap().isNenActivated(); }

    protected final void sound(SoundEvent sound, float pitch) { player.playNotifySound(sound, SoundSource.PLAYERS, 0.8F, pitch); }

    /** Un punto más. */
    protected final void point() {
        score++;
        sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F + 0.03F * score);
    }

    protected final void show(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(player, particle, true, true, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    /** Gira al instructor hacia un punto. */
    protected final void face(Vec3 at) {
        float yaw = (float) Math.toDegrees(Math.atan2(at.z - teacher.getZ(), at.x - teacher.getX())) - 90;
        teacher.setYRot(yaw);
        teacher.setYHeadRot(yaw);
        teacher.yBodyRot = yaw;
    }

    /** Aparece en otro sitio, dejando rastro en los dos. */
    protected final void blink(AbstractNenNpc who, Vec3 to) {
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, who.getX(), who.getY() + 1, who.getZ(), 14, 0.2, 0.5, 0.2, 0.02);
        who.teleportTo(to.x, to.y, to.z);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, to.x, to.y + 1, to.z, 14, 0.2, 0.5, 0.2, 0.02);
    }

    /** Un sitio donde quepa alguien de pie, a esa distancia y ángulo del centro; el centro si no lo hay. */
    protected final Vec3 spot(double angle, double distance) {
        Vec3 found = stand(level, teacher, middle.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance));
        return found == null ? middle : found;
    }

    /** El sitio a pie firme más cercano en vertical a un punto, o null. */
    static Vec3 stand(ServerLevel level, AbstractNenNpc who, Vec3 at) {
        for (int step = 0; step <= 6; step++) {
            int dy = (step + 1) / 2 * (step % 2 == 0 ? 1 : -1);
            BlockPos feet = BlockPos.containing(at.x, at.y + dy + 0.01, at.z);
            if (!level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)) continue;
            Vec3 place = new Vec3(at.x, feet.getY(), at.z);
            AABB body = who.getDimensions(who.getPose()).makeBoundingBox(place);
            if (level.noCollision(body.deflate(0.01)) && !level.containsAnyLiquid(body)) return place;
        }
        return null;
    }

    /** ¿Hay campo para dar una lección aquí? Tres de cada cuatro sitios alrededor tienen que servir. */
    static boolean hasRoom(ServerLevel level, AbstractNenNpc who) {
        int good = 0;
        for (int i = 0; i < 16; i++) {
            double a = Math.PI / 8 * i, r = i % 2 == 0 ? 3.5 : 6.5;
            if (stand(level, who, who.position().add(Math.cos(a) * r, 0, Math.sin(a) * r)) != null) good++;
        }
        return good >= 12;
    }
}
