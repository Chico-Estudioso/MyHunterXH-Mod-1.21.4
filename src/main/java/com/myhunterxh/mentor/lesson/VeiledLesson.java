package com.myhunterxh.mentor.lesson;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.entity.AbstractNenNpc;
import com.myhunterxh.hatsu.Dust;
import com.myhunterxh.nen.in.Prick;
import com.myhunterxh.nen.in.Unseen;
import com.myhunterxh.particle.GlowParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * <b>Lo que no ves.</b> Lanza bolas escondidas con In. Con Gyo o En se ven venir; sin ellos solo se nota la punzada y de qué lado
 * llega. No hacen daño: cada una que no te toca es un punto.
 */
public final class VeiledLesson extends Lesson {

    /** Una bola en el aire. */
    public record Shot(Vec3 at, Vec3 way, int left) {}

    private static final int EVERY = 26, LIFE = 38, MOVES = 3;
    private static final double SPEED = 0.42, TOUCH = 0.85, NEAR = 4, FAR = 7;
    private final List<Shot> shots = new ArrayList<>();
    private Vec3 before = Vec3.ZERO;
    private int thrown;

    VeiledLesson(ServerPlayer player, AbstractNenNpc teacher) { super(player, teacher, LessonKind.OCULTO); }

    @Override
    protected void begin() {
        before = player.position();
        move();
    }

    private void move() { blink(teacher, spot(random.nextDouble() * Math.PI * 2, FAR)); }

    /** Las que ve quien aprende: todas mientras mira, y ninguna si no. */
    public List<Shot> visible() { return Unseen.looks(player) ? List.copyOf(shots) : List.of(); }

    @Override
    protected void step() {
        face(player.position());
        if (ticks % EVERY == 10 && ticks < length() - LIFE) launch();
        before = player.position();
        boolean looks = Unseen.looks(player);
        Vec3 body = player.getBoundingBox().getCenter();
        List<Shot> now = new ArrayList<>();
        for (Shot s : shots) {
            Vec3 to = s.at.add(s.way);
            if (to.subtract(body).horizontalDistance() < TOUCH) {
                touched(to);
                continue;
            }
            if (s.left <= 1) {
                point();
                continue;
            }
            now.add(new Shot(to, s.way, s.left - 1));
            if (looks) {
                show(Dust.of(Prick.VEIL, 1.5F), to, 3, 0.1, 0);
                show(new GlowParticleOptions(Prick.VEIL, 0.5F), to, 1, 0, 0);
            } else if (to.distanceTo(body) < NEAR) {
                show(ParticleTypes.WHITE_ASH, to, 1, 0, 0);
            }
        }
        shots.clear();
        shots.addAll(now);
    }

    /** Va adonde estás o, una de cada tres, adonde vas: dar vueltas sin mirar no basta. */
    private void launch() {
        if (++thrown % MOVES == 0) move();
        Vec3 from = teacher.position().add(0, 1.1, 0), aim = player.getBoundingBox().getCenter();
        double flight = aim.subtract(from).horizontalDistance() / SPEED;
        if (random.nextInt(3) == 0) aim = aim.add(player.position().subtract(before).multiply(flight, 0, flight));
        teacher.triggerAnim("hit_throw");
        shots.add(new Shot(from, aim.subtract(from).multiply(1, 0, 1).normalize().scale(SPEED), LIFE));
        Prick.nudge(player, teacher);
    }

    private void touched(Vec3 at) {
        sound(SoundEvents.SLIME_BLOCK_HIT, 0.8F);
        level.sendParticles(ParticleTypes.ITEM_SLIME, at.x, at.y, at.z, 12, 0.2, 0.2, 0.2, 0.05);
        sound(ModSounds.VEIL_BREAK.get(), 0.7F);
    }
}
