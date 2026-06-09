package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.entity.MentorEntity;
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

import java.util.List;
import java.util.function.Supplier;

/**
 * Campo de entrenamiento: patio de baldosa de arena rodeado por un muro bajo, con maniquis
 * de entrenamiento en las esquinas, una forja de Nen al fondo y un mentor principiante que
 * entrena en el centro.
 */
public class TrainingGroundPiece extends StructurePiece {

    private static final int RADIUS = 6;

    private static final List<Supplier<EntityType<MentorEntity>>> MENTORS =
            List.of(ModEntities.GON, ModEntities.KILLUA, ModEntities.LEORIO,
                    ModEntities.KURAPIKA, ModEntities.ILLUMI, ModEntities.PAIRO);

    public TrainingGroundPiece(BlockPos pos) {
        super(ModStructures.TRAINING_GROUND_PIECE.get(), 0, makeBox(pos));
    }

    public TrainingGroundPiece(CompoundTag tag) {
        super(ModStructures.TRAINING_GROUND_PIECE.get(), tag);
    }

    private static BoundingBox makeBox(BlockPos p) {
        return new BoundingBox(p.getX() - RADIUS, p.getY() - 1, p.getZ() - RADIUS,
                p.getX() + RADIUS, p.getY() + 4, p.getZ() + RADIUS);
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

        BlockState floor = ModBlocks.EXAM_ARENA_TILE.get().defaultBlockState();
        BlockState wall = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState dummy = ModBlocks.TRAINING_DUMMY.get().defaultBlockState();

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                set(level, box, new BlockPos(x, floorY, z), floor);
                boolean edge = (x == x0 || x == x1 || z == z0 || z == z1);
                if (edge) {
                    set(level, box, new BlockPos(x, floorY + 1, z), wall);
                }
            }
        }

        // Hueco de entrada en el muro norte.
        int doorX = (x0 + x1) / 2;
        set(level, box, new BlockPos(doorX, floorY + 1, z0), Blocks.AIR.defaultBlockState());

        // Maniquis en las cuatro esquinas interiores.
        set(level, box, new BlockPos(x0 + 1, floorY + 1, z0 + 1), dummy);
        set(level, box, new BlockPos(x1 - 1, floorY + 1, z0 + 1), dummy);
        set(level, box, new BlockPos(x0 + 1, floorY + 1, z1 - 1), dummy);
        set(level, box, new BlockPos(x1 - 1, floorY + 1, z1 - 1), dummy);

        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        // Forja de Nen al fondo del patio.
        set(level, box, new BlockPos(cx, floorY + 1, z1 - 1),
                ModBlocks.NEN_FORGE.get().defaultBlockState());

        BlockPos center = new BlockPos(cx, floorY + 1, cz);
        if (box.isInside(center)) {
            ServerLevel server = level.getLevel();
            MENTORS.get(rng.nextInt(MENTORS.size())).get().spawn(server, center, EntitySpawnReason.STRUCTURE);
        }
    }

    private void set(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }
}
