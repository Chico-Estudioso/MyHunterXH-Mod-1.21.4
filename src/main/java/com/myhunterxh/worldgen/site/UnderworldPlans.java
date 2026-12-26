package com.myhunterxh.worldgen.site;

import com.myhunterxh.dimension.continent.Brush.Paint;
import com.myhunterxh.worldgen.site.Kit.Look;
import com.myhunterxh.worldgen.site.SitePen.Loot;

import static com.myhunterxh.worldgen.site.SitePen.eave;
import static com.myhunterxh.worldgen.site.SitePen.of;
import static com.myhunterxh.worldgen.site.SitePen.stair;
import static com.myhunterxh.worldgen.site.SitePen.top;

/** El hampa: piedra negra, madera oscura y un punto de rojo. El centro de cada sala queda despejado: ahí se pelean los capítulos. */
final class UnderworldPlans {

    private static final Paint BRICK = of("polished_blackstone_bricks", "polished_blackstone_bricks", "polished_blackstone_bricks", "cracked_polished_blackstone_bricks");
    private static final Paint SLATE = of("deepslate_bricks", "deepslate_bricks", "deepslate_bricks", "deepslate_bricks", "cracked_deepslate_bricks");
    private static final Paint DAMP = of("stone_bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks", "cobblestone");
    private static final Look TAVERN = new Look("polished_blackstone_bricks", "dark_oak_log", "packed_mud", "stripped_dark_oak_log", "black_stained_glass_pane", "dark_oak_trapdoor", null);
    private static final String FLOOR = "myhunterxh:mafia_floor";

    private UnderworldPlans() {}

    // ── Guarida ───────────────────────────────────────────────────────────────

