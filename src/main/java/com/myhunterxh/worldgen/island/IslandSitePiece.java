package com.myhunterxh.worldgen.island;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.island.IslandFolk;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.SitePlan;
import com.myhunterxh.worldgen.StructureNpcs;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Levanta un {@link SitePlan} en el mundo, chunk a chunk. */
public class IslandSitePiece extends StructurePiece {

    private static final Map<String, BlockState> STATES = new ConcurrentHashMap<>();

    private final IslandSite site;

    public IslandSitePiece(IslandSite site) {
        super(ModStructures.ISLAND_SITE_PIECE.get(), 0, new BoundingBox(
                site.x - SitePlan.reach(site), site.floor - SitePlan.DEPTH, site.z - SitePlan.reach(site),
                site.x + SitePlan.reach(site), site.floor + SitePlan.height(site), site.z + SitePlan.reach(site)));
        this.site = site;
    }

    public IslandSitePiece(CompoundTag tag) {
        super(ModStructures.ISLAND_SITE_PIECE.get(), tag);
        IslandSite saved = IslandSite.byId(tag.getString("Site"));
        this.site = saved != null ? saved : IslandSite.SANTUARIO;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Site", site.id);
    }

    /** Lee un bloque escrito como en {@code /setblock}. Falla si no existe: es un error del plano. */
    public static BlockState state(String text) {
        return STATES.computeIfAbsent(text, key -> {
            try {
                return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), key, false).blockState();
            } catch (CommandSyntaxException e) {
                throw new IllegalArgumentException("Bloque desconocido en un plano de la isla: " + key, e);
            }
        });
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos origin) {
        SitePlan.draw(site, new SitePlan.Canvas() {
            @Override
            public void set(int x, int y, int z, String block) {
                BlockPos pos = at(x, y, z);
                if (box.isInside(pos)) level.setBlock(pos, connect(level, pos, state(block)), Block.UPDATE_CLIENTS);
            }

            @Override
            public void npc(int x, int y, int z, String entity, String role, String name, int yaw) {
                BlockPos pos = at(x, y, z);
                if (box.isInside(pos)) StructureNpcs.resident(level, pos, entity, npc -> IslandFolk.settle(npc, role, name, yaw));
            }

            @Override
            public void chest(int x, int y, int z, String facing) {
                BlockPos pos = at(x, y, z);
                if (!box.isInside(pos)) return;
                level.setBlock(pos, state("chest[facing=" + facing + "]"), Block.UPDATE_CLIENTS);
                if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return;
                chest.setItem(10, new ItemStack(ModItems.JENNY.get(), 8 + random.nextInt(9)));
                chest.setItem(12, new ItemStack(ModItems.AURA_VIAL.get(), 1 + random.nextInt(2)));
                chest.setItem(14, new ItemStack(ModItems.NEN_GEM.get(), 1 + random.nextInt(3)));
                if (random.nextInt(3) == 0) chest.setItem(16, new ItemStack(ModItems.STAR_FRAGMENT.get()));
            }
        });
    }

    private BlockPos at(int x, int y, int z) {
        return new BlockPos(site.x + x, site.floor + y, site.z + z);
    }

    /** Vallas, muros y cristales se unen a sus vecinos cuando el chunk termina de generarse. */
    private static BlockState connect(WorldGenLevel level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof net.minecraft.world.level.block.CrossCollisionBlock
                || block instanceof net.minecraft.world.level.block.WallBlock
                || block instanceof net.minecraft.world.level.block.StairBlock) {
            level.getChunk(pos).markPosForPostprocessing(pos);
        }
        return state;
    }
}
