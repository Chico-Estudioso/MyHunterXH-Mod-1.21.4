package com.myhunterxh.worldgen.site;

import com.myhunterxh.dimension.continent.Brush.Paint;
import com.myhunterxh.worldgen.site.Kit.Look;
import com.myhunterxh.worldgen.site.SitePen.Loot;

import static com.myhunterxh.worldgen.site.SitePen.eave;
import static com.myhunterxh.worldgen.site.SitePen.of;
import static com.myhunterxh.worldgen.site.SitePen.stair;
import static com.myhunterxh.worldgen.site.SitePen.top;

/** La Asociación: piedra clara, madera de abeto y tejados verde agua, para reconocerla desde lejos. */
final class AssociationPlans {

    private static final String LAMP = "myhunterxh:hunter_association_lamp", ROOF = "dark_prismarine_stairs", TILE = "dark_prismarine", RIDGE = "dark_prismarine_slab";
    private static final String BEGINNERS = "gon|killua|leorio|kurapika|illumi|pairo";
    private static final Look TIMBER = new Look("stone_bricks", "stripped_spruce_log", "calcite", "stripped_spruce_log", "light_blue_stained_glass_pane", "spruce_trapdoor", "spruce_slab");
    private static final Look CABIN = new Look("cobblestone", "spruce_log", "spruce_planks", "stripped_spruce_log", "glass_pane", "dark_oak_trapdoor", "dark_oak_slab");

    private AssociationPlans() {}

    // ── Puesto del examen ─────────────────────────────────────────────────────

    /** Casa de inscripción: una torre con el farol de la Asociación, la sala del mostrador y un toldo para quien espera. */
    static void examPost(SitePen p) {
        p.box(-1, 0, -12, 1, 0, -7, Kit.PATH);
        p.box(-9, 0, -7, 9, 0, -4, Kit.PATH);
        p.clear(-9, 1, -12, 9, 6, -4);
        // Zócalo, sala y tejado.
        p.box(-8, 0, -3, 8, 1, 7, Kit.STONE);
        p.box(-7, 1, -2, 7, 1, 6, "spruce_planks");
        Kit.shell(p, TIMBER, -7, 2, -2, 7, 6, 6, 4);
        p.gable(-8, -3, 8, 7, 6, 1, true, ROOF, "spruce_stairs", RIDGE, of("calcite"));
        for (int side = -7; side <= 7; side += 14) p.box(side, 8, 1, side, 9, 3, "light_blue_stained_glass_pane");
        // Vigas a la vista, con faroles.
        for (int x = -4; x <= 4; x += 4) p.box(x, 6, -1, x, 6, 5, "stripped_spruce_log[axis=z]");
        for (int x = -4; x <= 4; x += 8) p.hang(x, 6, 2, 0, "lantern");
        // Torre de la entrada.
        p.box(-3, 1, -5, 3, 1, -2, Kit.STONE);
        p.box(-1, 1, -5, 1, 1, -2, "polished_andesite");
        for (int x = -1; x <= 1; x++) p.set(x, 1, -6, stair("stone_brick_stairs", "south"));
        p.clear(-2, 2, -4, 2, 14, -2);
        p.walls(-3, 2, -5, 3, 14, -1, (x, y, z) -> Math.abs(x) == 3 && (z == -5 || z == -1) ? "stripped_spruce_log"
                : y == 6 || y == 14 ? "stripped_spruce_log[axis=" + (z == -5 || z == -1 ? "x" : "z") + "]" : y == 7 ? "smooth_quartz" : "calcite");
        p.box(-1, 2, -5, 1, 4, -5, SitePen.AIR);
        p.box(-1, 2, -1, 1, 4, -1, SitePen.AIR);
        for (int side = -1; side <= 1; side += 2) p.set(side, 4, -5, eave("stone_brick_stairs", side < 0 ? "west" : "east"));
        p.box(-2, 6, -4, 2, 6, -2, "spruce_planks");
        p.hang(0, 6, -3, 0, "lantern");
        p.box(-1, 9, -5, 1, 11, -5, TILE);
        p.set(0, 10, -5, LAMP);
        p.both(() -> {
            p.box(3, 9, -3, 3, 11, -3, "light_blue_stained_glass_pane");
            p.set(2, 8, -6, "light_blue_wall_banner[facing=north]");
            p.set(3, 14, -6, eave("spruce_stairs", "south"));
        });
        p.spire(-4, -6, 4, 0, 14, ROOF, TILE, "lightning_rod");
        // Mostrador, archivo y asientos.
        p.box(-3, 2, 3, 3, 2, 3, "barrel[facing=up]");
        p.set(0, 2, 3, "lectern[facing=north]");
        p.set(2, 3, 3, "bell");
        p.set(-3, 3, 3, "lantern");
        p.box(-1, 2, -1, 1, 2, 2, "light_blue_carpet");
        p.box(-3, 2, 5, 3, 4, 5, (x, y, z) -> y == 4 ? "spruce_slab" : "bookshelf");
        p.set(0, 3, 5, "chiseled_bookshelf[facing=north]");
        p.both(() -> {
            for (int z = -1; z <= 1; z++) p.set(6, 2, z, stair("spruce_stairs", "east"));
            p.set(6, 2, 5, "potted_azalea_bush");
            p.set(6, 4, 3, "light_blue_wall_banner[facing=west]");
            p.set(5, 2, 5, "barrel");
        });
        p.set(-6, 2, 4, "cartography_table");
        p.set(6, 2, 4, "crafting_table");
        p.npc(0, 2, 4, "examiner", 180);
        // Toldo de espera, a un lado del camino.
        for (int x = 6; x <= 11; x += 5) for (int z = -10; z <= -6; z += 4) p.post(x, z, 1, 3, "spruce_fence");
        p.box(5, 4, -11, 12, 4, -5, (x, y, z) -> x % 2 == 0 ? "white_wool" : "light_blue_wool");
        for (int x = 7; x <= 10; x++) p.set(x, 1, -6, stair("spruce_stairs", "south"));
        p.set(8, 1, -9, "barrel");
        p.set(9, 1, -9, "barrel");
        p.set(9, 2, -9, "lantern");
        // Jardín.
        for (int side = -3; side <= 3; side += 6) for (int z = -11; z <= -8; z += 3) Kit.lampPost(p, side, z, "stone_brick_wall", "spruce_fence", "lantern");
        Kit.hedge(p, -8, -4, -4, -4, 1, "spruce_leaves");
        Kit.hedge(p, 4, -4, 8, -4, 1, "spruce_leaves");
        p.tree(-9, -8, 5, 1, "spruce_log", "azalea_leaves");
        Kit.chimney(p, 6, 7, 2, 11, "stone_bricks");
    }

