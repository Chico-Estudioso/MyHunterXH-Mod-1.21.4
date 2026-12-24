package com.myhunterxh.worldgen.continent;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.dimension.continent.Brush;
import com.myhunterxh.dimension.continent.CampPlan;
import com.myhunterxh.dimension.continent.ContinentPlan;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Landmark;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Levanta un lugar o un resto del Continente, chunk a chunk. */
public class ContinentPiece extends StructurePiece {

    /** Un lugar con nombre, o null si es un resto. */
    private final ContinentSite site;
    private final Landmark mark;
    private final int x, y, z;

    private ContinentPiece(ContinentSite site, Landmark mark) {
        super(ModStructures.CONTINENT_PIECE.get(), 0, bounds(site, mark));
        this.site = site;
        this.mark = mark;
        this.x = site != null ? site.x : mark.x;
        this.y = site != null ? site.floor : mark.floor;
        this.z = site != null ? site.z : mark.z;
    }

    static ContinentPiece of(ContinentSite site) { return new ContinentPiece(site, null); }

    static ContinentPiece of(Landmark mark) { return new ContinentPiece(null, mark); }

    private static BoundingBox bounds(ContinentSite site, Landmark mark) {
        return site != null ? box(site.x, site.floor, site.z, site.kind.reach, ContinentSite.DEPTH, site.kind.height)
                : box(mark.x, mark.floor, mark.z, Landmark.REACH, Landmark.DEPTH, Landmark.HEIGHT);
    }

    private static BoundingBox box(int x, int y, int z, int reach, int down, int up) {
        return new BoundingBox(x - reach, y - down, z - reach, x + reach, y + up, z + reach);
    }

    public ContinentPiece(CompoundTag tag) {
        super(ModStructures.CONTINENT_PIECE.get(), tag);
        this.site = ContinentSite.byId(tag.getString("Site"));
        this.x = tag.getInt("X");
        this.y = tag.getInt("Y");
        this.z = tag.getInt("Z");
        // Los restos no se vuelven a buscar en el mapa: si una versión nueva los cambia de sitio, este se termina igual.
        this.mark = site != null ? null : Landmark.of(Realm.byId(tag.getString("Realm")), tag.getInt("Variant"), tag.getInt("Seed"), x, z, y);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("X", x);
        tag.putInt("Y", y);
        tag.putInt("Z", z);
        if (site != null) {
            tag.putString("Site", site.id);
        } else {
            tag.putString("Realm", mark.realm.id);
            tag.putInt("Variant", mark.variant);
            tag.putInt("Seed", mark.seed);
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos origin) {
        BoundingBox mine = getBoundingBox();
        int minX = Math.max(box.minX(), mine.minX()) - x, maxX = Math.min(box.maxX(), mine.maxX()) - x;
        int minZ = Math.max(box.minZ(), mine.minZ()) - z, maxZ = Math.min(box.maxZ(), mine.maxZ()) - z;
        if (minX > maxX || minZ > maxZ) return;
        Realm realm = site != null ? site.realm : mark.realm;
        // Lo que se vacía por debajo del nivel del mar, junto al mar, se llena de agua.
        boolean sea = realm == Realm.MAR || realm == Realm.CONFIN || realm == Realm.MAR_COLGANTE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Brush brush = ContinentPlan.brush(x, y, z, (bx, by, bz, id) -> {
            pos.set(x + bx, y + by, z + bz);
            if (!box.isInside(pos) || level.isOutsideBuildHeight(pos)) return;
            BlockState state = IslandSitePiece.state(id);
            if (sea && state.isAir() && pos.getY() < ContinentShape.SEA) state = Blocks.WATER.defaultBlockState();
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }, minX, maxX, minZ, maxZ);
        CampPlan.Places places = new CampPlan.Places() {
            @Override
            public void chest(int bx, int by, int bz, String facing) {
                BlockPos at = new BlockPos(x + bx, y + by, z + bz);
                if (!box.isInside(at)) return;
                level.setBlock(at, IslandSitePiece.state("chest[facing=" + facing + "]"), Block.UPDATE_CLIENTS);
                if (level.getBlockEntity(at) instanceof ChestBlockEntity chest) fill(chest, realm, random);
            }

            @Override
            public void log(int bx, int by, int bz) {
                BlockPos at = new BlockPos(x + bx, y + by, z + bz);
                if (box.isInside(at)) level.setBlock(at, Blocks.LECTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        };
        if (site != null) ContinentPlan.draw(site, brush, places);
        else mark.draw(brush, places);
    }

    /** Lo que quedó de la primera expedición: cuanto más lejos cayeron, más llevaban encima. */
    private static void fill(ChestBlockEntity chest, Realm realm, RandomSource random) {
        int far = Math.max(1, realm.order());
        put(chest, 4, ModItems.JENNY.get(), 12 + 6 * far + random.nextInt(10));
        put(chest, 10, ModItems.AURA_VIAL.get(), 1 + random.nextInt(3));
        put(chest, 12, ModItems.NEN_GEM.get(), 2 + random.nextInt(2 + far));
        if (random.nextInt(2) == 0) put(chest, 14, ModItems.STAR_FRAGMENT.get(), 1);
        if (random.nextInt(8) < far) put(chest, 16, ModItems.REFINED_NEN_CRYSTAL.get(), 1);
        if (random.nextInt(3) == 0) put(chest, 22, net.minecraft.world.item.Items.PAPER, 2 + random.nextInt(4));
    }

    private static void put(ChestBlockEntity chest, int slot, Item item, int count) {
        chest.setItem(slot, new ItemStack(item, count));
    }
}
