package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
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
 * Yacimiento de Nen: blob esferico de mena de Nen y cristal de Nen alrededor de un nucleo
 * hueco iluminado por un farol de aura, con un cofre de cristal en bruto. Toda la mena de
 * Nen del mundo sale de aqui.
 */
public class NenDepositPiece extends StructurePiece {

    private static final int RADIUS = 4;

    public NenDepositPiece(BlockPos pos) {
        super(ModStructures.NEN_DEPOSIT_PIECE.get(), 0, makeBox(pos));
    }

    public NenDepositPiece(CompoundTag tag) {
        super(ModStructures.NEN_DEPOSIT_PIECE.get(), tag);
    }

    private static BoundingBox makeBox(BlockPos p) {
        int r = RADIUS + 1;
        return new BoundingBox(p.getX() - r, p.getY() - r, p.getZ() - r,
                p.getX() + r, p.getY() + r, p.getZ() + r);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
    }

    @Override
    public void postProcess(WorldGenLevel level, net.minecraft.world.level.StructureManager mgr,
                            ChunkGenerator gen, RandomSource rng, BoundingBox box,
                            ChunkPos chunk, BlockPos blockPos) {
        BoundingBox bb = this.getBoundingBox();
        int cx = (bb.minX() + bb.maxX()) / 2;
        int cy = (bb.minY() + bb.maxY()) / 2;
        int cz = (bb.minZ() + bb.maxZ()) / 2;

        BlockState ore = ModBlocks.NEN_ORE.get().defaultBlockState();
        BlockState crystal = ModBlocks.NEN_CRYSTAL_BLOCK.get().defaultBlockState();

        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dy = -RADIUS; dy <= RADIUS; dy++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist > RADIUS + 0.4) continue;
                    BlockPos p = new BlockPos(cx + dx, cy + dy, cz + dz);
                    if (dist <= 1.4) {
                        set(level, box, p, Blocks.AIR.defaultBlockState());
                    } else {
                        int roll = rng.nextInt(100);
                        if (roll < 55) {
                            set(level, box, p, ore);
                        } else if (roll < 73) {
                            set(level, box, p, crystal);
                        }
                        // resto: deja la roca natural existente.
                    }
                }
            }
        }

        // Nucleo: farol de aura arriba, cofre con cristal en bruto abajo.
        set(level, box, new BlockPos(cx, cy + 1, cz), ModBlocks.AURA_LANTERN.get().defaultBlockState());
        BlockPos chestPos = new BlockPos(cx, cy - 1, cz);
        set(level, box, chestPos, Blocks.CHEST.defaultBlockState());
        if (box.isInside(chestPos)) {
            BlockEntity be = level.getBlockEntity(chestPos);
            if (be instanceof ChestBlockEntity chest) {
                chest.setItem(13, new ItemStack(ModItems.RAW_NEN_CRYSTAL.get(), 4 + rng.nextInt(6)));
                if (rng.nextBoolean()) {
                    chest.setItem(11, new ItemStack(ModItems.NEN_GEM.get(), 1 + rng.nextInt(2)));
                }
            }
        }
    }

    private void set(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }
}