    // ── Puesto de cazadores ───────────────────────────────────────────────────

    /** Cabaña con porche, hogar y torre de vigía, para quien vuelve con algo que cobrar. */
    static void hunterPost(SitePen p) {
        p.yard(-9, -11, 9, -4, 5, (x, y, z) -> Math.abs(x) <= 1 || SitePen.chance(x, y, z) < 0.35 ? Kit.PATH.at(x, y, z) : null);
        p.box(-8, 0, -4, 6, 1, 6, Kit.STONE);
        p.box(-7, 1, -1, 5, 1, 5, "spruce_planks");
        p.box(-8, 1, -4, 6, 1, -2, "stripped_spruce_log[axis=x]");
        Kit.shell(p, CABIN, -7, 2, -1, 5, 6, 5, 4);
        p.gable(-8, -2, 6, 6, 6, 1, true, ROOF, "dark_oak_stairs", RIDGE, of("spruce_planks"));
        // Porche.
        for (int x = -8; x <= 6; x += 7) p.post(x, -4, 2, 4, "stripped_spruce_log");
        p.box(-8, 5, -4, 6, 5, -4, "stripped_spruce_log[axis=x]");
        p.box(-9, 5, -5, 7, 5, -5, RIDGE);
        p.box(-9, 5, -4, 7, 5, -4, top(RIDGE));
        p.box(-9, 6, -3, 7, 6, -3, RIDGE);
        for (int x = -7; x <= 5; x++) if (Math.abs(x + 1) > 1 && x != -1) p.set(x, 2, -4, "spruce_fence");
        for (int x = -2; x <= 0; x++) p.set(x, 1, -5, stair("spruce_stairs", "south"));
        p.box(-2, 2, -4, 0, 2, -4, SitePen.AIR);
        p.box(-1, 2, -1, -1, 3, -1, SitePen.AIR);
        p.clear(-2, 2, -2, 0, 4, -2);
        p.door(-1, 2, -1, "spruce_door", "south", "left");
        p.hang(-4, 5, -3, 0, "lantern");
        p.hang(2, 5, -3, 0, "lantern");
        p.set(-6, 2, -3, stair("spruce_stairs", "west"));
        p.set(4, 2, -3, "barrel[facing=up]");
        // Dentro: el tablón, la mesa y el hogar.
        p.set(-1, 2, 4, "myhunterxh:mission_board");
        p.set(-3, 2, 4, "bookshelf");
        p.set(1, 2, 4, "bookshelf");
        p.set(-3, 3, 4, "lantern");
        p.set(1, 3, 4, "potted_fern");
        p.chest(4, 2, 4, "west", Loot.SUPPLIES);
        p.box(-7, 2, 1, -7, 9, 3, "cobblestone");
        p.set(-6, 1, 2, "cobblestone");
        p.set(-7, 2, 2, "campfire");
        p.set(-7, 3, 2, SitePen.AIR);
        p.set(-7, 4, 2, "stripped_spruce_log[axis=z]");
        p.post(-8, 2, 1, 11, "cobblestone");
        p.set(-8, 12, 2, "campfire");
        for (int x = -3; x <= 1; x += 4) p.box(x, 6, 0, x, 6, 4, "stripped_spruce_log[axis=z]");
        p.hang(-1, 9, 2, 1, "lantern");
        p.box(-2, 2, 1, 0, 2, 2, "cyan_carpet");
        p.set(3, 2, 1, "cartography_table");
        p.set(4, 2, 1, "fletching_table");
        p.set(3, 2, 3, stair("spruce_stairs", "south"));
        // Torre de vigía.
        p.box(7, 0, 1, 11, 0, 5, Kit.STONE);
        for (int x = 7; x <= 11; x += 4) for (int z = 1; z <= 5; z += 4) p.post(x, z, 1, 14, "spruce_log");
        p.box(7, 10, 1, 11, 10, 5, "spruce_planks");
        p.walls(7, 11, 1, 11, 11, 5, of("spruce_fence"));
        for (int x = 7; x <= 11; x += 4) for (int z = 1; z <= 5; z += 4) p.post(x, z, 11, 14, "spruce_log");
        for (int y = 3; y <= 7; y += 4) {
            p.box(8, y, 1, 10, y, 1, "stripped_spruce_log[axis=x]");
            p.box(8, y, 5, 10, y, 5, "stripped_spruce_log[axis=x]");
            p.box(11, y, 2, 11, y, 4, "stripped_spruce_log[axis=z]");
        }
        p.post(9, 4, 1, 9, "stripped_spruce_log");
        p.post(9, 3, 1, 10, "ladder[facing=north]");
        p.hip(6, 0, 12, 6, 14, ROOF, TILE, 99);
        p.set(9, 14, 3, LAMP);
        // El claro de delante: hoguera, dianas y leña.
        p.set(-5, 1, -8, "campfire");
        p.box(-6, 1, -10, -4, 1, -10, "stripped_spruce_log[axis=x]");
        p.box(-7, 1, -9, -7, 1, -7, "stripped_spruce_log[axis=z]");
        for (int x = 5; x <= 8; x += 3) {
            p.set(x, 1, -10, "hay_block");
            p.set(x, 2, -10, "target");
        }
        p.box(7, 1, -3, 9, 1, -2, "spruce_log[axis=x]");
        p.box(7, 2, -2, 9, 2, -2, "spruce_log[axis=x]");
        p.both(() -> Kit.lampPost(p, 2, -11, "cobblestone_wall", "spruce_fence", "lantern"));
        p.npc(-1, 2, 2, BEGINNERS, 180);
        p.npc(-4, 2, 3, "cazador_experimentado", 180);
        p.npc(3, 1, -7, "cazador_novel", 0);
    }

