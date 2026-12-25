package com.myhunterxh.mentor.lesson;

import com.myhunterxh.entity.AbstractNenNpc;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** <b>Pilla.</b> Tocarlo. Corre, y cada vez que se le alcanza aparece en otro sitio. */
final class TagLesson extends Lesson {

    private static final double TOUCH = 1.7;
    /** Un respiro después de aparecer: que no se le toque sin querer. */
    private int safeUntil;

    TagLesson(ServerPlayer player, AbstractNenNpc teacher) { super(player, teacher, LessonKind.PILLA); }

    @Override
    protected void begin() { away(); }

    /** Aparece lejos de quien le persigue. */
    private void away() {
        Vec3 best = middle;
        double far = 0;
        for (int i = 0; i < 6; i++) {
            Vec3 at = spot(random.nextDouble() * Math.PI * 2, 4 + random.nextDouble() * 5);
            double d = Math.abs(at.distanceTo(player.position()) - 7.5);
            if (i == 0 || d < far) {
                best = at;
                far = d;
            }
        }
        blink(teacher, best);
        teacher.getNavigation().stop();
        safeUntil = ticks + 8;
    }

    @Override
    protected void step() {
        if (ticks % 4 == 0) show(ParticleTypes.END_ROD, teacher.position().add(0, 2.2, 0), 1, 0.05, 0);
        Vec3 gap = teacher.position().subtract(player.position());
        if (ticks >= safeUntil && gap.length() <= TOUCH) {
            sound(SoundEvents.PLAYER_ATTACK_WEAK, 1.5F);
            point();
            away();
            return;
        }
        if (ticks % 10 != 0) return;
        // Se aleja, sin salirse del corro.
        Vec3 to = teacher.position().add(gap.multiply(1, 0, 1).normalize().scale(4));
        Vec3 off = to.subtract(middle);
        if (off.horizontalDistance() > 9) to = middle.add(off.multiply(1, 0, 1).normalize().yRot(0.9F).scale(8));
        teacher.getNavigation().moveTo(to.x, to.y, to.z, 1.05);
    }

    @Override
    protected void struck(AbstractNenNpc who) { } // vale con llegar
}
