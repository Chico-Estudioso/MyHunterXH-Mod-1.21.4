package com.myhunterxh.mentor.lesson;

import com.myhunterxh.entity.AbstractNenNpc;
import com.myhunterxh.nen.NenTechnique;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** <b>Aguante.</b> No salir del círculo mientras empuja. Con Ten, Ken o Ryu se resiste mejor. La marca son los segundos dentro. */
final class StandLesson extends Lesson {

    static final double RADIUS = 4;
    /** Ticks que se le ve venir. */
    private static final int WARNING = 14;
    private double angle;
    private int pushAt = 34;
    private int inside;

    StandLesson(ServerPlayer player, AbstractNenNpc teacher) { super(player, teacher, LessonKind.AGUANTE); }

    @Override
    protected void begin() {
        angle = random.nextDouble() * Math.PI * 2;
        blink(teacher, spot(angle, RADIUS + 1.5));
    }

    @Override
    protected void step() {
        face(player.position());
        if (ticks % 8 == 0) {
            for (int i = 0; i < 24; i++) {
                double a = Math.PI / 12 * i;
                show(ParticleTypes.WAX_ON, middle.add(Math.cos(a) * RADIUS, 0.15, Math.sin(a) * RADIUS), 1, 0, 0);
            }
        }
        Vec3 off = player.position().subtract(middle);
        if (Math.hypot(off.x, off.z) <= RADIUS && ++inside % 20 == 0) point();
        if (ticks == pushAt - WARNING) {
            teacher.triggerAnim("wind_throw");
            sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.8F);
        }
        if (ticks < pushAt) return;
        push();
        pushAt = ticks + Math.max(24, 44 - ticks / 30);
        angle += Math.PI * (0.5 + random.nextDouble());
        blink(teacher, spot(angle, RADIUS + 1.5));
    }

    private void push() {
        teacher.triggerAnim("hit_throw");
        sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.8F);
        NenTechnique stance = cap().getActiveTechnique();
        boolean braced = auraOn() && (stance == NenTechnique.TEN || stance == NenTechnique.KEN || stance == NenTechnique.RYU);
        Vec3 way = player.position().subtract(teacher.position()).multiply(1, 0, 1);
        if (way.lengthSqr() < 0.01) way = new Vec3(1, 0, 0);
        double force = (1.1 + 1.0 * ticks / length()) * (braced ? 0.65 : 1);
        way = way.normalize().scale(force);
        player.setDeltaMovement(way.x, 0.08, way.z);
        player.hurtMarked = true;
        show(ParticleTypes.CLOUD, player.position().add(0, 0.8, 0), 10, 0.3, 0.05);
    }
}
