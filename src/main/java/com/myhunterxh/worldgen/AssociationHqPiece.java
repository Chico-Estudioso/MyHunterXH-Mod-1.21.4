package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModEntities;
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
 * Sede de la Asociacion de Cazadores: salon de suelo de arena de examen, paredes de
 * cuarzo, faroles de la Asociacion, tablon reforzado, boveda de Jenny y un examinador con
 * cazadores de elite custodiando el lugar.
 */
public class AssociationHqPiece extends StructurePiece {

    private static final int RADIUS = 7;

    public AssociationHqPiece(BlockPos pos) {
        super(ModStructures.ASSOCIATION_HQ_PIECE.get(), 0, makeBox(pos));
    }

    public AssociationHqPiece(CompoundTag tag) {
        super(ModStructures.ASSOCIATION_HQ_PIECE.get(), tag);
    }

    private static BoundingBox makeBox(BlockPos p) {
        return new BoundingBox(p.getX() - RADIUS, p.getY() - 1, p.getZ() - RADIUS,
                p.getX() + RADIUS, p.getY() + 8, p.getZ() + RADIUS);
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
        int height = 6;

        BlockState floor = ModBlocks.EXAM_ARENA_TILE.get().defaultBlockState();
        BlockState wall = Blocks.QUARTZ_BRICKS.defaultBlockState();
        BlockState pillar = Blocks.QUARTZ_PILLAR.defaultBlockState();
        BlockState roof = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
        BlockState lamp = ModBlocks.HUNTER_ASSOCIATION_LAMP.get().defaultBlockState();

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = (x == x0 || x == x1 || z == z0 || z == z1);
                set(level, box, new BlockPos(x, floorY - 1, z), wall);
                set(level, box, new BlockPos(x, floorY, z), floor);
                if (edge) {
                    boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                    for (int y = 1; y <= height; y++) {
                        set(level, box, new BlockPos(x, floorY + y, z), corner ? pillar : wall);
                    }
                } else {
                    for (int y = 1; y <= height; y++) {
                        set(level, box, new BlockPos(x, floorY + y, z), Blocks.AIR.defaultBlockState());
                    }
                }
                set(level, box, new BlockPos(x, floorY + height + 1, z), roof);
            }
        }

        // Puerta amplia en la fachada norte.
        int doorX = (x0 + x1) / 2;
        for (int dx = -1; dx <= 1; dx++) {
            for (int y = 1; y <= 3; y++) {
                set(level, box, new BlockPos(doorX + dx, floorY + y, z0), Blocks.AIR.defaultBlockState());
            }
        }

        // Faroles de la Asociacion en las esquinas interiores.
        set(level, box, new BlockPos(x0 + 1, floorY + height, z0 + 1), lamp);
        set(level, box, new BlockPos(x1 - 1, floorY + height, z0 + 1), lamp);
        set(level, box, new BlockPos(x0 + 1, floorY + height, z1 - 1), lamp);
        set(level, box, new BlockPos(x1 - 1, floorY + height, z1 - 1), lamp);

        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        // Tablon reforzado al fondo, boveda de Jenny a su lado.
        set(level, box, new BlockPos(cx, floorY + 1, z1 - 1),
                ModBlocks.REINFORCED_MISSION_BOARD.get().defaultBlockState());
        set(level, box, new BlockPos(cx + 2, floorY + 1, z1 - 1),
                ModBlocks.JENNY_VAULT.get().defaultBlockState());
        set(level, box, new BlockPos(cx - 2, floorY + 1, z1 - 1),
                ModBlocks.JENNY_VAULT.get().defaultBlockState());

        BlockPos center = new BlockPos(cx, floorY + 1, cz);
        if (box.isInside(center)) {
            ServerLevel server = level.getLevel();
            ModEntities.EXAMINER.get().spawn(server, center, EntitySpawnReason.STRUCTURE);
            ModWorldNpcs.CAZADOR_ELITE.get().spawn(server, center.offset(3, 0, 0), EntitySpawnReason.STRUCTURE);
            ModWorldNpcs.CAZADOR_EXPERIMENTADO.get().spawn(server, center.offset(-3, 0, 0), EntitySpawnReason.STRUCTURE);
            ModWorldNpcs.CAZADOR_NOVEL.get().spawn(server, center.offset(0, 0, 3), EntitySpawnReason.STRUCTURE);
        }
    }

    private void set(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }
}
