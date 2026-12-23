package com.myhunterxh.island.training;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.SitePlan;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.WindPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.network.PacketDistributor;

/** Altiplano · Aura: sostener el Ren dentro del círculo mientras el viento empuja y cambia de lado. */
final class WindTraining extends Training {

    private static final int GUST = 90;

    private double angle;
    private int held;

    WindTraining(ServerPlayer player, IslandSite site) {
        super(player, site);
    }

    @Override
    protected void begin() {
        fillAura();
        cap().setRenCooldownTicks(0);
        angle = player.getRandom().nextDouble() * 2 * Math.PI;
    }

    @Override
    protected boolean step() {
        INenCapability cap = cap();
        boolean ren = cap.getRenActiveTicks() > 0;
        boolean inside = fromCenter() <= SitePlan.WIND_RING + 0.6;
        if (ren && inside) held++;

        if (ticks % GUST == 0) {
            angle += Math.PI * (0.4 + 0.9 * player.getRandom().nextDouble());
            sound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.6F);
        }
        double gust = 0.7 + 0.5 * Math.sin(ticks * 2 * Math.PI / GUST);
        double push = NenConfig.COMMON.windPush.get() * gust * (ren ? 0.5 : 1.0);
        double dx = Math.cos(angle), dz = Math.sin(angle);
        PacketDistributor.sendToPlayer(player, new WindPacket((float) (dx * push), (float) (dz * push)));

        if (ticks % 2 == 0) {
            Vec3 c = center();
            for (int i = 0; i < 4; i++) {
                double side = (player.getRandom().nextDouble() - 0.5) * 18, back = -6 - player.getRandom().nextDouble() * 6;
                level().sendParticles(player, ParticleTypes.CLOUD, true, true,
                        c.x + dx * back - dz * side, c.y + 0.4 + player.getRandom().nextDouble() * 3, c.z + dz * back + dx * side,
                        0, dx, 0.0, dz, 0.9);
            }
        }
        if (!inside && ticks % 20 == 0) {
            player.displayClientMessage(Component.translatable("training.myhunterxh.back_inside"), true);
        }
        return secondsLeft(NenConfig.COMMON.windTotalSeconds.get()) == 0;
    }

    @Override protected int score() { return held / 20; }
    @Override protected ModConfigSpec.IntValue[] marks() { return NenConfig.COMMON.windSeconds; }

    @Override
    protected Component status() {
        return Component.translatable("training.myhunterxh.altiplano.status", held / 20,
                secondsLeft(NenConfig.COMMON.windTotalSeconds.get()));
    }

    @Override
    protected float progress() {
        return held / (marks()[2].get() * 20.0F);
    }
}
