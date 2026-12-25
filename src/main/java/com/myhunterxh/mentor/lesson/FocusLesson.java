package com.myhunterxh.mentor.lesson;

import com.myhunterxh.particle.AuraParticleOptions;
import com.myhunterxh.entity.AbstractNenNpc;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** <b>Descarga.</b> Mirar cada marca con el aura encendida hasta que estalle. Cada una aparece en otro lado. */
public final class FocusLesson extends Lesson {

    /** Coseno del ángulo con el que ya se cuenta como mirada, y ticks que hay que sostenerla. */
    private static final double CLOSE = Math.cos(Math.toRadians(7));
    private static final int HOLD = 14;
    private Vec3 mark;
    private int held;

    FocusLesson(ServerPlayer player, AbstractNenNpc teacher) { super(player, teacher, LessonKind.DESCARGA); }

    /** Dónde está la marca. */
    public Vec3 mark() { return mark; }

    @Override
    protected void begin() { next(); }

    private void next() {
        // Ni donde ya mira ni justo detrás: hay que buscarla con la vista.
        double yaw = Math.toRadians(player.getYRot() + 90) + (random.nextBoolean() ? 1 : -1) * (0.6 + random.nextDouble() * 1.7);
        double r = 5 + random.nextDouble() * 3;
        mark = player.getEyePosition().add(Math.cos(yaw) * r, random.nextDouble() * 3.2 - 0.6, Math.sin(yaw) * r);
        held = 0;
        face(mark);
        teacher.triggerAnim("cast");
        sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.3F);
    }

    @Override
    protected void step() {
        int color = cap().getNenType().getColor();
        if (ticks % 2 == 0) {
            show(new AuraParticleOptions(color), mark, 2 + held / 3, 0.12 + held * 0.012, 0);
            show(ParticleTypes.END_ROD, mark, 1, 0.02, 0);
        }
        if (player.getLookAngle().dot(mark.subtract(player.getEyePosition()).normalize()) < CLOSE) {
            held = Math.max(0, held - 1);
            return;
        }
        if (!auraOn()) {
            player.displayClientMessage(Component.translatable("lesson.myhunterxh.descarga.aura"), true);
            return;
        }
        if (++held < HOLD) return;
        show(ParticleTypes.FLASH, mark, 1, 0, 0);
        show(new AuraParticleOptions(color), mark, 40, 0.3, 0.1);
        sound(SoundEvents.FIREWORK_ROCKET_BLAST, 1.4F);
        point();
        next();
    }
}
