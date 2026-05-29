package com.myhunterxh.worldgen;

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

/** Guarida de la Mafia: sotano con habitacion, cofres, jefe y guardias. */
public class MafiaLairPiece extends StructurePiece {

    private static final int RADIUS = 7;

    public MafiaLairPiece(BlockPos pos) {
        super(ModStructures.MAFIA_LAIR_PIECE.get(), 0, makeBox(pos));
    }

    public MafiaLairPiece(CompoundTag tag) {
        super(ModStructures.MAFIA_LAIR_PIECE.get(), tag);
    }

    private static BoundingBox makeBox(BlockPos p) {
        return new BoundingBox(p.getX() - RADIUS, p.getY() - 6, p.getZ() - RADIUS,
                p.getX() + RADIUS, p.getY() + 5, p.getZ() + RADIUS);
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

        BlockState wall = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = (x == x0 || x == x1 || z == z0 || z == z1);
                set(level, box, new BlockPos(x, floorY - 1, z), wall);
                set(level, box, new BlockPos(x, floorY, z), floor);
                if (edge) {
                    for (int y = 1; y <= height; y++) {
                        set(level, box, new BlockPos(x, floorY + y, z), wall);
                    }
                }
                set(level, box, new BlockPos(x, floorY + height + 1, z), wall);
            }
        }

        // Escalera de entrada (hueco en el techo y pared).
        int doorX = (x0 + x1) / 2;
        for (int y = 1; y <= height + 1; y++) {
            set(level, box, new BlockPos(doorX, floorY + y, z0), Blocks.AIR.defaultBlockState());
        }

        // Cofres en dos esquinas.
        set(level, box, new BlockPos(x0 + 1, floorY + 1, z0 + 1), Blocks.CHEST.defaultBlockState());
        set(level, box, new BlockPos(x1 - 1, floorY + 1, z1 - 1), Blocks.CHEST.defaultBlockState());

        // Jefe en el centro + guardias.
        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        BlockPos center = new BlockPos(cx, floorY + 1, cz);
        if (box.isInside(center)) {
            ServerLevel server = level.getLevel();
            ModWorldNpcs.JEFE_MAFIOSO.get().spawn(server, center, EntitySpawnReason.STRUCTURE);
            ModWorldNpcs.MAFIA_GUARD.get().spawn(server, center.offset(2, 0, 0), EntitySpawnReason.STRUCTURE);
            ModWorldNpcs.MAFIA_GUARD.get().spawn(server, center.offset(-2, 0, 0), EntitySpawnReason.STRUCTURE);
        }
    }

    private void set(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }
}
