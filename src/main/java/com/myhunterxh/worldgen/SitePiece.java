package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.entity.ExaminerEntity;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import com.myhunterxh.worldgen.site.Site;
import com.myhunterxh.worldgen.site.SitePen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;

import java.util.HashSet;
import java.util.Set;

/** Levanta el plano de un {@link Site} en el mundo, girado hacia donde toque, trozo a trozo. */
public class SitePiece extends StructurePiece implements PieceBeardifierModifier {

    /** Hasta dónde bajan los cimientos por debajo del edificio si el terreno se acaba. */
    private static final int FOUNDATION = 14;

    private final Site site;
    private final Rotation turn;

    /** @param at el bloque de suelo que queda en el centro: {@code (0, 0, 0)} en el plano. */
    public SitePiece(Site site, BlockPos at, Rotation turn) {
        super(ModStructures.SITE_PIECE.get(), 0, new BoundingBox(at.getX() - site.reach, at.getY() - site.depth, at.getZ() - site.reach,
                at.getX() + site.reach, at.getY() + site.height, at.getZ() + site.reach));
        this.site = site;
        this.turn = turn;
    }

    public SitePiece(CompoundTag tag) {
        super(ModStructures.SITE_PIECE.get(), tag);
        Site saved = Site.byId(tag.getString("Site"));
        this.site = saved != null ? saved : Site.EXAM_POST;
        this.turn = Rotation.values()[Math.floorMod(tag.getInt("Turn"), Rotation.values().length)];
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Site", site.id);
        tag.putInt("Turn", turn.ordinal());
    }

    public Site site() { return site; }

    /** El sitio del mundo que le toca a un punto del plano. */
    public BlockPos at(int x, int y, int z) {
        return new BlockPos(x, y, z).rotate(turn).offset(boundingBox.minX() + site.reach, boundingBox.minY() + site.depth, boundingBox.minZ() + site.reach);
    }

    /** La sala donde pasa la historia, con sus paredes, o null si no tiene. */
    public BoundingBox hall() {
        int[] h = site.hall;
        return h == null ? null : BoundingBox.fromCorners(at(h[0], h[1], h[2]), at(h[3], h[4], h[5]));
    }

    // ── El terreno ────────────────────────────────────────────────────────────
    // Se rellena hasta el suelo del edificio y se despeja por encima. La caja de la pieza no vale: en los que tienen sótano, el suelo no es su base.

    @Override
    public BoundingBox getBeardifierBox() {
        BlockPos center = at(0, 1, 0);
        int r = site.reach - 1;
        return new BoundingBox(center.getX() - r, center.getY(), center.getZ() - r, center.getX() + r, center.getY() + site.height, center.getZ() + r);
    }

    @Override
    public TerrainAdjustment getTerrainAdjustment() { return site.buried ? TerrainAdjustment.NONE : TerrainAdjustment.BEARD_THIN; }

    @Override
    public int getGroundLevelDelta() { return 0; }