    /** Una taberna cerrada con tablones; lo importante está en el sótano. */
    static void lair(SitePen p) {
        p.box(-2, 0, -12, 0, 0, -7, Kit.PATH);
        p.clear(-11, 1, -9, 8, 4, -7);
        p.box(-11, 0, -7, 7, 1, 6, BRICK);
        p.box(-9, 1, -5, 5, 1, 4, "dark_oak_planks");
        Kit.shell(p, TAVERN, -10, 2, -6, 6, 6, 5, 4);
        p.gable(-11, -7, 7, 6, 6, 1, true, "deepslate_tile_stairs", "dark_oak_stairs", "deepslate_tile_slab", of("dark_oak_planks"));
        // Agujeros en el tejado y ventanas tapiadas.
        for (int[] hole : new int[][] {{3, 9, -4}, {4, 9, -4}, {4, 10, -3}, {-7, 8, 4}}) p.set(hole[0], hole[1], hole[2], SitePen.AIR);
        for (int x : new int[] {-8, 4}) p.box(x - 1, 4, -7, x + 1, 4, -7, "dark_oak_slab[type=top]");
        // Entrada con cartel.
        for (int x = -2; x <= 0; x++) p.set(x, 1, -8, stair("polished_blackstone_brick_stairs", "south"));
        p.clear(-2, 2, -7, 0, 4, -6);
        p.box(-2, 1, -7, 0, 1, -6, "polished_blackstone");
        p.set(-2, 4, -6, eave("dark_oak_stairs", "west"));
        p.set(0, 4, -6, eave("dark_oak_stairs", "east"));
        p.set(2, 5, -7, "dark_oak_fence");
        p.set(2, 4, -7, "red_wall_banner[facing=north]");
        p.hang(-1, 6, -7, 0, "soul_lantern");
        // Barra, mesas volcadas y barriles.
        p.box(0, 2, 2, 5, 2, 2, "dark_oak_planks");
        p.box(0, 3, 2, 5, 3, 2, (x, y, z) -> x == 1 ? "candle[candles=3,lit=true]" : x == 4 ? "flower_pot" : null);
        p.box(1, 2, 4, 5, 3, 4, (x, y, z) -> y == 2 ? "barrel[facing=north]" : x % 2 == 0 ? "barrel[facing=north]" : "bookshelf");
        for (int x = 0; x <= 4; x += 2) p.set(x, 2, 1, "dark_oak_fence");
        p.set(4, 2, -3, top("dark_oak_slab"));
        p.set(3, 2, -3, stair("dark_oak_stairs", "west"));
        p.set(5, 2, -4, "cobweb");
        p.set(1, 2, -4, "dark_oak_trapdoor[open=true,facing=south]");
        p.hang(2, 6, -1, 1, "lantern");
        p.box(-4, 2, -5, -4, 3, -5, "barrel[facing=up]");
        // Sótano.
        p.box(-10, -8, -10, 10, -1, 10, DAMP);
        p.box(-9, -8, -9, 9, -8, 9, (x, y, z) -> Math.abs(x) <= 1 || Math.abs(z) <= 1 ? FLOOR : "polished_blackstone");
        p.clear(-9, -7, -9, 9, -2, 9);
        for (int i = -9; i <= 9; i += 6) for (int j = -9; j <= 9; j += 18) {
            for (int[] at : new int[][] {{i, j}, {j, i}}) {
                p.post(at[0], at[1], -7, -3, "polished_blackstone_bricks");
                p.set(at[0], -2, at[1], "chiseled_polished_blackstone");
            }
        }
        for (int i = -9; i <= 9; i += 6) p.box(-9, -2, i, 9, -2, i, "dark_oak_log[axis=x]");
        for (int x = -4; x <= 4; x += 8) for (int z = -3; z <= 3; z += 6) p.hang(x, -1, z, 0, "lantern");
        for (int i = -9; i <= 9; i += 6) for (int j = -8; j <= 8; j += 16) if (Math.abs(i) == 3 || j < 0 && i > 0) p.set(i, -2, j, "lantern[hanging=true]");
        // El despacho del jefe, al fondo, y lo que esconden.
        p.box(-3, -7, 8, 3, -7, 9, "red_carpet");
        p.box(-2, -7, 7, 2, -7, 7, "crimson_planks");
        p.set(0, -7, 9, stair("crimson_stairs", "south"));
        p.set(-2, -6, 7, "candle[candles=2,lit=true]");
        p.box(-1, -5, 9, 1, -4, 9, "red_wool");
        p.set(5, -7, 9, "myhunterxh:mission_board");
        p.chest(8, -7, 8, "north", Loot.LAIR);
        p.chest(8, -7, -8, "west", Loot.LAIR);
        for (int z = -8; z <= -6; z++) p.box(5, -7, z, 7, -7 + (z & 1), z, "barrel[facing=up]");
        p.box(-8, -7, 7, -7, -6, 8, "barrel[facing=up]");
        p.set(-6, -7, 8, "brewing_stand");
        // Escalera, pegada a la pared del oeste.
        p.clear(-9, -7, -4, -8, 4, 4);
        for (int i = 0; i < 8; i++) {
            p.box(-9, -7, -4 + i, -8, 0 - i, -4 + i, DAMP);
            p.box(-9, 1 - i, -4 + i, -8, 1 - i, -4 + i, stair("stone_brick_stairs", "north"));
        }
        p.box(-7, 2, -3, -7, 2, 4, "dark_oak_fence");
        p.box(-9, 2, 4, -8, 2, 4, "dark_oak_fence");
        p.box(-9, 1, 4, -8, 1, 4, "dark_oak_planks");
        // Fuera: cajas y un carro.
        p.box(3, 1, -9, 5, 1, -8, "barrel[facing=up]");
        p.set(4, 2, -8, "barrel[facing=north]");
        p.box(-9, 1, -10, -6, 1, -9, "dark_oak_slab[type=top]");
        for (int x = -9; x <= -6; x += 3) for (int z = -11; z <= -8; z += 3) p.set(x, 1, z, "dark_oak_trapdoor[open=true,facing=" + (z < -9 ? "north" : "south") + "]");
        p.set(-7, 2, -9, "hay_block");
        p.npc(0, -7, 8, "jefe_mafioso", 180);
        p.npc(7, -7, 3, "guardia_mafia", 90);
        p.npc(-6, -7, -6, "guardia_mafia", 0);
        p.npc(4, -7, 7, "maton_callejero", 180);
        p.npc(-1, 2, -2, "maton_callejero", 180);
    }

    // ── Taller ────────────────────────────────────────────────────────────────

