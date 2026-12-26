package com.myhunterxh.happening;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.story.BlockKeeper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Una roca del cielo con mena de Nen. Se posa encima del suelo, sin hacer cráter: solo ocupa el aire que había, así que al deshacerse
 * no deja ni un agujero. Lo que alguien haya construido o picado mientras tanto se queda como esté.
 */
final class FallenRock extends Happening {

    private static final double RADIUS = 2.4;

    private final BlockKeeper keeper;
    private final List<BlockPos> ore = new ArrayList<>();

    FallenRock(ServerLevel level, BlockPos at, boolean exact, Collection<UUID> takers) {
        super(HappeningKind.ROCK, level, at, exact, takers);
        keeper = new BlockKeeper(level);
    }

    @Override
    protected void appear(ServerPlayer near) {
        List<BlockPos> body = new ArrayList<>();
        int r = Mth.ceil(RADIUS);
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, 0, -r), at.offset(r, r + 1, r))) {
            if (p.distToCenterSqr(at.getX() + 0.5, at.getY() + 1.2, at.getZ() + 0.5) > RADIUS * RADIUS) continue;
            if (!level.getBlockState(p).canBeReplaced() || !level.getFluidState(p).isEmpty() || !level.getEntities(null, new AABB(p)).isEmpty()) continue;
            body.add(p.immutable());
        }
        Collections.shuffle(body, new java.util.Random(level.random.nextLong()));
        int rich = Math.min(NenConfig.COMMON.happenRockOre.get(), body.size());
        for (int i = 0; i < body.size(); i++) {
            BlockPos p = body.get(i);
            if (i < rich) ore.add(p);
            keeper.set(p, i < rich ? ModBlocks.NEN_ORE.get().defaultBlockState() : (i % 9 == 0 ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE).defaultBlockState());
        }
        level.playSound(null, at, ModSounds.vanilla("entity.generic.explode"), SoundSource.AMBIENT, 4.0F, 0.6F);
        for (int i = 0; i < 24; i++) level.sendParticles(ParticleTypes.FLAME, at.getX() + 0.5 + i * 0.5, at.getY() + 2 + i, at.getZ() + 0.5, 6, 0.4, 0.4, 0.4, 0.01);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 1, 0, 0, 0, 0);
    }

    @Override
    protected @Nullable Boolean check() {
        if (level.getGameTime() % 20 != 0) return null;
        ore.removeIf(p -> level.isLoaded(p) && !level.getBlockState(p).is(ModBlocks.NEN_ORE.get()));
        level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, at.getX() + 0.5, at.getY() + 3.6, at.getZ() + 0.5, 1, 0.3, 0.1, 0.3, 0.01);
        return ore.isEmpty() ? Boolean.TRUE : null;
    }

    /** Si se recogiera al alejarse, volvería con toda su mena. */
    @Override
    protected boolean packsUp() { return false; }

    @Override
    protected void vanish() {
        ore.clear();
        keeper.fade();
    }

    int oreLeft() { return ore.size(); }
}
