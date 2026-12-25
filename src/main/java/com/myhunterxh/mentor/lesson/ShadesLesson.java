package com.myhunterxh.mentor.lesson;

import com.myhunterxh.entity.AbstractNenNpc;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * <b>Sombras.</b> Cuatro iguales y uno es él. Con Gyo o En se le ve el aura; sin ellos hay que fijarse, porque solo se le escapa un
 * instante. Se elige dándole un golpe.
 */
final class ShadesLesson extends Lesson {

    private static final int FAKES = 3, ROUNDS = 8, ROUND = 74;
    private final List<AbstractNenNpc> fakes = new ArrayList<>();
    private int round, roundAt;

    ShadesLesson(ServerPlayer player, AbstractNenNpc teacher) { super(player, teacher, LessonKind.SOMBRAS); }

    @Override
    protected void begin() {
        for (int i = 0; i < FAKES; i++) {
            if (!(teacher.getType().create(level, EntitySpawnReason.EVENT) instanceof AbstractNenNpc fake)) continue;
            ((Coach) fake).makeShade(this, teacher);
            fake.moveTo(middle);
            level.addFreshEntity(fake);
            fakes.add(fake);
        }
        shuffle();
    }

    private void shuffle() {
        if (round++ >= ROUNDS) {
            ticks = length();
            return;
        }
        roundAt = ticks;
        List<AbstractNenNpc> all = new ArrayList<>(fakes);
        all.add(teacher);
        Collections.shuffle(all, new java.util.Random(random.nextLong()));
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < all.size(); i++) blink(all.get(i), spot(turn + Math.PI * 2 * i / all.size(), 4.5));
        sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.2F);
    }

    /** ¿Se le ve el aura al de verdad ahora mismo? */
    private boolean betrays(int since) {
        return cap().isEnActive() || cap().getGyoActiveTicks() > 0 ? since > 6 : since >= 24 && since <= 32;
    }

    @Override
    protected void step() {
        for (AbstractNenNpc who : fakes) who.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, player.getEyePosition());
        face(player.position());
        int since = ticks - roundAt;
        if (betrays(since) && ticks % 2 == 0) show(ParticleTypes.GLOW, teacher.position().add(0, 1.1, 0), 5, 0.35, 0.01);
        if (since < ROUND) return;
        sound(SoundEvents.VILLAGER_NO, 1.0F);
        shuffle();
    }

    @Override
    protected void struck(AbstractNenNpc who) {
        if (ticks - roundAt < 6) return;
        if (who == teacher) {
            point();
        } else {
            sound(SoundEvents.VILLAGER_NO, 1.0F);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, who.getX(), who.getY() + 1, who.getZ(), 20, 0.3, 0.6, 0.3, 0.01);
        }
        shuffle();
    }

    @Override
    protected void cleanup() { fakes.forEach(AbstractNenNpc::discard); }
}