    /** Una nave con chimeneas dentro de un muro con alambres. Dentro, depósitos rojos a los lados y la cámara al fondo. */
    static void workshop(SitePen p) {
        p.yard(-13, -14, 13, -6, 7, (x, y, z) -> Math.abs(x) <= 2 ? "polished_deepslate" : SitePen.chance(x, y, z) < 0.5 ? "gravel" : "coarse_dirt");
        // Muro, portón y garitas.
        p.box(-14, 0, -15, 14, 0, -14, SLATE);
        Paint wall = (x, y, z) -> y == 4 ? (Math.floorMod(x + z, 2) == 0 ? "deepslate_brick_wall" : "iron_bars") : y == 3 && Math.floorMod(x + z, 4) == 0 ? "chiseled_deepslate" : SLATE.at(x, y, z);
        p.box(-14, 1, -14, 14, 4, -14, wall);
        p.box(-14, 0, -14, -14, 4, 14, wall);
        p.box(14, 0, -14, 14, 4, 14, wall);
        p.box(-14, 0, 14, 14, 4, 14, wall);
        p.clear(-2, 1, -14, 2, 4, -14);
        p.both(() -> {
            p.box(3, 1, -15, 4, 6, -13, "polished_deepslate");
            p.set(3, 7, -14, "red_wool");
            p.set(4, 7, -14, "deepslate_brick_slab");
            p.set(3, 4, -16, "red_wall_banner[facing=north]");
            p.box(2, 1, -14, 2, 4, -14, "iron_bars");
            // Garita.
            p.box(10, 1, -14, 14, 6, -10, SLATE);
            p.clear(11, 1, -13, 13, 5, -11);
            p.box(10, 1, -12, 10, 2, -12, SitePen.AIR);
            p.box(9, 7, -15, 15, 7, -9, "polished_deepslate");
            p.walls(9, 8, -15, 15, 8, -9, (x, y, z) -> (x + z & 1) == 0 ? "deepslate_brick_wall" : "polished_deepslate_slab");
            for (int x = 10; x <= 14; x += 4) for (int z = -14; z <= -10; z += 4) p.post(x, z, 8, 10, "dark_oak_fence");
            p.hip(9, -15, 15, -9, 11, "deepslate_tile_stairs", "deepslate_tiles", 99);
            p.set(12, 9, -12, "soul_lantern");
        });
        p.box(-4, 6, -14, 4, 6, -14, "polished_deepslate");
        // La nave: contrafuertes, ventanas con reja y tejado de sierra.
        p.box(-11, 0, -7, 11, 1, 13, "polished_deepslate");
        p.box(-9, 1, -5, 9, 1, 11, FLOOR);
        p.room(-10, 1, -6, 10, 9, 12, (x, y, z) -> {
            boolean side = Math.abs(x) == 10;
            int along = side ? Math.floorMod(z + 6, 6) : Math.floorMod(x + 10, 5);
            return along == 0 ? "polished_deepslate" : y == 9 || y == 2 ? "deepslate_tiles" : (side ? along >= 2 && along <= 4 : z < 0 && Math.abs(x) > 5 && along >= 2 && along <= 3) && y >= 5 && y <= 7 ? "red_stained_glass_pane" : SLATE.at(x, y, z);
        }, (x, y, z) -> null);
        for (int z = -6; z <= 12; z += 6) for (int side = -11; side <= 11; side += 22) {
            p.post(side, z, 2, 6, "polished_deepslate");
            p.set(side, 7, z, stair("polished_deepslate_stairs", side < 0 ? "east" : "west"));
        }
        for (int saw = 0; saw < 3; saw++) {
            int z = -7 + saw * 7;
            for (int i = 0; i < 4 && z + i * 2 <= 13; i++) p.box(-11, 11 + i, z + i * 2, 11, 11 + i, Math.min(13, z + i * 2 + 1), "deepslate_tiles");
            p.box(-11, 11, Math.min(13, z + 6), 11, 13, Math.min(13, z + 6), (x, y, zz) -> Math.abs(x) == 11 || x % 4 == 0 ? "polished_deepslate" : "red_stained_glass");
        }
        // Entre el muro y el tejado, los costados se cierran hasta arriba.
        p.box(-10, 10, -6, 10, 10, -6, SLATE);
        p.box(-10, 10, 12, 10, 13, 12, SLATE);
        for (int z = -6; z <= 12; z++) for (int side = -10; side <= 10; side += 20) p.box(side, 10, z, side, 10 + Math.floorMod(z + 7, 7) / 2, z, SLATE);
        for (int z = -5; z <= 11; z += 4) p.box(-9, 10, z, 9, 10, z, "dark_oak_log[axis=x]");
        // Puerta ancha.
        p.clear(-2, 2, -7, 2, 5, -6);
        p.box(-2, 6, -7, 2, 6, -7, "polished_deepslate");
        p.set(0, 6, -7, "red_wool");
        for (int x = -2; x <= 2; x++) p.set(x, 1, -8, stair("polished_deepslate_stairs", "south"));
        // Chimeneas.
        for (int x = -8; x <= 8; x += 16) {
            p.round.disc(x, 9, 1, 2, 10, 19, SLATE);
            p.round.disc(x, 9, 0, 1, 16, 16, of("campfire"));
        }
        // Depósitos con lo que sacan, a los lados.
        p.both(() -> {
            for (int z = -4; z <= 10; z += 7) {
                p.box(8, 2, z, 9, 2, z + 1, "polished_deepslate");
                p.box(8, 3, z, 9, 6, z + 1, "red_stained_glass");
                p.box(8, 7, z, 9, 7, z + 1, "polished_deepslate");
                p.box(8, 8, z, 8, 9, z, "chain");
            }
        });
        for (int x = -4; x <= 4; x += 8) for (int z = -1; z <= 7; z += 8) p.hang(x, 10, z, 1, "lantern");
        // La cámara y el botín, al fondo.
        p.set(0, 2, 11, "myhunterxh:jenny_vault");
        p.both(() -> {
            p.box(2, 2, 11, 2, 4, 11, "iron_bars");
            p.box(4, 2, 11, 5, 3, 11, "barrel[facing=north]");
        });
        p.set(-3, 2, 11, "smithing_table");
        p.chest(6, 2, 11, "north", Loot.WORKSHOP);
        p.box(5, 1, -10, 7, 2, -9, "barrel[facing=up]");
        p.set(6, 3, -9, "barrel[facing=north]");
        p.npc(1, 2, 10, "jefe_mafioso", 180);
        p.npc(5, 2, 9, "guardia_mafia", 180);
        p.npc(-6, 2, -3, "guardia_mafia", 0);
        p.npc(4, 1, -11, "mafioso_armado", 180);
    }

