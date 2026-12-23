package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Casa de subastas (arco 2): una sala con pasillo central de alfombra, bancos a los lados y un escenario al fondo con
 * telón rojo, pedestal y subastador. El centro queda despejado porque aquí se pelean los capítulos 8 y 10.
 */
public class AuctionHousePiece extends StructurePiece {

    private static final int HALF_X = 9;
    private static final int HALF_Z = 10;
    private static final int HEIGHT = 7;
    /** Profundidad del escenario, contada desde la pared del fondo. */
    private static final int STAGE = 4;

    public AuctionHousePiece(BlockPos pos) {
        super(ModStructures.AUCTION_HOUSE_PIECE.get(), 0, new BoundingBox(
                pos.getX() - HALF_X, pos.getY() - 1, pos.getZ() - HALF_Z,
                pos.getX() + HALF_X, pos.getY() + HEIGHT + 2, pos.getZ() + HALF_Z));
    }

    public AuctionHousePiece(CompoundTag tag) {
        super(ModStructures.AUCTION_HOUSE_PIECE.get(), tag);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager mgr, ChunkGenerator gen, RandomSource rng,
                            BoundingBox box, ChunkPos chunk, BlockPos blockPos) {
        BoundingBox bb = this.getBoundingBox();
        int x0 = bb.minX(), x1 = bb.maxX(), z0 = bb.minZ(), z1 = bb.maxZ();
        int cx = (x0 + x1) / 2, floorY = bb.minY() + 1;

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean side = x == x0 || x == x1;
                boolean front = z == z0 || z == z1;
                set(level, box, x, floorY - 1, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
                set(level, box, x, floorY, z, Math.abs(x - cx) <= 1 ? Blocks.CRIMSON_PLANKS : Blocks.DARK_OAK_PLANKS);
                for (int y = 1; y <= HEIGHT; y++) {
                    Block block = Blocks.AIR;
                    if (side || front) {
                        boolean pillar = side && front || side && (z - z0) % 4 == 0 || front && Math.abs(x - cx) % 4 == 3;
                        boolean window = side && !pillar && y >= 3 && y <= 5;
                        block = pillar ? Blocks.STRIPPED_DARK_OAK_LOG
                                : window ? Blocks.RED_STAINED_GLASS : Blocks.POLISHED_BLACKSTONE_BRICKS;
                    }
                    set(level, box, x, floorY + y, z, block);
                }
                set(level, box, x, floorY + HEIGHT + 1, z, side || front ? Blocks.CRIMSON_PLANKS : Blocks.DARK_OAK_PLANKS);
            }
        }

        // Entrada doble al norte, con faroles.
        for (int dx = -1; dx <= 1; dx++) {
            for (int y = 1; y <= 3; y++) set(level, box, cx + dx, floorY + y, z0, Blocks.AIR);
        }
        set(level, box, cx, floorY + 4, z0, Blocks.GOLD_BLOCK);

        // Alfombra del pasillo y bancos a los lados, mirando al escenario.
        int stageZ = z1 - STAGE;
        for (int z = z0 + 1; z < stageZ; z++) {
            for (int dx = -1; dx <= 1; dx++) set(level, box, cx + dx, floorY + 1, z, Blocks.RED_CARPET);
        }
        BlockState bench = Blocks.CRIMSON_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        for (int z = z0 + 4; z <= stageZ - 3; z += 3) {
            for (int dx = 6; dx <= HALF_X - 1; dx++) {
                set(level, box, cx + dx, floorY + 1, z, bench);
                set(level, box, cx - dx, floorY + 1, z, bench);
            }
        }

        // Escenario, telón y pedestal con la pieza de la noche.
        for (int x = x0 + 1; x < x1; x++) {
            for (int z = stageZ; z < z1; z++) set(level, box, x, floorY + 1, z, Blocks.POLISHED_BLACKSTONE);
            boolean open = Math.abs(x - cx) <= 4;
            for (int y = open ? HEIGHT : 2; y <= HEIGHT; y++) set(level, box, x, floorY + y, stageZ + 1, Blocks.RED_WOOL);
        }
        set(level, box, cx, floorY + 2, stageZ + 2, Blocks.CHISELED_POLISHED_BLACKSTONE);
        set(level, box, cx, floorY + 3, stageZ + 2, Blocks.CRYING_OBSIDIAN);

        // Lámparas colgadas en dos filas.
        BlockState lamp = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (int z = z0 + 3; z < stageZ; z += 4) {
            for (int dx : new int[]{-4, 4}) {
                set(level, box, cx + dx, floorY + HEIGHT, z, Blocks.CHAIN);
                set(level, box, cx + dx, floorY + HEIGHT - 1, z, lamp);
            }
        }
        set(level, box, cx - 3, floorY + 2, stageZ + 2, Blocks.LANTERN);
        set(level, box, cx + 3, floorY + 2, stageZ + 2, Blocks.LANTERN);

        chest(level, box, rng, new BlockPos(x0 + 1, floorY + 2, z1 - 1));
        auctioneer(level, box, new BlockPos(cx - 2, floorY + 2, stageZ + 2));
    }

    /** Lo que no se ha vendido esta noche, detrás del telón. */
    private void chest(WorldGenLevel level, BoundingBox box, RandomSource rng, BlockPos pos) {
        if (!box.isInside(pos)) return;
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 2);
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return;
        chest.setItem(11, new ItemStack(ModItems.JENNY.get(), 6 + rng.nextInt(10)));
        chest.setItem(13, new ItemStack(ModItems.NEN_GEM.get(), 1 + rng.nextInt(2)));
        if (rng.nextInt(3) == 0) chest.setItem(15, new ItemStack(ModItems.AURA_VIAL.get()));
    }

    private void auctioneer(WorldGenLevel level, BoundingBox box, BlockPos pos) {
        if (!box.isInside(pos)) return;
        WorldNpcEntity npc = ModWorldNpcs.MERCADO_NEGRO.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
        if (npc == null) return;
        npc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180.0F, 0.0F);
        npc.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
        npc.setCustomName(Component.literal("§6Subastador"));
        npc.setPersistenceRequired();
        level.addFreshEntityWithPassengers(npc);
    }

    private static void set(WorldGenLevel level, BoundingBox box, int x, int y, int z, Block block) {
        set(level, box, x, y, z, block.defaultBlockState());
    }

    private static void set(WorldGenLevel level, BoundingBox box, int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        if (box.isInside(pos)) level.setBlock(pos, state, 2);
    }
}
