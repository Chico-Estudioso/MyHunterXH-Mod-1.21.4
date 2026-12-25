package com.myhunterxh.mentor.lesson;

import com.myhunterxh.entity.AbstractNenNpc;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** <b>Golpes.</b> Acertarle con el aura encendida. Cada poco salta a un lado y hay que volver a llegar. */
final class BlowsLesson extends Lesson {

    /** Ticks entre dos golpes que cuentan. */
    private static final int BEAT = 10;
    private int last = -BEAT;
    private int leapAt = 50;

    BlowsLesson(ServerPlayer player, AbstractNenNpc teacher) { super(player, teacher, LessonKind.GOLPES); }

    @Override
    protected void step() {
        face(player.position());
        if (ticks < leapAt) return;
        leapAt = ticks + 45 + random.nextInt(25);
        // Al otro lado del jugador o a un costado, siempre cerca de donde empezó.
        leap(spot(random.nextDouble() * Math.PI * 2, 2.5 + random.nextDouble() * 2.5));
    }

    /** Salta hasta allí en un arco corto. */
    private void leap(Vec3 to) {
        Vec3 go = to.subtract(teacher.position());
        double flat = Math.hypot(go.x, go.z);
        teacher.setDeltaMovement(go.x * 0.17, 0.32 + Math.min(0.15, flat * 0.02), go.z * 0.17);
        teacher.hasImpulse = true;
        sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F);
    }

    @Override
    protected void struck(AbstractNenNpc who) {
        if (!auraOn()) {
            player.displayClientMessage(Component.translatable("lesson.myhunterxh.golpes.aura"), true);
            return;
        }
        if (ticks - last < BEAT) return;
        last = ticks;
        show(ParticleTypes.CRIT, who.position().add(0, 1.2, 0), 12, 0.3, 0.2);
        who.triggerAnim("stagger");
        point();
    }
}
