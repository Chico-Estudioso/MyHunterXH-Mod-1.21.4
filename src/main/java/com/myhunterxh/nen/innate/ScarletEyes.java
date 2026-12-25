package com.myhunterxh.nen.innate;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.particle.WaveParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Ojos encendidos: un rato con los seis tipos como propios, a cambio de vida máxima hasta que amanezca. */
final class ScarletEyes {

    private static final long DAY = 24_000;

    private ScarletEyes() {}

    static boolean isLit(INenCapability cap) { return cap.getHatsuCooldown(Innate.EYES) > 0; }

    static boolean light(ServerPlayer p, INenCapability cap) {
        InnateState state = cap.innate();
        double most = NenConfig.COMMON.eyesMost.get() * 100;
        double burn = Math.min(most, state.burn() + Innate.value(cap, 2));
        long time = p.server.overworld().getDayTime();
        state.setBurn((float) burn, time / DAY, p.serverLevel().getGameTime() + DAY - Math.floorMod(time, DAY));
        HunterAttributes.apply(p, cap);
        int ticks = (int) Math.round(Innate.value(cap, 0) * 20);
        cap.setHatsuCooldown(Innate.EYES, ticks);
        cap.setHatsuCooldown(Innate.COOLDOWN, NenConfig.COMMON.eyesSeconds.get() * 20);
        p.serverLevel().sendParticles(new WaveParticleOptions(InnateAbility.OJOS.color() & 0xFFFFFF, 4.0F, true),
                p.getX(), p.getY() + 0.1, p.getZ(), 1, 0, 0, 0, 0);
        p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.5F, 0.8F);
        p.displayClientMessage(Component.translatable("innate.myhunterxh.ojos.lit", Math.round(burn)), true);
        return true;
    }

    /** Una vez por segundo: al amanecer vuelve la vida gastada. True si algo ha cambiado. */
    static boolean dawn(ServerPlayer p, INenCapability cap) {
        InnateState state = cap.innate();
        // También por reloj: con el sol parado el día no cambia nunca.
        if (state.burn() <= 0 || p.server.overworld().getDayTime() / DAY == state.burnDay() && p.serverLevel().getGameTime() < state.burnUntil()) return false;
        state.setBurn(0, 0, 0);
        HunterAttributes.apply(p, cap);
        p.displayClientMessage(Component.translatable("innate.myhunterxh.ojos.dawn"), true);
        return true;
    }
}
