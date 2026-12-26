package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.entity.ExaminerEntity;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import com.myhunterxh.worldgen.site.BridgePlan;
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
    private static final int FOUNDATION = 26;

    /** Natural que puede haber en medio sin que los cimientos paren: el terreno que se le arrima a un edificio a veces es una cáscara sobre un hueco. */
    private static final int CRUST = 7;

    private final Site site;
    private final Rotation turn;
    /** Solo en el puente: medio cauce, y lo que baja el agua desde la orilla. */
    private final int half, water;
    private final BlockPos center;

    /** @param at el bloque de suelo que queda en el centro: {@code (0, 0, 0)} en el plano. */
    public SitePiece(Site site, BlockPos at, Rotation turn) { this(site, at, turn, 0, 0); }

    public SitePiece(Site site, BlockPos at, Rotation turn, int half, int water) {
        super(ModStructures.SITE_PIECE.get(), 0, box(site, at, turn, half, water));
        this.site = site;
        this.turn = turn;
        this.half = half;
        this.water = water;
        this.center = at.immutable();
    }

    public SitePiece(CompoundTag tag) {
        super(ModStructures.SITE_PIECE.get(), tag);
        Site saved = Site.byId(tag.getString("Site"));
        this.site = saved != null ? saved : Site.EXAM_POST;
        this.turn = Rotation.values()[Math.floorMod(tag.getInt("Turn"), Rotation.values().length)];
        this.half = tag.getInt("Half");
        this.water = tag.getInt("Water");
        this.center = new BlockPos((boundingBox.minX() + boundingBox.maxX()) / 2, boundingBox.minY() + depth(site, half, water), (boundingBox.minZ() + boundingBox.maxZ()) / 2);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Site", site.id);
        tag.putInt("Turn", turn.ordinal());
        if (half <= 0) return;
        tag.putInt("Half", half);
        tag.putInt("Water", water);
    }

    private static int depth(Site site, int half, int water) { return half > 0 ? BridgePlan.depth(water) : site.depth; }

    /** Todos son cuadrados menos el puente, que es largo y estrecho. */
    private static BoundingBox box(Site site, BlockPos at, Rotation turn, int half, int water) {
        int wide = half > 0 ? BridgePlan.SIDE : site.reach, deep = half > 0 ? half + BridgePlan.BANK : site.reach;
        boolean across = turn == Rotation.CLOCKWISE_90 || turn == Rotation.COUNTERCLOCKWISE_90;
        int rx = across ? deep : wide, rz = across ? wide : deep;
        return new BoundingBox(at.getX() - rx, at.getY() - depth(site, half, water), at.getZ() - rz, at.getX() + rx, at.getY() + site.height, at.getZ() + rz);
    }

    public Site site() { return site; }
    public Rotation turn() { return turn; }
    /** Medio cauce si es el puente, y 0 si no. */
    public int half() { return half; }
    public int water() { return water; }
    public SiteDrawing drawing() { return SiteDrawing.of(site, half, water); }

    /** El sitio del mundo que le toca a un punto del plano. */
    public BlockPos at(int x, int y, int z) { return new BlockPos(x, y, z).rotate(turn).offset(center); }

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
    public TerrainAdjustment getTerrainAdjustment() { return site.isLevelled() ? TerrainAdjustment.BEARD_THIN : TerrainAdjustment.NONE; }

    @Override
    public int getGroundLevelDelta() { return 0; }

    // ── El edificio ───────────────────────────────────────────────────────────

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos origin) {
        SiteDrawing plan = drawing();
        Set<BlockPos> soil = new HashSet<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < plan.states.length; i++) {
            int x = plan.at[i * 3], y = plan.at[i * 3 + 1], z = plan.at[i * 3 + 2];
            place(pos, x, y, z);
            if (!box.isInside(pos)) continue;
            BlockPos here = pos.immutable();
            level.setBlock(here, IslandSitePiece.connect(level, here, plan.states[i].rotate(turn)), Block.UPDATE_CLIENTS);
            if (y <= 0 && rests(y, z)) soil.add(here);
        }
        for (SiteDrawing.Chest c : plan.chests) {
            BlockPos here = at(c.x(), c.y(), c.z());
            // El escondido no está hasta que alguien lo encuentra.
            if (!box.isInside(here) || c.loot() == SitePen.Loot.VEILED) continue;
            level.setBlock(here, IslandSitePiece.state("chest[facing=" + c.facing() + "]").rotate(turn), Block.UPDATE_CLIENTS);
            if (level.getBlockEntity(here) instanceof ChestBlockEntity chest) fill(chest, c.loot(), random);
        }
        // Donde hay guarnición, el plano solo dice dónde va cada uno: quién es se decide al acercarse alguien.
        if (!site.isManned()) for (SiteDrawing.Person p : plan.people) {
            BlockPos here = at(p.x(), p.y(), p.z());
            if (!box.isInside(here)) continue;
            String[] any = p.who().split("\\|");
            StructureNpcs.resident(level, here, any[random.nextInt(any.length)], npc -> settle(npc, p.name(), p.yaw()));
        }
        for (BlockPos b : soil) if (!soil.contains(b.below())) foundation(level, b);
    }

    /** Lo mismo que {@link #at}, sin crear nada: se llama una vez por bloque. */
    private void place(BlockPos.MutableBlockPos out, int x, int y, int z) {
        int wx = switch (turn) {
            case CLOCKWISE_90 -> -z;
            case CLOCKWISE_180 -> -x;
            case COUNTERCLOCKWISE_90 -> z;
            default -> x;
        };
        int wz = switch (turn) {
            case CLOCKWISE_90 -> x;
            case CLOCKWISE_180 -> -z;
            case COUNTERCLOCKWISE_90 -> -x;
            default -> z;
        };
        out.set(center.getX() + wx, center.getY() + y, center.getZ() + wz);
    }

    /** ¿Se apoya en el terreno? Del puente, las orillas y el pie de los pilares: los arcos no, o cerrarían el río. */
    private boolean rests(int y, int z) { return half > 0 ? Math.abs(z) > half || y == -BridgePlan.depth(water) : !site.buried; }

    /** Si debajo del suelo del edificio no hay terreno, sigue bajando con lo mismo. */
    private static void foundation(WorldGenLevel level, BlockPos pos) {
        BlockState above = level.getBlockState(pos);
        if (above.isAir()) return;
        BlockState fill = above.is(BlockTags.DIRT) || above.is(Blocks.DIRT_PATH) || above.is(Blocks.FARMLAND) ? Blocks.DIRT.defaultBlockState()
                : above.getBlock() instanceof FallingBlock || above.is(ModBlocks.NEN_ORE.get()) || !above.isCollisionShapeFullBlock(level, pos) ? Blocks.COBBLESTONE.defaultBlockState() : above;
        BlockPos.MutableBlockPos at = pos.mutable();
        int solid = 0;
        for (int i = 0; i < FOUNDATION && solid < CRUST; i++) {
            at.move(0, -1, 0);
            if (at.getY() <= level.getMinBuildHeight()) return;
            BlockState there = level.getBlockState(at);
            if (there.canBeReplaced() || there.is(BlockTags.LEAVES)) {
                level.setBlock(at, fill, Block.UPDATE_CLIENTS);
                solid = 0;
            } else solid++;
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
            case CAMP, VEILED -> { } // los llena quien los guarda, al abrirlos
        }
    }

    private static void put(ChestBlockEntity chest, int slot, Item item, int count) { chest.setItem(slot, new ItemStack(item, count)); }
}