    // ── Sede de la Asociación ─────────────────────────────────────────────────

    private static final Paint QUARTZ = of("smooth_quartz", "quartz_bricks", "quartz_bricks", "quartz_bricks");

    /** Un palacio blanco con una torre que se ve desde lejos: vestíbulo abajo, archivo y sala de reuniones arriba. */
    static void headquarters(SitePen p) {
        // Plaza con fuente.
        p.yard(-9, -19, 9, -10, 6, (x, y, z) -> Math.abs(x) <= 2 ? "polished_diorite" : (x + z) % 2 == 0 ? "polished_andesite" : "stone_bricks");
        Kit.fountain(p, 0, -14, 3, "smooth_quartz", "quartz_slab");
        p.both(() -> {
            for (int z = -18; z <= -12; z += 3) Kit.lampPost(p, 8, z, "quartz_bricks", "quartz_pillar", LAMP);
            Kit.hedge(p, 6, -11, 9, -11, 1, "oak_leaves");
        });
        // Cuerpo principal, dos pisos, y dos torres en las esquinas.
        p.box(-15, 0, -9, 15, 1, 12, "quartz_bricks");
        p.box(-14, 1, -8, 14, 1, 11, (x, y, z) -> Math.abs(x) <= 1 || Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 0 ? "polished_diorite" : (x + z & 1) == 0 ? "smooth_quartz" : "light_gray_concrete");
        p.room(-14, 1, -8, 14, 14, 11, QUARTZ, (x, y, z) -> null);
        for (int floor = 0; floor < 2; floor++) {
            int y = 2 + floor * 7;
            for (int x = -14; x <= 14; x++) for (int z : new int[] {-8, 11}) face(p, x, y, z, Math.abs(x) % 4, true);
            for (int z = -8; z <= 11; z++) for (int x : new int[] {-14, 14}) face(p, x, y, z, Math.floorMod(z + 8, 4), false);
        }
        p.box(-15, 8, -9, 15, 8, 12, (x, y, z) -> Math.abs(x) == 15 || z == -9 || z == 12 ? "quartz_slab[type=top]" : "smooth_quartz");
        p.box(-15, 15, -9, 15, 15, 12, (x, y, z) -> Math.abs(x) == 15 || z == -9 || z == 12 ? "quartz_slab" : "smooth_quartz");
        p.hip(-15, -9, 15, 12, 16, ROOF, TILE, 5);
        // Escalinata y pórtico de columnas.
        p.box(-6, 1, -11, 6, 1, -9, "smooth_quartz");
        for (int x = -6; x <= 6; x++) p.set(x, 1, -12, stair("quartz_stairs", "south"));
        p.both(() -> {
            for (int x = 2; x <= 6; x += 4) {
                p.set(x, 2, -11, "chiseled_quartz_block");
                p.post(x, -11, 3, 8, "quartz_pillar");
                p.set(x, 9, -11, "chiseled_quartz_block");
            }
            p.set(4, 7, -9, "light_blue_wall_banner[facing=north]");
        });
        p.box(-7, 10, -12, 7, 10, -9, "smooth_quartz");
        p.gable(-8, -13, 8, -8, 10, 0, false, ROOF, "quartz_stairs", TILE, of("smooth_quartz"));
        p.clear(-2, 2, -8, 2, 6, -8);
        p.both(() -> p.set(2, 6, -8, eave("quartz_stairs", "east")));
        p.box(-1, 13, -13, 1, 15, -13, "light_blue_terracotta");
        p.set(0, 14, -13, LAMP);
        // Vestíbulo: alfombra hasta el mostrador, tablón y las dos cámaras.
        p.clear(-4, 8, -7, 4, 8, 2);
        p.walls(-5, 9, -8, 5, 9, 3, of("quartz_slab"));
        p.box(-4, 9, -8, 4, 9, -8, QUARTZ);
        p.box(-1, 2, -8, 1, 2, 3, "light_blue_carpet");
        p.both(() -> {
            for (int z = -5; z <= 7; z += 4) p.post(5, z, 2, 7, "quartz_pillar");
            p.box(3, 2, 5, 3, 2, 5, "smooth_quartz_stairs[facing=north]");
            p.set(4, 2, 10, "myhunterxh:jenny_vault");
            p.set(3, 2, 10, "bookshelf");
            p.set(5, 2, 10, "bookshelf");
            p.set(13, 2, -7, "potted_azalea_bush");
            for (int z = -5; z <= -2; z++) p.set(13, 2, z, stair("quartz_stairs", "east"));
            p.set(9, 2, 10, "barrel");
            p.set(10, 2, 10, "cartography_table");
            p.hang(9, 8, -3, 1, "lantern");
            p.hang(9, 8, 6, 1, "lantern");
        });
        p.box(-3, 2, 5, 3, 2, 5, top("smooth_quartz_slab"));
        p.set(0, 2, 5, "lectern[facing=north]");
        p.set(-2, 3, 5, "bell");
        p.set(0, 2, 10, "myhunterxh:reinforced_mission_board");
        p.box(-1, 3, 10, 1, 3, 10, (x, y, z) -> x == 0 ? LAMP : null);
        // Escaleras a los lados, hasta la galería.
        p.both(() -> {
            for (int i = 0; i < 7; i++) {
                p.box(12, 2, 9 - i, 13, 2 + i - 1, 9 - i, "quartz_bricks");
                p.set(12, 2 + i, 9 - i, stair("quartz_stairs", "north"));
                p.set(13, 2 + i, 9 - i, stair("quartz_stairs", "north"));
            }
            p.clear(12, 8, 3, 13, 8, 9);
            p.box(11, 9, 3, 11, 9, 9, "quartz_slab");
        });
        // Arriba: archivo a un lado, sala de reuniones al otro.
        for (int z = -6; z <= 6; z += 3) p.box(-10, 9, z, -7, 10, z, "bookshelf");
        Kit.table(p, 7, 10, 9, 0, "spruce_slab", "spruce_stairs");
        p.hang(9, 15, 0, 2, "lantern");
        p.hang(-9, 15, 1, 2, "lantern");
        p.both(() -> p.hang(4, 15, -4, 2, "lantern"));
        // Torre del centro, con el farol arriba.
        p.box(-4, 15, 0, 4, 15, 8, "smooth_quartz");
        p.clear(-3, 16, 1, 3, 30, 7);
        p.walls(-4, 16, 0, 4, 30, 8, (x, y, z) -> Math.abs(x) == 4 && (z == 0 || z == 8) ? "quartz_pillar"
                : y == 22 || y == 30 ? "chiseled_quartz_block" : (Math.abs(x) <= 1 || Math.abs(z - 4) <= 1) && y > 23 && y < 29 ? "light_blue_stained_glass_pane" : QUARTZ.at(x, y, z));
        p.box(-5, 23, -1, 5, 23, 9, (x, y, z) -> Math.abs(x) == 5 || z == -1 || z == 9 ? "quartz_slab" : null);
        p.box(-1, 17, 0, 1, 20, 0, "smooth_quartz");
        p.box(-1, 18, 0, 1, 19, 0, (x, y, z) -> x == 0 ? LAMP : "light_blue_terracotta");
        p.box(-1, 26, 4, 1, 27, 4, LAMP);
        p.box(-3, 25, 1, 3, 25, 7, "smooth_quartz");
        p.spire(-5, -1, 5, 9, 31, ROOF, TILE, "lightning_rod");
        // Torres de las esquinas.
        p.both(() -> {
            p.walls(11, 2, -12, 17, 18, -6, (x, y, z) -> (x == 11 || x == 17) && (z == -12 || z == -6) ? "quartz_pillar"
                    : y == 8 || y == 18 ? "chiseled_quartz_block" : y > 3 && y != 13 && y % 7 > 2 && (x == 14 || z == -9) ? "light_blue_stained_glass_pane" : QUARTZ.at(x, y, z));
            p.box(11, 0, -12, 17, 1, -6, "quartz_bricks");
            p.clear(12, 2, -11, 16, 17, -7);
            p.box(12, 8, -11, 16, 8, -7, "smooth_quartz");
            p.box(11, 2, -7, 11, 4, -7, SitePen.AIR);
            p.set(14, 9, -9, LAMP);
        });
        p.spire(10, -13, 18, -5, 18, ROOF, TILE, "lightning_rod");
        p.spire(-18, -13, -10, -5, 18, ROOF, TILE, "lightning_rod");
        p.npc(0, 2, 7, "examiner", 180);
        p.npc(4, 2, 1, "cazador_elite", 90);
        p.npc(-4, 2, 1, "cazador_experimentado", 270);
        p.npc(6, 9, -4, "cazador_novel", 180);
    }

