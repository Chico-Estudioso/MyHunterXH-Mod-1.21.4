package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.entity.ExaminerEntity;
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
 * Puesto del Examinador: pequeña caseta de piedra con un atril y un Examinador FIJO
 * (persistente, sin IA → no se mueve ni despawnea) que inicia el Examen Hunter al
 * interactuar. Coherente con los Puestos de Cazadores.
 */
public class ExamPostPiece extends StructurePiece {

    private static final int RADIUS = 4;

    public ExamPostPiece(BlockPos pos) {
        super(ModStructures.EXAM_POST_PIECE.get(), 0, makeBox(pos));
    }

    public ExamPostPiece(CompoundTag tag) {
        super(ModStructures.EXAM_POST_PIECE.get(), tag);
    }

    private static BoundingBox makeBox(BlockPos p) {
        return new BoundingBox(p.getX() - RADIUS, p.getY() - 1, p.getZ() - RADIUS,
                p.getX() + RADIUS, p.getY() + 6, p.getZ() + RADIUS);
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
        int height = 4;

        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState wall = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState pillar = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        BlockState roof = Blocks.STONE_BRICK_SLAB.defaultBlockState();
        BlockState lamp = Blocks.LANTERN.defaultBlockState();

        // Suelo
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                set(level, box, new BlockPos(x, floorY, z), floor);
            }
        }

        // Paredes
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = (x == x0 || x == x1 || z == z0 || z == z1);
                if (edge) {
                    boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                    for (int y = 1; y <= height; y++) {
                        set(level, box, new BlockPos(x, floorY + y, z), corner ? pillar : wall);
                    }
                }
            }
        }

        // Techo
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                set(level, box, new BlockPos(x, floorY + height + 1, z), roof);
            }
        }

        // Puerta frontal (hueco)
        int doorX = (x0 + x1) / 2;
        set(level, box, new BlockPos(doorX, floorY + 1, z0), Blocks.AIR.defaultBlockState());
        set(level, box, new BlockPos(doorX, floorY + 2, z0), Blocks.AIR.defaultBlockState());

        // Linternas en las esquinas del techo
        set(level, box, new BlockPos(x0 + 1, floorY + height + 1, z0 + 1), lamp);
        set(level, box, new BlockPos(x1 - 1, floorY + height + 1, z0 + 1), lamp);
        set(level, box, new BlockPos(x0 + 1, floorY + height + 1, z1 - 1), lamp);
        set(level, box, new BlockPos(x1 - 1, floorY + height + 1, z1 - 1), lamp);

        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        // Atril (lectern) como mesa de registro del examinador
        set(level, box, new BlockPos(cx, floorY + 1, cz), Blocks.LECTERN.defaultBlockState());

        // Examinador FIJO al lado del atril (persistente + sin IA → ni se mueve ni despawnea)
        BlockPos examinerPos = new BlockPos(cx, floorY + 1, cz + 1);
        if (box.isInside(examinerPos)) {
            ServerLevel server = level.getLevel();
            ExaminerEntity examiner = com.myhunterxh.common.registry.ModEntities.EXAMINER.get()
                    .spawn(server, examinerPos, EntitySpawnReason.STRUCTURE);
            if (examiner != null) {
                examiner.setPersistenceRequired();
                examiner.setNoAi(true);
            }
        }
    }

    private void set(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }
}
