package com.myhunterxh.island.training;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.SitePlan;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.HunterAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Pantano · Control: encender seis faroles antes de que la ciénaga te deje sin aura. En Zetsu se escapa menos. */
final class SwampTraining extends Training {

    private static final double REACH = 2.8;
    private static final int LIGHT_TICKS = 30;

    private final boolean[] lit = new boolean[SitePlan.swampLamps().length];
    private int warming;
    private int count;
    /** Aura que queda, en tanto por ciento. Se lleva aparte: aquí no se regenera. */
    private double aura = 100;

    SwampTraining(ServerPlayer player, IslandSite site) {
        super(player, site);
    }

    @Override
    protected void begin() {
        fillAura();
        for (int i = 0; i < lit.length; i++) set(i, Blocks.SOUL_LANTERN);
    }

    private BlockPos lamp(int i) {
        int[] p = SitePlan.swampLamps()[i];
        return at(p[0], 1, p[1]);
    }

    private void set(int i, Block block) {
        level().setBlockAndUpdate(lamp(i), block.defaultBlockState());
    }

    @Override
    protected boolean step() {
        INenCapability cap = cap();
        boolean zetsu = cap.getActiveTechnique() == NenTechnique.ZETSU;
        double leak = NenConfig.COMMON.swampDrain.get() / 20.0 * HunterAttributes.costMult(cap);
        if (player.isInWater()) leak *= 2.0;
        if (zetsu) leak *= 0.4;
        aura -= leak;

        int near = nearest();
        if (near >= 0 && !zetsu) {
            Vec3 p = Vec3.atCenterOf(lamp(near));
            show(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 1, 0.3, 0.01);
            if (++warming >= LIGHT_TICKS) {
                warming = 0;
                lit[near] = true;
                count++;
                aura -= NenConfig.COMMON.swampLampCost.get() * HunterAttributes.costMult(cap);
                set(near, Blocks.LANTERN);
                show(ParticleTypes.FLAME, p.x, p.y, p.z, 24, 0.3, 0.05);
                sound(SoundEvents.FLINTANDSTEEL_USE, 0.8F + count * 0.1F);
            }
        } else {
            warming = 0;
            if (near >= 0 && ticks % 20 == 0) {
                player.displayClientMessage(Component.translatable("training.myhunterxh.pantano.zetsu"), true);
            }
        }
        for (int i = 0; i < lit.length; i++) {
            if (lit[i] || ticks % 6 != 0) continue;
            Vec3 p = Vec3.atCenterOf(lamp(i));
            for (int y = 1; y < 8; y++) show(ParticleTypes.SOUL, p.x, p.y + y, p.z, 1, 0.05, 0.0);
        }
        cap.setCurrentAura((float) (cap.getMaxAura() * Math.max(0, aura) / 100.0));
        return aura <= 0 || count == lit.length || secondsLeft(NenConfig.COMMON.swampSeconds.get()) == 0;
    }

    private int nearest() {
        for (int i = 0; i < lit.length; i++) {
            if (!lit[i] && Vec3.atCenterOf(lamp(i)).distanceTo(player.position().add(0, 1, 0)) <= REACH) return i;
        }
        return -1;
    }

    @Override
    protected void cleanup() {
        for (int i = 0; i < lit.length; i++) set(i, Blocks.SOUL_LANTERN);
    }

    @Override
    protected int score() {
        return count == lit.length ? (int) Math.ceil(Math.max(0, aura)) : 0;
    }

    @Override protected ModConfigSpec.IntValue[] marks() { return NenConfig.COMMON.swampAura; }

    @Override
    protected Component status() {
        return Component.translatable("training.myhunterxh.pantano.status", count, lit.length,
                (int) Math.ceil(Math.max(0, aura)), secondsLeft(NenConfig.COMMON.swampSeconds.get()));
    }

    @Override
    protected float progress() {
        return (float) (aura / 100.0);
    }
}