    /** Un trozo de fachada de la Sede: columna cada cuatro y, entre medias, un ventanal alto. */
    private static void face(SitePen p, int x, int y, int z, int along, boolean alongX) {
        for (int h = 0; h < 6; h++) {
            p.set(x, y + h, z, along == 0 ? "quartz_pillar" : h == 0 || h == 5 ? "smooth_quartz" : along == 2 ? "light_blue_stained_glass_pane" : "quartz_bricks");
        }
    }

    // ── Campo de entrenamiento ────────────────────────────────────────────────

    /** Un patio con muro y portón: maniquíes, dianas, postes para saltar, un estanque y la forja bajo techo. */
    static void trainingGround(SitePen p) {
        p.yard(-12, -12, 12, 12, 8, (x, y, z) -> Math.abs(x) <= 1 ? "polished_andesite" : Math.max(Math.abs(x), Math.abs(z + 1)) <= 7 ? "myhunterxh:exam_arena_tile" : SitePen.chance(x, y, z) < 0.3 ? "gravel" : "grass_block");
        p.box(-1, 0, -14, 1, 0, -13, Kit.PATH);
        // Muro con tejadillo y pilares.
        p.walls(-12, 1, -12, 12, 3, 12, (x, y, z) -> {
            boolean pillar = (Math.abs(x) == 12 ? Math.abs(z) : Math.abs(x)) % 6 == 0;
            return pillar ? "stripped_spruce_log" : y == 1 ? Kit.STONE.at(x, y, z) : "calcite";
        });
        for (int i = -13; i <= 13; i++) for (int s = -1; s <= 1; s++) {
            p.set(i, 4, 12 + s, RIDGE);
            p.set(i, 4, -12 + s, RIDGE);
            p.set(12 + s, 4, i, RIDGE);
            p.set(-12 + s, 4, i, RIDGE);
        }
        p.box(-12, 4, -12, 12, 4, -12, TILE);
        p.box(-12, 4, 12, 12, 4, 12, TILE);
        p.box(-12, 4, -12, -12, 4, 12, TILE);
        p.box(12, 4, -12, 12, 4, 12, TILE);
        // Portón.
        p.clear(-2, 1, -13, 2, 6, -11);
        p.both(() -> {
            p.box(3, 1, -13, 3, 6, -11, (x, y, z) -> z == -12 ? "stripped_spruce_log" : null);
            p.set(2, 5, -12, eave("spruce_stairs", "east"));
        });
        p.box(-4, 6, -12, 4, 6, -12, "stripped_spruce_log[axis=x]");
        p.set(0, 6, -13, LAMP);
        p.gable(-5, -14, 5, -10, 7, 0, true, ROOF, "spruce_stairs", RIDGE, of("spruce_planks"));
        // Maniquíes en fila y dianas.
        p.both(() -> {
            p.set(6, 1, -6, "myhunterxh:training_dummy");
            p.set(6, 1, 0, "myhunterxh:training_dummy");
            for (int z = -8; z <= -2; z += 3) {
                p.set(11, 1, z, "hay_block");
                p.set(11, 2, z, "target");
            }
            Kit.lampPost(p, 9, 6, "stone_brick_wall", "spruce_fence", "lantern");
        });
        // Postes de distinta altura para el equilibrio.
        int[][] poles = {{-10, 4, 1}, {-9, 7, 2}, {-7, 9, 2}, {-10, 10, 3}, {-8, 5, 1}, {-6, 6, 1}};
        for (int[] q : poles) p.post(q[0], q[1], 1, q[2], "stripped_spruce_log");
        // Estanque para meditar.
        p.round.disc(8, 9, 0, 2.6, 0, 0, of("water"));
        p.round.disc(8, 9, 0, 2.6, -1, -1, of("sand", "gravel"));
        p.round.disc(8, 9, 2.6, 3.4, 0, 0, Kit.STONE);
        p.set(8, 0, 9, "stone_bricks");
        p.set(8, 1, 9, "myhunterxh:meditation_stone");
        p.set(7, 1, 8, "lily_pad");
        p.tree(10, 5, 4, 0, "spruce_log", "azalea_leaves");
        // Cobertizo de la forja.
        p.box(-4, 0, 6, 4, 0, 11, "polished_andesite");
        for (int x = -4; x <= 4; x += 4) p.post(x, 6, 1, 4, "stripped_spruce_log");
        p.box(-4, 4, 6, 4, 4, 6, "stripped_spruce_log[axis=x]");
        p.box(-4, 1, 11, 4, 4, 11, (x, y, z) -> Math.abs(x) % 4 == 0 ? "stripped_spruce_log" : y == 1 ? "stone_bricks" : "calcite");
        p.gable(-5, 5, 5, 12, 5, 1, true, ROOF, "spruce_stairs", RIDGE, of("spruce_planks"));
        p.set(0, 1, 10, "myhunterxh:nen_forge");
        p.set(-2, 1, 10, "smithing_table");
        p.set(2, 1, 10, "anvil[facing=east]");
        p.set(3, 1, 10, "barrel");
        p.set(-3, 1, 10, "grindstone[face=floor]");
        p.hang(-2, 5, 8, 0, "lantern");
        p.hang(2, 5, 8, 0, "lantern");
        p.npc(0, 1, -1, BEGINNERS, 180);
    }
}
