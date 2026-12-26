package com.myhunterxh.company;

import com.myhunterxh.common.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

import static net.minecraft.core.Direction.EAST;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.WEST;

/** Los planos de los edificios. Cada nivel añade cosas al anterior sin moverlo de sitio. */
public final class Plans {

    private static final Map<BuildingKind, Plan[]> MADE = new HashMap<>();

    private Plans() {}

    public static synchronized Plan of(BuildingKind kind, int level) {
        Plan[] all = MADE.computeIfAbsent(kind, k -> new Plan[BuildingKind.LEVELS]);
        if (all[level - 1] == null) all[level - 1] = draw(kind, level);
        return all[level - 1];
    }

    /** Alto máximo de cada uno, contando todos sus niveles. */
    public static int height(BuildingKind kind) {
        return switch (kind) {
            case SEDE -> 20;
            case DOJO -> 15;
            case EMBARCADERO -> 18;
            case PABELLON -> 14;
            case CASA -> 14;
            case FRAGUA -> 11;
            case HUERTO -> 7;
            default -> 10;
        };
    }

    private static Plan draw(BuildingKind kind, int level) {
        Plan p = new Plan(kind.width, height(kind), kind.depth);
        switch (kind) {
            case SEDE -> seat(p, level);
            case CASA -> house(p, level);
            case HUERTO -> farm(p, level);
            case ASERRADERO -> sawmill(p, level);
            case MINA -> mine(p, level);
            case MERCADO -> market(p, level);
            case DOJO -> dojo(p, level);
            case FRAGUA -> forge(p, level);
            case ENFERMERIA -> infirmary(p, level);
            case EMBARCADERO -> pier(p, level);
            case PABELLON -> lodge(p, level);
        }
        return p;
    }

