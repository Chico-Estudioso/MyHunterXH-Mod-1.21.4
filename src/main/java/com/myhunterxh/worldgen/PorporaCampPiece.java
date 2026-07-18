package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.common.registry.ModWorldNpcs;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Campamento de Pórpora: plataforma amurallada con torres y varios Guardianes de Pórpora. */
public class PorporaCampPiece extends StructurePiece {

    private static final int RADIUS = 9;

    public PorporaCampPiece(BlockPos pos) {
        super(ModStructures.PORPORA_CAMP_PIECE.get(), 0, makeBox(pos));
    }

    public PorporaCampPiece(CompoundTag tag) {
        super(ModStructures.PORPORA_CAMP_PIECE.get(), tag);
    }

    private static BoundingBox makeBox(BlockPos p) {
        return new BoundingBox(p.getX() - RADIUS, p.getY() - 1, p.getZ() - RADIUS,
                p.getX() + RADIUS, p.getY() + 7, p.getZ() + RADIUS);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
    }

    @Override
    public void postProcess(WorldGenLevel level, net.minecraft.world.level.StructureManager mgr,
                            ChunkGenerator gen, RandomSource rng, BoundingBox box,
                            ChunkPos chunk, BlockPos blockPos) {
        BoundingBox bb = this.getBoundingBox();
        int x0 = bb.minX(), z0 = bb.minZ(), x1 = bb.maxX(), z1 = bb.maxZ();
        int floorY = bb.minY() + 1;

        BlockState floor = ModBlocks.PORPORA_ROCK.get().defaultBlockState();
        BlockState wall = ModBlocks.PORPORA_STONE.get().defaultBlockState();
        BlockState pillar = ModBlocks.PORPORA_LOG.get().defaultBlockState();
        BlockState lamp = Blocks.SHROOMLIGHT.defaultBlockState();

        // Plataforma + muralla perimetral (2 de alto) con torres iluminadas en las esquinas.
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                set(level, box, new BlockPos(x, floorY, z), floor);
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                if (edge) {
                    set(level, box, new BlockPos(x, floorY + 1, z), wall);
                    set(level, box, new BlockPos(x, floorY + 2, z), wall);
                }
            }
        }
        // Torres en las 4 esquinas (pilar de 4 + faro).
        for (int[] c : new int[][]{{x0, z0}, {x0, z1}, {x1, z0}, {x1, z1}}) {
            for (int dy = 1; dy <= 4; dy++) set(level, box, new BlockPos(c[0], floorY + dy, c[1]), pillar);
            set(level, box, new BlockPos(c[0], floorY + 5, c[1]), lamp);
        }
        // Faro central.
        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        set(level, box, new BlockPos(cx, floorY + 1, cz), lamp);

        BlockPos center = new BlockPos(cx, floorY + 1, cz);
        if (box.isInside(center)) {
            ServerLevel server = level.getLevel();
            // Guarnición: varios Guardianes de Pórpora de tipos variados.
            spawn(server, ModWorldNpcs.PORPORA_CENTINELA.get(), center.offset(2, 0, 2));
            spawn(server, ModWorldNpcs.PORPORA_TITIRITERO.get(), center.offset(-2, 0, 2));
            spawn(server, ModWorldNpcs.PORPORA_ESPECTRO.get(), center.offset(2, 0, -2));
            spawn(server, ModWorldNpcs.PORPORA_CONJURADOR.get(), center.offset(-2, 0, -2));
            spawn(server, ModWorldNpcs.PORPORA_VIDENTE.get(), center);
        }
    }

    private void spawn(ServerLevel server, EntityType<?> type, BlockPos pos) {
        type.spawn(server, pos, EntitySpawnReason.STRUCTURE);
    }

    private void set(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }
}