    // ── Casa de subastas ──────────────────────────────────────────────────────

    private static final Paint DOME = of("red_nether_bricks", "red_nether_bricks", "red_nether_bricks", "nether_bricks");

    /** Un teatro con cúpula: pasillo de alfombra, palcos a los lados y el escenario con el telón al fondo. */
    static void auction(SitePen p) {
        p.yard(-8, -17, 8, -12, 6, (x, y, z) -> Math.abs(x) <= 1 ? "red_concrete" : (x + z & 1) == 0 ? "polished_blackstone" : "polished_blackstone_bricks");
        p.both(() -> {
            for (int z = -16; z <= -13; z += 3) Kit.lampPost(p, 4, z, "polished_blackstone", "polished_blackstone_wall", "lantern");
            Kit.hedge(p, 6, -16, 7, -13, 1, "dark_oak_leaves");
        });
        p.box(-13, 0, -11, 13, 1, 13, BRICK);
        p.box(-12, 1, -10, 12, 1, 12, (x, y, z) -> Math.abs(x) <= 1 ? "crimson_planks" : "dark_oak_planks");
        p.room(-12, 1, -10, 12, 10, 12, (x, y, z) -> {
            boolean side = Math.abs(x) == 12;
            int along = side ? Math.floorMod(z + 10, 5) : Math.floorMod(x + 12, 4);
            if (along == 0) return "stripped_dark_oak_log";
            if (y == 10) return "gilded_blackstone";
            return side && (along == 2 || along == 3) && y >= 4 && y <= 8 ? "red_stained_glass_pane" : BRICK.at(x, y, z);
        }, (x, y, z) -> null);
        // Cornisa, tejado y cúpula.
        p.box(-13, 11, -11, 13, 11, 13, (x, y, z) -> Math.abs(x) == 13 || Math.abs(z - 1) == 12 ? "polished_blackstone_brick_slab" : "dark_oak_planks");
        p.box(-12, 12, -10, 12, 12, 12, (x, y, z) -> Math.abs(x) == 12 || Math.abs(z - 1) == 11 ? "polished_blackstone_brick_wall" : null);
        p.round.disc(0, 1, 8.6, 9.6, 12, 14, (x, y, z) -> y == 13 && Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(z - 1, x))), 45) < 12 ? "red_stained_glass" : y == 14 ? "gilded_blackstone" : "polished_blackstone_bricks");
        p.round.ball(0, 14, 1, 9.6, 8, 9.6, 1.3, (x, y, z) -> y < 15 ? null : DOME.at(x, y, z));
        p.round.disc(0, 1, 0, 8.5, 11, 13, of(SitePen.AIR));
        p.set(0, 23, 1, "gold_block");
        p.set(0, 24, 1, "lightning_rod");
        // Fachada: cinco vanos entre columnas y un frontón con oro.
        p.box(-9, 1, -13, 9, 1, -11, "polished_blackstone");
        for (int x = -4; x <= 4; x++) p.set(x, 1, -14, stair("polished_blackstone_stairs", "south"));
        for (int x = -9; x <= 9; x += 3) {
            if (x == 0) continue;
            p.set(x, 2, -13, "chiseled_polished_blackstone");
            p.post(x, -13, 3, 7, "quartz_pillar");
            p.set(x, 8, -13, "gold_block");
        }
        p.box(-10, 9, -14, 10, 9, -11, "polished_blackstone");
        p.gable(-10, -14, 10, -11, 10, 0, false, "red_nether_brick_stairs", "polished_blackstone_brick_stairs", "red_nether_bricks", BRICK);
        p.box(-1, 11, -14, 1, 13, -14, "gold_block");
        p.set(0, 12, -14, "shroomlight");
        p.clear(-1, 2, -11, 1, 5, -10);
        p.box(-1, 6, -10, 1, 6, -10, "gold_block");
        p.both(() -> {
            p.box(4, 3, -11, 5, 6, -11, (x, y, z) -> x == 4 ? "red_wall_banner[facing=north]" : null);
            p.set(2, 5, -11, "lantern");
            p.set(2, 4, -11, "polished_blackstone_brick_slab[type=top]");
        });
        // Alfombra, bancos y palcos.
        p.box(-1, 2, -10, 1, 2, 6, "red_carpet");
        p.both(() -> {
            for (int z = -7; z <= 3; z += 2) p.box(8, 2, z, 11, 2, z, stair("crimson_stairs", "north"));
            p.box(9, 6, -9, 11, 6, 4, "dark_oak_planks");
            p.box(9, 7, -9, 9, 7, 4, "crimson_fence");
            p.box(9, 5, -9, 9, 5, 4, eave("dark_oak_stairs", "east"));
            for (int z = -8; z <= 4; z += 4) p.post(9, z, 2, 5, "stripped_dark_oak_log");
            for (int z = -8; z <= 3; z++) p.set(11, 7, z, stair("crimson_stairs", "east"));
            p.post(11, 5, 2, 7, "ladder[facing=north]");
            p.box(9, 6, 5, 10, 6, 5, "dark_oak_planks");
            for (int z = -6; z <= 2; z += 8) p.hang(5, 11, z, 2, "lantern");
        });
        // Escenario con telón, pedestal y lo que no se ha vendido.
        p.box(-11, 2, 8, 11, 2, 11, "polished_blackstone");
        for (int x = -2; x <= 2; x++) p.set(x, 2, 7, stair("polished_blackstone_stairs", "south"));
        p.box(-11, 3, 9, 11, 10, 9, (x, y, z) -> Math.abs(x) >= 6 || y >= 9 || y == 8 && Math.abs(x) >= 4 ? "red_wool" : null);
        p.box(-5, 10, 8, 5, 10, 8, "gold_block");
        p.clear(-7, 3, 9, -7, 5, 9);
        p.set(0, 3, 10, "chiseled_polished_blackstone");
        p.set(0, 4, 10, "crying_obsidian");
        p.both(() -> p.set(3, 3, 10, "lantern"));
        p.box(9, 3, 11, 11, 3, 11, "barrel[facing=north]");
        p.chest(-10, 3, 11, "north", Loot.AUCTION);
        p.npc(-2, 3, 10, "mercado_negro", "Subastador", 180);
    }
}
