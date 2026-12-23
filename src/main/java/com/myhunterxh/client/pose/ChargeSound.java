package com.myhunterxh.client.pose;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** Zumbido de energía que sube de tono mientras se junta. Se calla solo cuando nadie lo alimenta. */
final class ChargeSound extends AbstractTickableSoundInstance {

    private final Entity source;
    private int idle;

    ChargeSound(Entity source) {
        super(SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.source = source;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.05F;
        this.pitch = 0.7F;
        follow();
    }

    void feed(float energy, long tick) {
        idle = 0;
        volume = 0.15F + 0.75F * energy;
        pitch = 0.7F + 1.1F * energy;
    }

    private void follow() {
        x = source.getX();
        y = source.getY() + 1.0;
        z = source.getZ();
    }

    @Override
    public void tick() {
        if (++idle > 3 || source.isRemoved()) stop();
        else follow();
    }

    @Override
    public boolean canStartSilent() { return true; }
}
