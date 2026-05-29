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

import java.util.List;

/**
 * Puesto de Cazadores: caseta de madera con tablon de misiones, cazadores patrullando
 * y un mentor principiante aleatorio. El puesto es menos frecuente que antes
 * (spacing 48) para que cada encuentro sea especial.
 */
public class HunterPostPiece extends StructurePiece {

    private static final int RADIUS = 5;

    // Mentores principiante que pueden aparecer aleatoriamente en el puesto.
    @SuppressWarnings("unchecked")
    private static final List<net.neoforged.neoforge.registries.DeferredHolder<?, ?>> MENTORS =
            List.of(ModEntities.GON, ModEntities.KILLUA, ModEntities.LEORIO,
                    ModEntities.KURAPIKA, ModEntities.ILLUMI, ModEntities.PAIRO);

    public HunterPostPiece(BlockPos pos) {
        super(ModStructures.HUNTER_POST_PIECE.get(), 0, makeBox(pos));
    }

    public HunterPostPiece(CompoundTag tag) {
        super(ModStructures.HUNTER_POST_PIECE.get(), tag);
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

        BlockState floor = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState wall = Blocks.SPRUCE_LOG.defaultBlockState();
        BlockState roof = Blocks.SPRUCE_SLAB.defaultBlockState();
        BlockState lamp = Blocks.LANTERN.defaultBlockState();

        // Suelo
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                set(level, box, new BlockPos(x, floorY, z), floor);
            }
        }

        // Paredes de tronco
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = (x == x0 || x == x1 || z == z0 || z == z1);
                if (edge) {
                    for (int y = 1; y <= height; y++) {
                        set(level, box, new BlockPos(x, floorY + y, z), wall);
                    }
                }
            }
        }

        // Techo de losa
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                set(level, box, new BlockPos(x, floorY + height + 1, z), roof);
            }
        }

        // Puerta (hueco en la pared frontal)
        int doorX = (x0 + x1) / 2;
        set(level, box, new BlockPos(doorX, floorY + 1, z0), Blocks.AIR.defaultBlockState());
        set(level, box, new BlockPos(doorX, floorY + 2, z0), Blocks.AIR.defaultBlockState());

        // Linternas en las esquinas del techo
        set(level, box, new BlockPos(x0 + 1, floorY + height + 1, z0 + 1), lamp);
        set(level, box, new BlockPos(x1 - 1, floorY + height + 1, z0 + 1), lamp);
        set(level, box, new BlockPos(x0 + 1, floorY + height + 1, z1 - 1), lamp);
        set(level, box, new BlockPos(x1 - 1, floorY + height + 1, z1 - 1), lamp);

        // Tablon de misiones centrado
        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        set(level, box, new BlockPos(cx, floorY + 1, cz),
                ModBlocks.MISSION_BOARD.get().defaultBlockState());

        // Cofre con suministros
        set(level, box, new BlockPos(x0 + 1, floorY + 1, z1 - 1), Blocks.CHEST.defaultBlockState());

        // NPCs (solo si el chunk ya está siendo procesado)
        BlockPos center = new BlockPos(cx, floorY + 1, cz + 1);
        if (box.isInside(center)) {
            ServerLevel server = level.getLevel();
            // Cazadores patrullando
            ModWorldNpcs.CAZADOR_NOVEL.get().spawn(server, center.offset(2, 0, 0), EntitySpawnReason.STRUCTURE);
            ModWorldNpcs.CAZADOR_EXPERIMENTADO.get().spawn(server, center.offset(-2, 0, 0), EntitySpawnReason.STRUCTURE);
            // Mentor principiante aleatorio
            int mentorIdx = rng.nextInt(MENTORS.size());
            @SuppressWarnings("unchecked")
            var mentorType = (net.minecraft.world.entity.EntityType<com.myhunterxh.entity.MentorEntity>)
                    MENTORS.get(mentorIdx).get();
            mentorType.spawn(server, center, EntitySpawnReason.STRUCTURE);
        }
    }

    private void set(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }
}
