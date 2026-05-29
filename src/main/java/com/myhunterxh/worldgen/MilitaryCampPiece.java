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

/** Campamento Militar: plataforma con barracas de piedra y soldados peligrosos. */
public class MilitaryCampPiece extends StructurePiece {

    private static final int RADIUS = 8;

    public MilitaryCampPiece(BlockPos pos) {
        super(ModStructures.MILITARY_CAMP_PIECE.get(), 0, makeBox(pos));
    }

    public MilitaryCampPiece(CompoundTag tag) {
        super(ModStructures.MILITARY_CAMP_PIECE.get(), tag);
    }

    private static BoundingBox makeBox(BlockPos p) {
        return new BoundingBox(p.getX() - RADIUS, p.getY() - 1, p.getZ() - RADIUS,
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

        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState wall = Blocks.COBBLESTONE.defaultBlockState();

        // Plataforma + muro perimetral bajo (empalizada).
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                set(level, box, new BlockPos(x, floorY, z), floor);
                if (x == x0 || x == x1 || z == z0 || z == z1) {
                    set(level, box, new BlockPos(x, floorY + 1, z), wall);
                    set(level, box, new BlockPos(x, floorY + 2, z), wall);
                }
            }
        }
        // Dos barracas pequenas (postes y techo de lana).
        buildTent(level, box, x0 + 2, floorY, z0 + 2);
        buildTent(level, box, x1 - 4, floorY, z1 - 4);

        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        BlockPos center = new BlockPos(cx, floorY + 1, cz);
        if (box.isInside(center)) {
            ServerLevel server = level.getLevel();
            ModWorldNpcs.SOLDADO_PELIGROSO.get().spawn(server, center, EntitySpawnReason.STRUCTURE);
            ModWorldNpcs.SOLDADO_PELIGROSO.get().spawn(server, center.offset(3, 0, 0), EntitySpawnReason.STRUCTURE);
            ModWorldNpcs.MERCENARIO_ELITE.get().spawn(server, center.offset(-3, 0, 0), EntitySpawnReason.STRUCTURE);
        }
    }

    private void buildTent(WorldGenLevel level, BoundingBox box, int bx, int by, int bz) {
        BlockState roof = Blocks.GREEN_WOOL.defaultBlockState();
        BlockState post = Blocks.OAK_FENCE.defaultBlockState();
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                set(level, box, new BlockPos(bx + x, by + 3, bz + z), roof);
            }
        }
        set(level, box, new BlockPos(bx, by + 1, bz), post);
        set(level, box, new BlockPos(bx, by + 2, bz), post);
        set(level, box, new BlockPos(bx + 2, by + 1, bz + 2), post);
        set(level, box, new BlockPos(bx + 2, by + 2, bz + 2), post);
    }

    private void set(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }
}
