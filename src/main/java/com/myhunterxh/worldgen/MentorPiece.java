package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.common.registry.ModEntities;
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

import java.util.function.Supplier;

/** Pieza procedural: construye el edificio del mentor y lo spawnea dentro. */
public class MentorPiece extends StructurePiece {

    private static final int RADIUS = 5;

    private final String mentorId;
    private final MentorStructure.Style style;

    public MentorPiece(BlockPos pos, String mentorId, MentorStructure.Style style) {
        super(ModStructures.MENTOR_PIECE.get(), 0, makeBox(pos, style));
        this.mentorId = mentorId;
        this.style = style;
    }

    public MentorPiece(CompoundTag tag) {
        super(ModStructures.MENTOR_PIECE.get(), tag);
        this.mentorId = tag.getString("mentor");
        this.style = MentorStructure.Style.valueOf(tag.getString("style"));
    }

    private static BoundingBox makeBox(BlockPos p, MentorStructure.Style style) {
        int h = switch (style) {
            case TOWER -> 62;
            case LIGHTHOUSE -> 18;
            default -> 8;
        };
        return new BoundingBox(p.getX() - RADIUS, p.getY() - 2, p.getZ() - RADIUS,
                p.getX() + RADIUS, p.getY() + h, p.getZ() + RADIUS);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("mentor", mentorId);
        tag.putString("style", style.name());
    }

    @Override
    public void postProcess(WorldGenLevel level, net.minecraft.world.level.StructureManager mgr,
                            ChunkGenerator gen, RandomSource rng, BoundingBox box,
                            ChunkPos chunk, BlockPos blockPos) {
        BoundingBox bb = this.getBoundingBox();
        int x0 = bb.minX(), z0 = bb.minZ(), x1 = bb.maxX(), z1 = bb.maxZ();
        int floorY = bb.minY() + 2;

        BlockState floor = paletteFloor();
        BlockState wall = paletteWall();
        int height = (style == MentorStructure.Style.TOWER) ? 60
                : (style == MentorStructure.Style.LIGHTHOUSE ? 16 : 5);

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = (x == x0 || x == x1 || z == z0 || z == z1);
                set(level, box, new BlockPos(x, floorY, z), floor);
                if (edge) {
                    for (int y = 1; y < height; y++) {
                        set(level, box, new BlockPos(x, floorY + y, z), wall);
                    }
                }
                set(level, box, new BlockPos(x, floorY + height, z), floor);
            }
        }

        // Hueco de puerta en una pared.
        int doorX = (x0 + x1) / 2;
        set(level, box, new BlockPos(doorX, floorY + 1, z0), Blocks.AIR.defaultBlockState());
        set(level, box, new BlockPos(doorX, floorY + 2, z0), Blocks.AIR.defaultBlockState());

        // Spawn del mentor en el centro.
        int cx = (x0 + x1) / 2;
        int cz = (z0 + z1) / 2;
        BlockPos center = new BlockPos(cx, floorY + 1, cz);
        if (box.isInside(center)) {
            spawnMentor(level, center);
        }
    }

    private void spawnMentor(WorldGenLevel level, BlockPos pos) {
        Supplier<EntityType<MentorEntity>> sup = ModEntities.mentorType(mentorId);
        if (sup == null) return;
        ServerLevel server = level.getLevel();
        EntityType<MentorEntity> type = sup.get();
        type.spawn(server, pos, EntitySpawnReason.STRUCTURE);
    }

    private void set(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }

    private BlockState paletteFloor() {
        return switch (style) {
            case DOJO -> Blocks.OAK_PLANKS.defaultBlockState();
            case ARENA -> Blocks.SMOOTH_SANDSTONE.defaultBlockState();
            case LIGHTHOUSE -> Blocks.STONE_BRICKS.defaultBlockState();
            case MOUNTAIN -> Blocks.STONE.defaultBlockState();
            case THRONE -> Blocks.POLISHED_BLACKSTONE.defaultBlockState();
            case TOWER -> Blocks.STONE_BRICKS.defaultBlockState();
        };
    }

    private BlockState paletteWall() {
        return switch (style) {
            case DOJO -> Blocks.OAK_LOG.defaultBlockState();
            case ARENA -> Blocks.SANDSTONE.defaultBlockState();
            case LIGHTHOUSE -> Blocks.STONE_BRICKS.defaultBlockState();
            case MOUNTAIN -> Blocks.COBBLESTONE.defaultBlockState();
            case THRONE -> Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            case TOWER -> Blocks.STONE_BRICKS.defaultBlockState();
        };
    }
}