    private static BlockState lying(Block log, Direction.Axis axis) { return log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis); }

    private static void path(Plan p, int x0, int z0, int x1, int z1) { p.fill(x0, 0, z0, x1, 0, z1, Blocks.POLISHED_ANDESITE); }

    // ── Sede ──────────────────────────────────────────────────────────────────

    /** Un salón con el tablón dentro; después, un segundo piso y la torre de la campana. */
    private static void seat(Plan p, int level) {
        path(p, 6, 0, 8, 2);
        p.hall(2, 3, 12, 11, 0, 4).door(6, 8, 0, 3);
        p.hip(1, 2, 13, 12, 6);
        for (int x = 5; x <= 9; x += 4) p.fill(x, 1, 1, x, 3, 1, Blocks.DARK_OAK_FENCE).lamp(x, 4, 1);
        p.core(7, 1, 9, ModBlocks.MISSION_BOARD.get());
        for (int x = 5; x <= 9; x++) p.set(x, 1, 6, x == 5 || x == 9 ? Blocks.BOOKSHELF : Blocks.DARK_OAK_SLAB);
        p.fill(6, 1, 4, 8, 1, 5, Blocks.PURPLE_CARPET);
        for (int x = 4; x <= 10; x += 6) p.set(x, 1, 10, Blocks.BARREL).set(x, 1, 9, Blocks.CHEST).hang(x, 4, 6);
        p.set(3, 1, 4, Blocks.POTTED_AZALEA).set(11, 1, 4, Blocks.POTTED_AZALEA);
        p.station(5, 1, 8, SOUTH).station(9, 1, 8, SOUTH).station(7, 1, 7, SOUTH);
        p.rests.add(new Plan.Spot(4, 1, 7, EAST));
        p.rests.add(new Plan.Spot(10, 1, 7, WEST));
        p.flag(7, 4, 2, NORTH).flag(3, 3, 2, NORTH).flag(11, 3, 2, NORTH).flag(7, 3, 10, NORTH);
        if (level < 2) return;
        // El segundo piso asoma por el tejado.
        p.hall(4, 5, 10, 9, 6, 3).hip(3, 4, 11, 10, 11).hang(7, 9, 7);
        p.set(2, 1, 1, Blocks.FLOWERING_AZALEA).set(12, 1, 1, Blocks.FLOWERING_AZALEA);
        if (level < 3) return;
        p.fill(6, 14, 6, 8, 14, 8, Blocks.DEEPSLATE_TILES);
        for (int x = 6; x <= 8; x += 2) for (int z = 6; z <= 8; z += 2) p.fill(x, 15, z, x, 16, z, Blocks.DARK_OAK_FENCE);
        p.hip(5, 5, 9, 9, 17).fill(6, 17, 6, 8, 17, 8, Blocks.DEEPSLATE_TILES);
        p.set(7, 15, 7, ModBlocks.AURA_LANTERN.get());
        for (int z = 0; z <= 12; z += 12) for (int x = 0; x <= 14; x += 14) p.fill(x, 1, z, x, 2, z, Blocks.POLISHED_DEEPSLATE_WALL).lamp(x, 3, z);
    }

    // ── Casa ──────────────────────────────────────────────────────────────────

    private static void house(Plan p, int level) {
        path(p, 4, 0, 4, 1);
        p.hall(1, 2, 7, 8, 0, 3).door(4, 4, 0, 2);
        p.hip(0, 1, 8, 8, 5);
        p.bed(2, 1, 6, SOUTH, Blocks.PURPLE_BED, 2, 5).bed(6, 1, 6, SOUTH, Blocks.WHITE_BED, 6, 5).hang(4, 3, 5);
        p.core(4, 1, 7, Blocks.CRAFTING_TABLE).set(2, 1, 3, Blocks.BARREL).flag(6, 3, 1, NORTH).flag(4, 3, 7, NORTH);
        p.set(2, 1, 1, Blocks.AZALEA).set(6, 1, 1, Blocks.AZALEA);
        if (level < 2) return;
        p.bed(3, 1, 4, EAST, Blocks.RED_BED, 3, 5);
        p.fill(3, 1, 0, 3, 2, 0, Blocks.DARK_OAK_FENCE).lamp(3, 3, 0).set(1, 1, 1, Blocks.FLOWERING_AZALEA).set(7, 1, 1, Blocks.FLOWERING_AZALEA);
        p.set(6, 1, 3, Blocks.BOOKSHELF);
        if (level < 3) return;
        p.hall(2, 3, 6, 7, 5, 3).hip(1, 2, 7, 8, 10);
        p.bed(5, 6, 5, SOUTH, Blocks.BLUE_BED, 4, 5).hang(4, 8, 5);
        // Lo de arriba no tiene escalera: por la noche, quien duerme ahí se queda abajo con los demás.
        p.rests.set(3, new Plan.Spot(5, 1, 5, NORTH));
    }

    // ── Huerto ────────────────────────────────────────────────────────────────

    private static void farm(Plan p, int level) {
        for (int x = 0; x <= 12; x++) for (int z = 0; z <= 10; z++) {
            if (x == 0 || x == 12 || z == 0 || z == 10) p.set(x, 1, z, x == 6 && z == 0 ? Blocks.AIR : Blocks.SPRUCE_FENCE);
        }
        path(p, 6, 0, 6, 9);
        BlockState wet = Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE);
        Block[] crops = {Blocks.WHEAT, Blocks.CARROTS, Blocks.WHEAT, Blocks.POTATOES};
        for (int side = 0; side < (level >= 2 ? 2 : 1); side++) {
            int x0 = side == 0 ? 1 : 7;
            for (int z = 1; z <= 6; z++) {
                p.set(x0 + 2, 0, z, Blocks.WATER);
                for (int x = x0; x < x0 + 5; x++) {
                    if (x == x0 + 2) continue;
                    p.set(x, 0, z, wet).set(x, 1, z, ripe(crops[(z / 2 + side) % crops.length]));
                }
            }
        }
        // El cobertizo del fondo.
        for (int x = 1; x <= 5; x += 4) p.fill(x, 1, 7, x, 3, 7, Blocks.STRIPPED_DARK_OAK_LOG).fill(x, 1, 9, x, 3, 9, Blocks.STRIPPED_DARK_OAK_LOG);
        p.fill(0, 4, 6, 6, 4, 10, Blocks.DEEPSLATE_TILE_SLAB).hang(3, 3, 8);
        p.core(3, 1, 9, Blocks.COMPOSTER).set(2, 1, 9, Blocks.HAY_BLOCK).set(4, 1, 9, Blocks.HAY_BLOCK).set(2, 2, 9, Blocks.HAY_BLOCK);
        p.station(6, 1, 3, WEST).station(6, 1, 5, EAST).station(3, 1, 8, SOUTH).flag(1, 3, 6, NORTH).flag(5, 3, 6, NORTH);
        if (level < 3) return;
        // Colmenas y frutales al otro lado.
        for (int x = 8; x <= 10; x += 2) p.set(x, 1, 9, Blocks.BEE_NEST).set(x, 2, 9, Blocks.FLOWERING_AZALEA_LEAVES);
        p.fill(7, 1, 8, 7, 3, 8, Blocks.OAK_LOG).fill(11, 1, 8, 11, 3, 8, Blocks.CHERRY_LOG);
        p.fill(6, 4, 7, 8, 5, 9, Blocks.FLOWERING_AZALEA_LEAVES).fill(10, 4, 7, 12, 5, 9, Blocks.CHERRY_LEAVES);
    }

    private static BlockState ripe(Block crop) { return crop.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE); }

    // ── Aserradero ────────────────────────────────────────────────────────────

    private static void sawmill(Plan p, int level) {
        p.fill(1, 0, 3, 9, 0, 7, Blocks.SPRUCE_PLANKS);
        for (int x = 1; x <= 9; x += 4) for (int z = 3; z <= 7; z += 4) p.fill(x, 1, z, x, 3, z, Blocks.STRIPPED_DARK_OAK_LOG);
        p.fill(1, 4, 3, 9, 4, 7, Blocks.SPRUCE_PLANKS).hip(0, 2, 10, 8, 5).hang(3, 3, 5).hang(7, 3, 5);
        p.core(5, 1, 5, Blocks.STONECUTTER);
        for (int x = 2; x <= 4; x++) p.set(x, 1, 6, lying(Blocks.OAK_LOG, Direction.Axis.X));
        p.set(2, 2, 6, lying(Blocks.OAK_LOG, Direction.Axis.X)).set(3, 2, 6, lying(Blocks.OAK_LOG, Direction.Axis.X));
        path(p, 5, 0, 5, 2);
        p.station(5, 1, 4, SOUTH).station(7, 1, 5, EAST).station(3, 1, 4, SOUTH).flag(1, 3, 2, NORTH).flag(9, 3, 2, NORTH);
        if (level < 2) return;
        p.fill(8, 1, 4, 8, 2, 6, Blocks.OAK_PLANKS).set(8, 3, 5, Blocks.OAK_SLAB).set(6, 1, 6, Blocks.BARREL);
        for (int z = 0; z <= 1; z++) p.set(0, 1, z, lying(Blocks.OAK_LOG, Direction.Axis.Z)).set(1, 1, z, lying(Blocks.OAK_LOG, Direction.Axis.Z));
        if (level < 3) return;
        for (int z = 0; z <= 1; z++) {
            p.set(9, 1, z, lying(Blocks.SPRUCE_LOG, Direction.Axis.Z)).set(10, 1, z, lying(Blocks.SPRUCE_LOG, Direction.Axis.Z));
            p.set(0, 2, z, lying(Blocks.OAK_LOG, Direction.Axis.Z)).set(10, 2, z, lying(Blocks.SPRUCE_LOG, Direction.Axis.Z));
        }
        p.fill(3, 1, 1, 3, 4, 1, Blocks.STRIPPED_DARK_OAK_LOG);
        for (int x = 3; x <= 7; x++) p.set(x, 5, 1, lying(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X));
        p.set(7, 4, 1, Blocks.CHAIN).set(7, 3, 1, lying(Blocks.OAK_LOG, Direction.Axis.X)).set(3, 6, 1, Blocks.LANTERN);
    }

    // ── Mina ──────────────────────────────────────────────────────────────────

    /** Un cerro de piedra con la boca de la galería y sus vetas a la vista. */
    private static void mine(Plan p, int level) {
        double wide = 3.6 + level * 0.6, tall = 3.5 + level * 1.2;
        for (int x = 0; x <= 10; x++) for (int z = 3; z <= 10; z++) for (int y = 0; y <= 8; y++) {
            double dx = (x - 5) / wide, dz = (z - 7.5) / 3.6, dy = y / tall;
            if (dx * dx + dz * dz + dy * dy > 1) continue;
            int vein = Math.floorMod(x * 31 + y * 17 + z * 13, 23);
            p.set(x, y, z, vein == 3 ? Blocks.COAL_ORE : vein == 9 && level >= 2 ? Blocks.COPPER_ORE : vein == 15 && level >= 3 ? Blocks.AMETHYST_BLOCK
                    : vein % 5 == 1 ? Blocks.ANDESITE : vein % 7 == 2 ? Blocks.COBBLESTONE : Blocks.STONE);
        }
        p.fill(4, 1, 3, 6, 3, 8, Blocks.AIR).fill(4, 0, 0, 6, 0, 8, Blocks.GRAVEL);
        for (int z = 4; z <= 8; z += 2) {
            p.fill(4, 1, z, 4, 2, z, Blocks.DARK_OAK_FENCE).fill(6, 1, z, 6, 2, z, Blocks.DARK_OAK_FENCE);
            for (int x = 4; x <= 6; x++) p.set(x, 3, z, lying(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X));
        }
        for (int z = 1; z <= 8; z++) p.set(5, 1, z, Blocks.RAIL);
        p.hang(5, 2, 4);
        p.set(5, 1, 4, Blocks.RAIL);
        p.core(2, 1, 2, Blocks.GRINDSTONE).set(8, 1, 2, Blocks.BARREL).fill(3, 1, 1, 3, 2, 1, Blocks.DARK_OAK_FENCE).lamp(3, 3, 1);
        p.station(4, 1, 3, SOUTH).station(6, 1, 3, SOUTH).station(2, 1, 3, NORTH).flag(5, 3, 3, NORTH);
        if (level < 2) return;
        p.fill(8, 1, 0, 9, 1, 1, Blocks.COBBLESTONE).set(9, 2, 1, Blocks.COBBLESTONE_SLAB).set(9, 1, 2, Blocks.COBBLED_DEEPSLATE);
        if (level < 3) return;
        p.fill(0, 1, 0, 0, 3, 0, Blocks.STRIPPED_DARK_OAK_LOG).fill(2, 1, 0, 2, 3, 0, Blocks.STRIPPED_DARK_OAK_LOG).fill(0, 4, 0, 2, 4, 1, Blocks.DEEPSLATE_TILE_SLAB);
        p.set(1, 1, 0, Blocks.BLAST_FURNACE).hang(1, 3, 0);
    }

    // ── Mercado ───────────────────────────────────────────────────────────────

    private static void market(Plan p, int level) {
        p.fill(0, 0, 0, 12, 0, 8, Blocks.POLISHED_ANDESITE);
        stall(p, 1, Blocks.PURPLE_WOOL, Blocks.WHITE_WOOL);
        p.core(3, 1, 7, Blocks.CARTOGRAPHY_TABLE);
        p.station(3, 1, 6, NORTH).flag(1, 2, 3, NORTH);
        if (level >= 2) {
            stall(p, 7, Blocks.RED_WOOL, Blocks.WHITE_WOOL);
            p.station(9, 1, 6, NORTH).flag(11, 2, 3, NORTH);
        }
        if (level >= 3) {
            p.fill(6, 1, 2, 6, 3, 2, Blocks.POLISHED_DEEPSLATE_WALL).lamp(6, 4, 2);
            for (int x = 1; x <= 11; x += 10) p.set(x, 1, 1, Blocks.BARREL).set(x, 1, 2, Blocks.PUMPKIN).set(x, 2, 1, Blocks.POTTED_AZALEA);
            p.station(6, 1, 4, NORTH);
        }
    }

    private static void stall(Plan p, int x0, Block one, Block two) {
        for (int x = x0; x <= x0 + 4; x += 4) for (int z = 4; z <= 8; z += 4) p.fill(x, 1, z, x, 3, z, Blocks.STRIPPED_DARK_OAK_LOG);
        for (int x = x0; x <= x0 + 4; x++) {
            Block wool = (x - x0) % 2 == 0 ? one : two;
            p.fill(x, 4, 4, x, 4, 8, wool).set(x, 3, 3, wool);
        }
        for (int x = x0 + 1; x <= x0 + 3; x++) p.set(x, 1, 4, Plan.topSlab(Blocks.DARK_OAK_SLAB));
        p.set(x0 + 1, 2, 4, Blocks.POTTED_CORNFLOWER).set(x0 + 3, 2, 4, Blocks.CAKE);
        p.set(x0 + 1, 1, 7, Blocks.BARREL).set(x0 + 3, 1, 7, Blocks.BARREL).hang(x0 + 2, 3, 6);
    }

    // ── Dojo ──────────────────────────────────────────────────────────────────

    /** La sala al fondo, abierta al patio donde se entrena. */
    private static void dojo(Plan p, int level) {
        p.fill(1, 0, 1, 15, 0, 9, Blocks.SMOOTH_SANDSTONE).fill(0, 0, 0, 16, 0, 0, Blocks.POLISHED_ANDESITE);
        for (int x = 0; x <= 16; x += 16) p.fill(x, 0, 0, x, 0, 9, Blocks.POLISHED_ANDESITE);
        p.hall(1, 10, 15, 16, 0, 4).door(6, 10, 0, 10);
        p.fill(6, 3, 10, 10, 3, 10, Blocks.AIR).hip(0, 9, 16, 16, 6);
        p.fill(3, 0, 12, 13, 0, 14, Blocks.BAMBOO_PLANKS).hang(5, 4, 13).hang(11, 4, 13);
        p.core(8, 1, 15, ModBlocks.TRAINING_DUMMY.get()).set(5, 1, 15, Blocks.LOOM).set(11, 1, 15, Blocks.BOOKSHELF);
        p.set(2, 1, 2, ModBlocks.TRAINING_DUMMY.get()).set(14, 1, 2, ModBlocks.TRAINING_DUMMY.get());
        for (int x = 0; x <= 16; x += 16) p.fill(x, 1, 0, x, 2, 0, Blocks.POLISHED_DEEPSLATE_WALL).lamp(x, 3, 0);
        // Primero los instructores, de cara a la clase; después, los alumnos en filas.
        p.station(8, 1, 8, NORTH).station(5, 1, 8, NORTH).station(11, 1, 8, NORTH);
        for (int[] at : new int[][] {{6, 5}, {10, 5}, {8, 4}, {4, 4}, {12, 4}}) p.station(at[0], 1, at[1], SOUTH);
        p.flag(4, 4, 9, NORTH).flag(12, 4, 9, NORTH).flag(8, 3, 15, NORTH);
        if (level < 2) return;
        p.set(2, 1, 6, ModBlocks.TRAINING_DUMMY.get()).set(14, 1, 6, ModBlocks.TRAINING_DUMMY.get());
        for (int x = 0; x <= 16; x += 16) p.set(x, 0, 5, Blocks.MOSS_BLOCK).set(x, 1, 5, Blocks.FLOWERING_AZALEA);
        p.set(3, 1, 15, Blocks.TARGET).set(13, 1, 15, Blocks.TARGET);
        if (level < 3) return;
        p.hall(4, 11, 12, 15, 6, 3).hip(3, 10, 13, 16, 11).hang(8, 9, 13);
        for (int x = 6; x <= 10; x += 4) p.fill(x, 1, 0, x, 4, 0, Blocks.RED_TERRACOTTA);
        p.fill(5, 5, 0, 11, 5, 0, Blocks.RED_TERRACOTTA).set(4, 5, 0, Blocks.DEEPSLATE_TILE_SLAB).set(12, 5, 0, Blocks.DEEPSLATE_TILE_SLAB);
    }

    // ── Fragua ────────────────────────────────────────────────────────────────

    private static void forge(Plan p, int level) {
        p.fill(1, 0, 2, 7, 0, 8, Blocks.POLISHED_DEEPSLATE);
        for (int x = 1; x <= 7; x++) for (int z = 2; z <= 8; z++) {
            if (x != 1 && x != 7 && z != 8) continue;
            boolean post = (x == 1 || x == 7) && (z == 2 || z == 5 || z == 8);
            p.fill(x, 1, z, x, 4, z, post ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.STONE_BRICKS);
        }
        p.fill(1, 5, 2, 7, 5, 8, Blocks.SPRUCE_PLANKS).hip(0, 1, 8, 8, 6);
        path(p, 3, 0, 5, 1);
        p.core(4, 1, 5, Blocks.SMITHING_TABLE).set(3, 1, 7, Blocks.BLAST_FURNACE.defaultBlockState()).set(5, 1, 7, Blocks.LAVA_CAULDRON);
        p.set(2, 1, 5, Blocks.ANVIL).set(6, 1, 7, Blocks.BARREL).hang(4, 4, 4);
        p.station(4, 1, 4, SOUTH).station(2, 1, 4, SOUTH).flag(1, 4, 1, NORTH).flag(7, 4, 1, NORTH).flag(4, 3, 7, NORTH);
        if (level < 2) return;
        p.fill(4, 5, 7, 4, 9, 7, Blocks.BRICKS).set(4, 10, 7, Blocks.CAMPFIRE).set(2, 1, 7, Blocks.FURNACE);
        if (level < 3) return;
        p.set(6, 1, 5, Blocks.GRINDSTONE).set(6, 1, 3, Blocks.POLISHED_BLACKSTONE);
        for (int x = 0; x <= 8; x += 8) p.fill(x, 1, 1, x, 2, 1, Blocks.POLISHED_DEEPSLATE_WALL).lamp(x, 3, 1);
    }

    // ── Enfermería ────────────────────────────────────────────────────────────

    private static void infirmary(Plan p, int level) {
        path(p, 5, 0, 5, 1);
        p.hall(1, 2, 9, 8, 0, 3).door(5, 5, 0, 2).hip(0, 1, 10, 8, 5);
        p.fill(2, 0, 3, 8, 0, 7, Blocks.SMOOTH_QUARTZ).hang(3, 3, 5).hang(7, 3, 5);
        p.core(5, 1, 7, Blocks.BREWING_STAND);
        p.bed(2, 1, 6, SOUTH, Blocks.WHITE_BED, 3, 6).bed(8, 1, 6, SOUTH, Blocks.WHITE_BED, 7, 6);
        p.station(5, 1, 6, SOUTH).station(5, 1, 4, NORTH).flag(2, 3, 1, NORTH).flag(8, 3, 1, NORTH).flag(5, 3, 7, NORTH);
        if (level < 2) return;
        p.bed(2, 1, 4, NORTH, Blocks.WHITE_BED, 3, 4).set(4, 1, 7, Blocks.BOOKSHELF).set(6, 1, 7, Blocks.WATER_CAULDRON.defaultBlockState());
        p.set(1, 1, 0, Blocks.AZALEA).set(9, 1, 0, Blocks.AZALEA);
        if (level < 3) return;
        p.bed(8, 1, 4, NORTH, Blocks.WHITE_BED, 7, 4);
        for (int x = 3; x <= 7; x += 4) p.fill(x, 1, 0, x, 3, 0, Blocks.QUARTZ_PILLAR).set(x, 4, 0, ModBlocks.AURA_LANTERN.get());
        p.fill(5, 7, 4, 5, 9, 4, Blocks.RED_WOOL).set(4, 8, 4, Blocks.RED_WOOL).set(6, 8, 4, Blocks.RED_WOOL); // la cruz, en el tejado
    }

    // ── Pabellón de Caza ──────────────────────────────────────────────────────

    /** Una cabaña con su secadero fuera; después, la mesa de alquimia, y al final un altillo con el farol encendido. */
    private static void lodge(Plan p, int level) {
        path(p, 5, 0, 5, 2);
        p.hall(1, 3, 9, 9, 0, 3).door(5, 5, 0, 3).hip(0, 2, 10, 10, 5);
        p.fill(4, 1, 5, 6, 1, 6, Blocks.BROWN_CARPET).hang(5, 3, 6);
        p.core(5, 1, 8, Blocks.FLETCHING_TABLE).set(4, 1, 8, Blocks.BARREL).set(2, 1, 5, Blocks.STRIPPED_OAK_LOG).set(8, 1, 5, Blocks.CAULDRON);
        p.bed(8, 1, 7, SOUTH, Blocks.GREEN_BED, 7, 7);
        p.station(5, 1, 7, NORTH).station(3, 1, 5, WEST).station(7, 1, 5, EAST).flag(4, 3, 2, NORTH).flag(6, 3, 2, NORTH).flag(5, 3, 8, NORTH);
        // El secadero, a un lado de la entrada; al otro, la diana.
        for (int x = 1; x <= 3; x += 2) p.fill(x, 1, 1, x, 2, 1, Blocks.SPRUCE_FENCE);
        p.fill(1, 3, 1, 3, 3, 1, Blocks.SPRUCE_FENCE).set(2, 2, 1, Blocks.BROWN_WOOL);
        p.set(8, 1, 1, Blocks.HAY_BLOCK).set(8, 2, 1, Blocks.TARGET);
        if (level < 2) return;
        p.set(2, 1, 8, ModBlocks.ALCHEMY_TABLE.get()).set(8, 1, 4, Blocks.BARREL).set(3, 1, 8, Blocks.BOOKSHELF);
        for (int x = 3; x <= 7; x += 4) p.fill(x, 1, 2, x, 3, 2, Blocks.BONE_BLOCK);
        p.lamp(3, 4, 1).lamp(9, 1, 1);
        if (level < 3) return;
        p.hall(3, 4, 7, 8, 5, 3).hip(2, 3, 8, 9, 10).set(5, 8, 6, ModBlocks.AURA_LANTERN.get());
        p.set(2, 1, 4, Blocks.SMOKER).set(9, 2, 1, Blocks.BONE_BLOCK).set(9, 1, 1, Blocks.BONE_BLOCK).lamp(9, 3, 1);
    }

    // ── Embarcadero ───────────────────────────────────────────────────────────

    /** Una torre con plataforma; al final, el dirigible amarrado encima. */
    private static void pier(Plan p, int level) {
        for (int x = 3; x <= 9; x += 6) for (int z = 3; z <= 9; z += 6) p.fill(x, 0, z, x, 6, z, Blocks.STRIPPED_DARK_OAK_LOG);
        p.fill(2, 0, 2, 10, 0, 10, Blocks.POLISHED_ANDESITE);
        for (int x = 3; x <= 9; x += 6) for (int z = 3; z <= 9; z += 6) p.set(x, 0, z, Blocks.STRIPPED_DARK_OAK_LOG);
        p.fill(2, 7, 2, 10, 7, 10, Blocks.SPRUCE_PLANKS);
        for (int i = 2; i <= 10; i++) p.set(i, 8, 2, Blocks.SPRUCE_FENCE).set(i, 8, 10, Blocks.SPRUCE_FENCE).set(2, 8, i, Blocks.SPRUCE_FENCE).set(10, 8, i, Blocks.SPRUCE_FENCE);
        // La escalera da la vuelta por fuera.
        for (int i = 0; i < 7; i++) {
            p.set(3 + i, 1 + i, 1, Plan.stair(Blocks.SPRUCE_STAIRS, EAST));
            if (i > 0) p.set(3 + i, i, 1, Plan.topSlab(Blocks.SPRUCE_SLAB));
        }
        p.set(10, 7, 1, Blocks.SPRUCE_PLANKS).set(10, 8, 2, Blocks.AIR);
        p.core(6, 1, 6, Blocks.LECTERN).set(4, 1, 8, Blocks.BARREL).set(5, 1, 8, Blocks.BARREL).set(4, 2, 8, Blocks.BARREL).set(8, 1, 4, Blocks.CHEST);
        for (int x = 2; x <= 10; x += 8) p.lamp(x, 9, 10);
        p.station(6, 1, 5, SOUTH);
        for (int z = 3; z <= 9; z += 6) p.flag(2, 5, z, WEST).flag(10, 5, z, EAST);
        if (level < 2) return;
        p.fill(6, 8, 9, 6, 15, 9, Blocks.STRIPPED_DARK_OAK_LOG).set(6, 16, 9, ModBlocks.AURA_LANTERN.get());
        p.set(4, 8, 4, Blocks.BARREL).set(4, 8, 5, Blocks.HAY_BLOCK).set(8, 8, 8, Blocks.CARTOGRAPHY_TABLE);
        if (level < 3) return;
        for (int x = 0; x <= 12; x++) for (int y = 12; y <= 17; y++) for (int z = 1; z <= 7; z++) {
            double dx = (x - 6) / 6.3, dy = (y - 14.5) / 2.7, dz = (z - 4) / 2.9;
            if (dx * dx + dy * dy + dz * dz <= 1) p.set(x, y, z, x % 4 == 2 ? Blocks.PURPLE_WOOL : Blocks.WHITE_WOOL);
        }
        p.fill(4, 10, 3, 8, 10, 5, Blocks.DARK_OAK_PLANKS).fill(5, 10, 4, 7, 10, 4, Blocks.DARK_OAK_SLAB);
        for (int x = 4; x <= 8; x += 4) for (int z = 3; z <= 5; z += 2) p.fill(x, 11, z, x, 11, z, Blocks.CHAIN);
    }
}
