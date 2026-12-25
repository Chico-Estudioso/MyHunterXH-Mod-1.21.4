package com.myhunterxh.hatsu;

import com.myhunterxh.nen.mau.MauEffects;
import com.myhunterxh.particle.GlowParticleOptions;
import com.myhunterxh.particle.WaveParticleOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Aura plantada en el suelo. Espera a que alguien se acerque y estalla. Cada cual puede tener tres a la vez: la cuarta quita la primera. */
public final class NenSeed implements MauEffects.Active {

    private static final int MOST = 3, LIFE = 600, ROOTS = 10;
    private static final List<NenSeed> PLANTED = new ArrayList<>();

    private final ServerLevel level;
    private final ServerPlayer owner;
    private final Vec3 at;
    private final double radius;
    private final int color;
    private final Runnable burst;
    private int age;
    private boolean gone;

    private NenSeed(ServerLevel level, ServerPlayer owner, Vec3 at, double radius, int color, Runnable burst) {
        this.level = level;
        this.owner = owner;
        this.at = at;
        this.radius = radius;
        this.color = color;
        this.burst = burst;
    }

    /** {@code burst}: lo que pasa cuando alguien entra en {@code radius}. */
    public static void plant(ServerLevel level, ServerPlayer owner, Vec3 at, double radius, int color, Runnable burst) {
        List<NenSeed> mine = PLANTED.stream().filter(s -> s.owner.getUUID().equals(owner.getUUID())).toList();
        if (mine.size() >= MOST) mine.get(0).pull();
        NenSeed seed = new NenSeed(level, owner, at, radius, color, burst);
        PLANTED.add(seed);
        MauEffects.add(seed);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.CROP_PLANTED, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    /** El golpe del estallido, a quien esté dentro. */
    public static void burst(ServerLevel level, ServerPlayer owner, Vec3 at, double radius, int color, float damage) {
        for (LivingEntity t : Aim.near(level, at, radius, owner)) {
            t.invulnerableTime = 0;
            t.hurtServer(level, owner.damageSources().playerAttack(owner), damage);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.4, at.z, 2, 0.4, 0.2, 0.4, 0);
        level.sendParticles(new DustParticleOptions(color, 1.8F), at.x, at.y + 0.6, at.z, 40, radius * 0.4, 0.5, radius * 0.4, 0.05);
        level.sendParticles(new WaveParticleOptions(color, (float) radius * 1.4F, true), at.x, at.y + 0.1, at.z, 1, 0, 0, 0, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 1.3F);
    }

    @Override
    public boolean tick() {
        age++;
        if (gone || age > LIFE || owner.isRemoved() || !owner.isAlive() || owner.level() != level) return pull();
        if (age % 5 == 0) {
            level.sendParticles(new GlowParticleOptions(color, 0.5F), at.x, at.y + 0.25, at.z, 1, 0.05, 0.05, 0.05, 0);
            double a = age * 0.3;
            level.sendParticles(new DustParticleOptions(color, 0.8F), at.x + Math.cos(a) * radius, at.y + 0.1, at.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
        if (age < ROOTS || age % 2 != 0 || Aim.near(level, at, radius, owner).isEmpty()) return true;
        burst.run();
        return pull();
    }

    private boolean pull() {
        gone = true;
        PLANTED.remove(this);
        return false;
    }

    @Override
    public void close() { pull(); }
}
