package com.myhunterxh.island.training;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.technique.EnHandler;
import com.myhunterxh.particle.GlowParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.List;

/** Bosque · Percepción: ecos de aura que solo se ven con En (cerca, alrededor) o con Gyo (lejos, donde miras). */
final class HuntTraining extends Training {

    private static final double FIELD = 34;
    private static final double REACH = 2.6;
    private static final double GYO_RANGE = 40;
    private static final int COLOR = 0xFF9AD5;

    private final List<Vec3> echoes = new ArrayList<>();
    private int found;

    HuntTraining(ServerPlayer player, IslandSite site) {
        super(player, site);
    }

    @Override
    protected void begin() {
        fillAura();
        cap().setGyoCooldownTicks(0);
        RandomSource random = player.getRandom();
        int total = marks()[2].get();
        for (int i = 0; i < total; i++) {
            // Uno por sector, para que nunca salgan todos juntos.
            double angle = (i + random.nextDouble()) * 2 * Math.PI / total;
            double r = 9 + random.nextDouble() * (FIELD - 9);
            double x = site.x + Math.cos(angle) * r, z = site.z + Math.sin(angle) * r;
            echoes.add(new Vec3(x, Math.ceil(IslandShape.height(x, z)) + 1.2, z));
        }
    }

    @Override
    protected boolean step() {
        INenCapability cap = cap();
        for (int i = echoes.size() - 1; i >= 0; i--) {
            Vec3 echo = echoes.get(i);
            boolean seen = perceives(cap, echo);
            if (seen && ticks % 3 == 0) {
                show(new GlowParticleOptions(COLOR, 0.8F), echo.x, echo.y, echo.z, 1, 0.05, 0.0);
                show(ParticleTypes.WITCH, echo.x, echo.y, echo.z, 1, 0.35, 0.0);
            }
            if (seen && player.position().add(0, 1, 0).distanceTo(echo) <= REACH) {
                echoes.remove(i);
                found++;
                show(ParticleTypes.TOTEM_OF_UNDYING, echo.x, echo.y, echo.z, 20, 0.3, 0.3);
                sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F + found * 0.1F);
            }
        }
        // Sin percepción solo se oye que hay algo cerca.
        if (ticks % 30 == 0 && !cap.isEnActive() && cap.getGyoActiveTicks() <= 0
                && echoes.stream().anyMatch(e -> e.distanceTo(player.position()) < 9)) {
            sound(SoundEvents.WARDEN_HEARTBEAT, 1.2F);
        }
        return echoes.isEmpty() || secondsLeft(NenConfig.COMMON.huntSeconds.get()) == 0;
    }

    /** Los que faltan por encontrar. */
    List<Vec3> remaining() {
        return echoes;
    }

    private boolean perceives(INenCapability cap, Vec3 echo) {
        double distance = echo.distanceTo(player.getEyePosition());
        if (cap.isEnActive()) return distance <= EnHandler.perceptionRadius(cap) * 0.5;
        return cap.getGyoActiveTicks() > 0 && distance <= GYO_RANGE
                && echo.subtract(player.getEyePosition()).normalize().dot(player.getLookAngle()) > 0.8;
    }

    @Override protected int score() { return found; }
    @Override protected ModConfigSpec.IntValue[] marks() { return NenConfig.COMMON.huntEchoes; }

    @Override
    protected Component status() {
        return Component.translatable("training.myhunterxh.bosque.status", found, marks()[2].get(),
                secondsLeft(NenConfig.COMMON.huntSeconds.get()));
    }

    @Override
    protected float progress() {
        return 1.0F - ticks / (NenConfig.COMMON.huntSeconds.get() * 20.0F);
    }
}
