package com.myhunterxh.fusion;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Lo que sabe hacer una pareja. Hay uno por fusión: lo que apunte en sus campos se olvida al separarse. */
public abstract class PairKit {

    protected final Fusion f;
    protected final ServerPlayer p;

    protected PairKit(Fusion f) {
        this.f = f;
        this.p = f.p;
    }

    /** Pulsan la casilla. True si ya está gastada y empieza a recargarse; false si sigue abierta o no ha podido salir. */
    protected abstract boolean press(int slot);

    /** Cada tick con la casilla pulsada, si se mantiene. False: se corta aquí. */
    protected boolean hold(int slot, int ticks) { return true; }

    /** La sueltan, o se acaba lo que se podía mantener. */
    protected void release(int slot, int ticks) {}

    /** El remate. Devuelve los ticks que tarda en acabar, o 0 si no puede salir. */
    protected abstract int finish();

    /** Saltan en el aire, sin una pared al lado. */
    protected void leap() {}

    protected void tick() {}

    /** Va a recibir un golpe. True si no le entra. */
    protected boolean blocks(DamageSource source, float amount) { return false; }

    /** Le ha entrado un golpe. */
    protected void hurt(DamageSource source, float amount) {}

    /** Ha dado a alguien con lo que sea. */
    protected void struck(LivingEntity target) {}

    /** Cuánto queda de una casilla que sigue abierta (de 0 a 1), o 0 si no lo está. */
    protected float open(int slot) { return 0; }

    /** Un número para la casilla (golpes guardados, plumas), o 0. */
    protected int count(int slot) { return 0; }

    /** Lo que la barra o el dibujo necesiten además. */
    protected void write(CompoundTag tag) {}

    /** Se separan. Lo que siga en marcha se cierra solo. */
    protected void end() {}

    // Atajos

    protected final ServerLevel level() { return f.level(); }
    protected final int color() { return f.pair.color; }
    protected final Vec3 look() { return p.getLookAngle(); }

    /** Sin inclinación: hacia dónde mira en el plano. */
    protected final Vec3 ahead() { return Vec3.directionFromRotation(0, p.getYRot()); }

    protected final void show(ParticleOptions what, Vec3 at, int count, double spread, double speed) { f.show(what, at, count, spread, speed); }
}