    // ── El edificio ───────────────────────────────────────────────────────────

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos origin) {
        Set<BlockPos> soil = new HashSet<>();
        site.draw(new SitePen(new SitePen.Canvas() {
            @Override
            public void set(int x, int y, int z, String block) {
                BlockPos pos = at(x, y, z);
                if (!box.isInside(pos)) return;
                BlockState state = IslandSitePiece.state(block).rotate(turn);
                level.setBlock(pos, IslandSitePiece.connect(level, pos, state), Block.UPDATE_CLIENTS);
                if (y <= 0 && !site.buried) soil.add(pos);
            }

            @Override
            public void npc(int x, int y, int z, String entity, String name, int yaw) {
                BlockPos pos = at(x, y, z);
                if (!box.isInside(pos)) return;
                String[] any = entity.split("\\|");
                StructureNpcs.resident(level, pos, any[random.nextInt(any.length)], npc -> settle(npc, name, yaw));
            }

            @Override
            public void chest(int x, int y, int z, String facing, SitePen.Loot loot) {
                BlockPos pos = at(x, y, z);
                if (!box.isInside(pos)) return;
                level.setBlock(pos, IslandSitePiece.state("chest[facing=" + facing + "]").rotate(turn), Block.UPDATE_CLIENTS);
                if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) fill(chest, loot, random);
            }
        }));
        for (BlockPos pos : soil) if (!soil.contains(pos.below())) foundation(level, pos);
    }

    /** Si debajo del suelo del edificio no hay terreno, sigue bajando con lo mismo. */
    private static void foundation(WorldGenLevel level, BlockPos pos) {
        BlockState above = level.getBlockState(pos);
        if (above.isAir()) return;
        BlockState fill = above.is(BlockTags.DIRT) || above.is(Blocks.DIRT_PATH) || above.is(Blocks.FARMLAND) ? Blocks.DIRT.defaultBlockState()
                : above.getBlock() instanceof FallingBlock || above.is(ModBlocks.NEN_ORE.get()) || !above.isCollisionShapeFullBlock(level, pos) ? Blocks.COBBLESTONE.defaultBlockState() : above;
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int i = 0; i < FOUNDATION; i++) {
            at.move(0, -1, 0);
            BlockState there = level.getBlockState(at);
            if (at.getY() <= level.getMinBuildHeight() || !there.canBeReplaced() && !there.is(BlockTags.LEAVES)) return;
            level.setBlock(at, fill, Block.UPDATE_CLIENTS);
        }
    }

    private void settle(Mob npc, String name, int yaw) {
        float to = yaw + 90.0F * turn.ordinal();
        npc.setYRot(to);
        npc.setYBodyRot(to);
        npc.setYHeadRot(to);
        if (!name.isEmpty()) npc.setCustomName(Component.literal("§6" + name));
        // Quien da el examen no se mueve de su mesa: sin él no se puede empezar.
        if (npc instanceof ExaminerEntity) npc.setNoAi(true);
    }

    private static void fill(ChestBlockEntity chest, SitePen.Loot loot, RandomSource random) {
        switch (loot) {
            case SUPPLIES -> {
                put(chest, 10, Items.BREAD, 3 + random.nextInt(4));
                put(chest, 12, Items.TORCH, 6 + random.nextInt(7));
                put(chest, 14, Items.ARROW, 8 + random.nextInt(9));
                put(chest, 16, ModItems.JENNY.get(), 2 + random.nextInt(4));
            }
            case LAIR -> {
                put(chest, 11, ModItems.JENNY.get(), 4 + random.nextInt(6));
                put(chest, 13, Items.GOLD_INGOT, 1 + random.nextInt(3));
                if (random.nextInt(3) == 0) put(chest, 15, ModItems.NEN_GEM.get(), 1);
            }
            case WORKSHOP -> {
                put(chest, 13, ModItems.JENNY.get(), 8 + random.nextInt(12));
                if (random.nextBoolean()) put(chest, 11, ModItems.NEN_GEM.get(), 1 + random.nextInt(3));
            }
            case AUCTION -> {
                put(chest, 11, ModItems.JENNY.get(), 6 + random.nextInt(10));
                put(chest, 13, ModItems.NEN_GEM.get(), 1 + random.nextInt(2));
                if (random.nextInt(3) == 0) put(chest, 15, ModItems.AURA_VIAL.get(), 1);
            }
            case BARRACKS -> {
                put(chest, 10, Items.IRON_INGOT, 3 + random.nextInt(5));
                put(chest, 12, Items.ARROW, 12 + random.nextInt(13));
                put(chest, 14, Items.COOKED_BEEF, 3 + random.nextInt(4));
                put(chest, 16, ModItems.JENNY.get(), 4 + random.nextInt(6));
            }
            case DEPOSIT -> {
                put(chest, 13, ModItems.RAW_NEN_CRYSTAL.get(), 4 + random.nextInt(6));
                if (random.nextBoolean()) put(chest, 11, ModItems.NEN_GEM.get(), 1 + random.nextInt(2));
            }
            case CAMP, VEILED -> { } // los llena quien monta el campamento
        }
    }

    private static void put(ChestBlockEntity chest, int slot, Item item, int count) { chest.setItem(slot, new ItemStack(item, count)); }
}
