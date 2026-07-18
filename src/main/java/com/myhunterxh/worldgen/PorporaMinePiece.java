package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.common.registry.ModWorldNpcs;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Mina de Pórpora: un pozo escalonado excavado en el terreno, con vetas de mena de Nen expuestas en
 * las paredes, vigas de soporte iluminadas y un par de Guardianes vigilando la explotación.
 */
public class PorporaMinePiece extends StructurePiece {

    private static final int RADIUS = 5;
    private static final int DEPTH = 7;

    public PorporaMinePiece(BlockPos pos) {
        super(ModStructures.PORPORA_MINE_PIECE.get(), 0, makeBox(pos));
    }

    public PorporaMinePiece(CompoundTag tag) {
        super(ModStructures.PORPORA_MINE_PIECE.get(), tag);
    }

    private static BoundingBox makeBox(BlockPos p) {
        return new BoundingBox(p.getX() - RADIUS, p.getY() - DEPTH, p.getZ() - RADIUS,
                p.getX() + RADIUS, p.getY() + 2, p.getZ() + RADIUS);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
    }

    @Override
    public void postProcess(WorldGenLevel level, net.minecraft.world.level.StructureManager mgr,
                            ChunkGenerator gen, RandomSource rng, BoundingBox box,
                            ChunkPos chunk, BlockPos blockPos) {
        BoundingBox bb = this.getBoundingBox();
        int cx = (bb.minX() + bb.maxX()) / 2, cz = (bb.minZ() + bb.maxZ()) / 2;
        int topY = bb.maxY() - 2;

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState ore = ModBlocks.NEN_ORE.get().defaultBlockState();
        BlockState wall = ModBlocks.PORPORA_STONE.get().defaultBlockState();
        BlockState beam = ModBlocks.PORPORA_LOG.get().defaultBlockState();
        BlockState lamp = Blocks.SHROOMLIGHT.defaultBlockState();

        // Pozo escalonado: cada nivel más profundo es un poco más estrecho.
        for (int d = 0; d < DEPTH; d++) {
            int y = topY - d;
            int r = Math.max(1, RADIUS - d / 2);
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    BlockPos p = new BlockPos(cx + x, y, cz + z);
                    boolean edge = Math.abs(x) == r || Math.abs(z) == r;
                    if (edge) {
                        // Pared del pozo con vetas de mena intercaladas.
                        set(level, box, p, ((x + z + d) % 3 == 0) ? ore : wall);
                    } else {
                        set(level, box, p, air); // hueco excavado
                    }
                }
            }
        }
        // Vigas de soporte iluminadas en las 4 esquinas del borde superior.
        for (int[] c : new int[][]{{-RADIUS, -RADIUS}, {-RADIUS, RADIUS}, {RADIUS, -RADIUS}, {RADIUS, RADIUS}}) {
            set(level, box, new BlockPos(cx + c[0], topY, cz + c[1]), beam);
            set(level, box, new BlockPos(cx + c[0], topY + 1, cz + c[1]), lamp);
        }
        // Suelo del fondo iluminado.
        set(level, box, new BlockPos(cx, topY - DEPTH + 1, cz), lamp);

        BlockPos guard = new BlockPos(cx, topY + 1, cz);
        if (box.isInside(guard)) {
            ServerLevel server = level.getLevel();
            ModWorldNpcs.PORPORA_ALQUIMISTA.get().spawn(server, guard, EntitySpawnReason.STRUCTURE);
            ModWorldNpcs.PORPORA_CENTINELA.get().spawn(server, guard.offset(2, 0, 0), EntitySpawnReason.STRUCTURE);
        }
    }

    private void set(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }
}
