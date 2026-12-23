package com.myhunterxh.island.training;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.RaceTrack;
import com.myhunterxh.network.GpsTargetPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.network.PacketDistributor;

/** Pradera · Agilidad: una vuelta pasando por ocho columnas de luz. */
final class RaceTraining extends Training {

    private static final double REACH = 4.5;

    private int next;
    private int time = Integer.MAX_VALUE;

    RaceTraining(ServerPlayer player, IslandSite site) {
        super(player, site);
    }

    @Override
    protected void begin() {
        guide();
    }

    @Override
    protected boolean step() {
        double[] p = RaceTrack.point(next);
        if (ticks % 4 == 0) {
            for (int y = 0; y < 14; y++) show(ParticleTypes.END_ROD, p[0], p[1] + y, p[2], 1, 0.15, 0.0);
            show(ParticleTypes.CHERRY_LEAVES, p[0], p[1] + 2, p[2], 3, 1.2, 0.0);
        }
        if (Math.hypot(player.getX() - p[0], player.getZ() - p[2]) <= REACH) {
            next++;
            sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F + next * 0.1F);
            if (next == RaceTrack.POINTS) {
                time = (ticks + 19) / 20;
                return true;
            }
            guide();
        }
        return ticks > marks()[0].get() * 20;
    }

    private void guide() {
        double[] p = RaceTrack.point(next);
        PacketDistributor.sendToPlayer(player, new GpsTargetPacket(BlockPos.containing(p[0], p[1], p[2]), false,
                (next + 1) + "/" + RaceTrack.POINTS));
    }

    @Override
    protected void cleanup() {
        PacketDistributor.sendToPlayer(player, new GpsTargetPacket(BlockPos.ZERO, true, ""));
    }

    @Override protected int score() { return time; }
    @Override protected boolean lowerIsBetter() { return true; }
    @Override protected ModConfigSpec.IntValue[] marks() { return NenConfig.COMMON.raceSeconds; }

    @Override
    protected Component status() {
        return Component.translatable("training.myhunterxh.pradera.status", next, RaceTrack.POINTS, ticks / 20);
    }

    @Override
    protected float progress() {
        return 1.0F - ticks / (marks()[0].get() * 20.0F);
    }
}
