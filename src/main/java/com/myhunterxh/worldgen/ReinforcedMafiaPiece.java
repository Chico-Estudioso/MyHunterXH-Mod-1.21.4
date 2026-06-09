package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.common.registry.ModWorldNpcs;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Refugio mafioso reforzado: bunker de paredes de piedra profunda con suelo de mafia,
 * boveda de Jenny, cofre con botin (incluida Gema de Nen) y jefe mafioso con guardias.
 * Variante mas dura y rica que la guarida estandar.
 */
public class ReinforcedMafiaPiece extends StructurePiece {

    private static final int RADIUS = 6;

    public ReinforcedMafiaPiece(BlockPos pos) {
        super(ModStructures.REINFORCED_MAFIA_PIECE.get(), 0, makeBox(pos));
    }

    public ReinforcedMafiaPiece(CompoundTag tag) {
        super(ModStructures.REINFORCED_MAFIA_PIECE.get(), tag);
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
        int height = 5;

        BlockState wall = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState cracked = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        BlockState floor = ModBlocks.MAFIA_FLOOR.get().defaultBlockState();

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = (x == x0 || x == x1 || z == z0 || z == z1);
                BlockState w = rng.nextInt(6) == 0 ? cracked : wall;
                set(level, box, new BlockPos(x, floorY - 1, z), w);
                set(level, box, new BlockPos(x, floorY, z), floor);
                if (edge) {
                    for (int y = 1; y <= height; y++) {
                        set(level, box, new BlockPos(x, floorY + y, z), w);
                    }
                } else {
                    for (int y = 1; y <= height; y++) {
                        set(level, box, new BlockPos(x, floorY + y, z), Blocks.AIR.defaultBlockState());
                    }
                }
                set(level, box, new BlockPos(x, floorY + height + 1, z), w);
            }
        }

        // Entrada en la pared norte.
        int doorX = (x0 + x1) / 2;
        set(level, box, new BlockPos(doorX, floorY + 1, z0), Blocks.AIR.defaultBlockState());
        set(level, box, new BlockPos(doorX, floorY + 2, z0), Blocks.AIR.defaultBlockState());

        // Iluminacion tenue.
        set(level, box, new BlockPos(x0 + 1, floorY + 3, z0 + 1), Blocks.SOUL_LANTERN.defaultBlockState());
        set(level, box, new BlockPos(x1 - 1, floorY + 3, z1 - 1), Blocks.SOUL_LANTERN.defaultBlockState());

        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        // Boveda de Jenny custodiada al fondo.
        set(level, box, new BlockPos(cx, floorY + 1, z1 - 1),
                ModBlocks.JENNY_VAULT.get().defaultBlockState());

        // Cofre con botin (Gema de Nen y cristal en bruto).
        BlockPos chestPos = new BlockPos(x0 + 1, floorY + 1, z1 - 1);
        set(level, box, chestPos, Blocks.CHEST.defaultBlockState());
        if (box.isInside(chestPos)) {
            BlockEntity be = level.getBlockEntity(chestPos);
            if (be instanceof ChestBlockEntity chest) {
                chest.setItem(13, new ItemStack(ModItems.JENNY.get(), 8 + rng.nextInt(12)));
                if (rng.nextBoolean()) {
                    chest.setItem(11, new ItemStack(ModItems.NEN_GEM.get(), 1 + rng.nextInt(3)));
                }
            }
        }

        BlockPos center = new BlockPos(cx, floorY + 1, cz);
        if (box.isInside(center)) {
            ServerLevel server = level.getLevel();
            ModWorldNpcs.JEFE_MAFIOSO.get().spawn(server, center, EntitySpawnReason.STRUCTURE);
            ModWorldNpcs.MAFIA_GUARD.get().spawn(server, center.offset(3, 0, 2), EntitySpawnReason.STRUCTURE);
            ModWorldNpcs.MAFIA_GUARD.get().spawn(server, center.offset(-3, 0, -2), EntitySpawnReason.STRUCTURE);
            ModWorldNpcs.MAFIOSO_ARMADO.get().spawn(server, center.offset(2, 0, -2), EntitySpawnReason.STRUCTURE);
        }
    }

    private void set(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }
}
