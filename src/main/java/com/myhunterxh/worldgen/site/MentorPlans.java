package com.myhunterxh.worldgen.site;

import com.myhunterxh.dimension.continent.Brush.Paint;

import static com.myhunterxh.worldgen.site.SitePen.eave;
import static com.myhunterxh.worldgen.site.SitePen.of;
import static com.myhunterxh.worldgen.site.SitePen.stair;
import static com.myhunterxh.worldgen.site.SitePen.top;

/** Las casas de los instructores que viven en el mundo. Antes eran la misma caja con otro bloque; ahora cada una cuenta de quién es. */
final class MentorPlans {

    private MentorPlans() {}

    // ── Biscuit: el dojo del bosque ───────────────────────────────────────────

    /** Tarima, paredes de papel y tejado de dos cuerpos, con cerezos, un estanque y sus joyas en una vitrina. */
    static void dojo(SitePen p) {
        p.yard(-9, -15, 9, -8, 7, (x, y, z) -> Math.abs(x) <= 1 ? (z & 1) == 0 ? "polished_andesite" : "gravel" : SitePen.chance(x, y, z) < 0.25 ? "moss_block" : "grass_block");
        // Torii.
        p.both(() -> {
            p.set(3, 1, -14, "polished_blackstone");
            p.post(3, -14, 2, 6, "stripped_mangrove_log");
            for (int z = -12; z <= -9; z += 3) stoneLantern(p, 3, z);
        });
        p.box(-3, 5, -14, 3, 5, -14, "stripped_mangrove_log[axis=x]");
        p.box(-4, 7, -14, 4, 7, -14, "stripped_mangrove_log[axis=x]");
        p.box(-5, 8, -14, 5, 8, -14, "deepslate_tile_slab");
        p.set(0, 6, -14, "gold_block");
        // Tarima y galería alrededor.
        p.box(-11, 0, -7, 11, 0, 9, "polished_andesite");
        p.box(-10, 1, -6, 10, 1, 8, "spruce_planks");
        p.clear(-11, 2, -7, 11, 6, 9);
        for (int x = -2; x <= 2; x++) p.set(x, 1, -7, stair("spruce_stairs", "south"));
        for (int x = -10; x <= 10; x += 5) for (int z = -6; z <= 8; z += 14) p.post(x, z, 2, 5, "stripped_dark_oak_log");
        for (int x = -10; x <= 10; x += 20) p.post(x, 1, 2, 5, "stripped_dark_oak_log");
        p.walls(-10, 2, -6, 10, 2, 8, (x, y, z) -> Math.abs(x) <= 2 && z == -6 || Math.abs(x) % 5 == 0 && Math.abs(z - 1) == 7 ? null : "dark_oak_fence");
        p.box(-1, 2, 8, 1, 2, 8, SitePen.AIR);
        // Sala con paredes de papel.
        p.box(-7, 1, -3, 7, 1, 5, "bamboo_mosaic");
        p.walls(-8, 2, -4, 8, 5, 6, (x, y, z) -> {
            int along = Math.abs(x) == 8 ? Math.abs(z - 1) : Math.abs(x);
            return along % 4 == 0 || along == 8 ? "stripped_dark_oak_log" : y == 2 ? "dark_oak_planks" : y == 5 ? "stripped_dark_oak_log[axis=" + (Math.abs(x) == 8 ? "z" : "x") + "]" : along % 2 == 0 ? "white_stained_glass" : "white_wool";
        });
        p.clear(-1, 2, -4, 1, 4, -4);
        p.clear(-1, 2, 6, 1, 4, 6);
        p.set(0, 5, -5, "pink_wall_banner[facing=north]");
        p.box(-8, 6, -4, 8, 6, 6, "dark_oak_planks");
        // Tejado: un alero ancho y encima otro a dos aguas.
        p.hip(-12, -8, 12, 10, 6, "deepslate_tile_stairs", "deepslate_tiles", 5);
        for (int x = -12; x <= 12; x += 24) for (int z = -8; z <= 10; z += 18) p.set(x, 7, z, "deepslate_tile_slab");
        p.box(-6, 11, -2, 6, 11, 4, "deepslate_tiles");
        p.gable(-8, -3, 8, 5, 12, 1, true, "deepslate_tile_stairs", "dark_oak_stairs", "deepslate_tile_slab", of("white_terracotta"));
        p.box(-8, 16, 1, 8, 16, 1, (x, y, z) -> Math.abs(x) == 8 ? "gold_block" : null);
        // Dentro: esteras, maniquíes y la vitrina de las joyas.
        p.box(-5, 2, -2, 5, 2, 3, (x, y, z) -> Math.abs(x) == 5 || z == -2 || z == 3 ? "pink_carpet" : null);
        p.both(() -> {
            p.set(6, 2, 4, "myhunterxh:training_dummy");
            p.set(7, 2, -3, "decorated_pot");
            p.hang(4, 6, 1, 0, "lantern");
        });
        p.box(-3, 2, 5, -2, 2, 5, "polished_diorite");
        p.box(2, 2, 5, 3, 2, 5, "polished_diorite");
        p.set(-3, 3, 5, "amethyst_cluster[facing=up]");
        p.set(-2, 3, 5, "large_amethyst_bud[facing=up]");
        p.set(2, 3, 5, "myhunterxh:nen_crystal_block");
        p.set(3, 3, 5, "amethyst_cluster[facing=up]");
        // Estanque con puente y cerezos.
        p.round.disc(8, -11, 0, 3.2, 0, 0, of("water"));
        p.round.disc(8, -11, 0, 3.2, -1, -1, of("sand", "gravel", "clay"));
        p.round.disc(8, -11, 3.2, 4.2, 0, 0, of("mossy_cobblestone", "andesite", "moss_block"));
        p.set(9, 1, -12, "lily_pad");
        p.set(7, 1, -10, "lily_pad");
        for (int x = 4; x <= 12; x++) p.set(x, 1, -11, x == 4 ? stair("spruce_stairs", "east") : x == 12 ? stair("spruce_stairs", "west") : top("spruce_slab"));
        p.tree(-8, -11, 6, 1, "cherry_log", "cherry_leaves");
        p.tree(12, 12, 6, -1, "cherry_log", "cherry_leaves");
        p.tree(-12, 12, 7, 1, "cherry_log", "cherry_leaves");
        p.box(-11, 1, -14, -5, 1, -8, (x, y, z) -> SitePen.chance(x, y, z) < 0.3 ? "pink_petals[flower_amount=" + (1 + (int) (SitePen.chance(z, y, x) * 4)) + "]" : null);
        p.npc(0, 2, 1, "biscuit", 180);
    }

    private static void stoneLantern(SitePen p, int x, int z) {
        p.set(x, 1, z, "stone_brick_wall");
        p.set(x, 2, z, "chiseled_stone_bricks");
        p.set(x, 3, z, "lantern");
    }

    // ── Hisoka: el circo de la sabana ─────────────────────────────────────────

    /** Una carpa a rayas con la pista en medio, y una baraja en el suelo que no engaña a nadie. */
    static void circus(SitePen p) {
        p.yard(-2, -15, 2, -11, 6, of("red_sand", "coarse_dirt", "dirt_path"));
        p.round.disc(0, 0, 0, 12.4, 0, 0, (x, y, z) -> {
            double d = Math.hypot(x, z);
            return d < 6.5 ? Math.abs(x) + Math.abs(z) <= 4 ? "red_concrete" : "white_concrete" : "coarse_dirt";
        });
        p.round.disc(0, 0, 0, 11.4, 1, 8, of(SitePen.AIR));
        Paint stripes = (x, y, z) -> Math.floorMod((int) Math.floor((Math.atan2(z, x) + Math.PI) / (Math.PI / 12)), 2) == 0 ? "magenta_wool" : "white_wool";
        p.round.disc(0, 0, 11.4, 12.4, 1, 6, stripes);
        p.round.disc(0, 0, 11.4, 13.4, 7, 7, (x, y, z) -> Math.hypot(x, z) > 12.4 ? "yellow_wool" : stripes.at(x, y, z));
        for (int i = 0; i < 12; i++) {
            double r = 12.4 * Math.pow(1 - i / 12.0, 1.25) + 0.6;
            double next = 12.4 * Math.pow(1 - (i + 1) / 12.0, 1.25) + 0.6;
            p.round.disc(0, 0, Math.max(0, next - 0.9), r, 8 + i, 8 + i, stripes);
        }
        p.post(0, 0, 13, 22, "stripped_oak_log");
        p.box(0, 21, 0, 3, 23, 0, (x, y, z) -> x == 0 ? "stripped_oak_log" : x + Math.abs(y - 22) <= 3 ? "yellow_wool" : null);
        // Pista, vallas y gradas.
        for (int a = 0; a < 360; a += 10) {
            int x = (int) Math.round(Math.cos(Math.toRadians(a)) * 7), z = (int) Math.round(Math.sin(Math.toRadians(a)) * 7);
            if (Math.abs(x) > 1 || z > 0) p.set(x, 1, z, "red_nether_brick_wall");
        }
        p.box(-1, 1, 7, 1, 1, 7, SitePen.AIR);
        p.round.disc(0, 0, 8.6, 9.8, 1, 1, (x, y, z) -> Math.abs(x) <= 1 ? null : "spruce_slab");
        p.round.disc(0, 0, 9.9, 11.3, 1, 2, (x, y, z) -> Math.abs(x) <= 1 ? null : y == 1 ? "spruce_planks" : "spruce_slab");
        // Entrada con la cara del bufón.
        p.box(-3, 1, -13, 3, 7, -11, (x, y, z) -> Math.abs(x) <= 1 && y <= 4 || z == -11 && Math.abs(x) <= 2 && y <= 6 ? SitePen.AIR : z != -12 ? null : Math.abs(x) == 3 ? "yellow_wool" : "magenta_wool");
        p.box(-2, 5, -13, 2, 8, -13, (x, y, z) -> y == 8 ? Math.abs(x) <= 1 ? "yellow_wool" : null : y == 7 && Math.abs(x) == 1 ? "black_wool" : y == 5 && Math.abs(x) <= 1 ? "red_wool" : y >= 5 && Math.abs(x) <= 2 ? "white_wool" : null);
        p.both(() -> {
            p.set(4, 9, -13, "yellow_wool");
            p.set(3, 8, -13, "magenta_wool");
            Kit.lampPost(p, 3, -15, "oak_fence", "oak_fence", "lantern");
        });
        // Trapecio y luces.
        for (int a = 30; a < 360; a += 60) {
            int x = (int) Math.round(Math.cos(Math.toRadians(a)) * 5), z = (int) Math.round(Math.sin(Math.toRadians(a)) * 5);
            p.hang(x, 13, z, 3, "lantern");
        }
        // Cajas del mago, al fondo.
        p.box(-1, 1, 9, 1, 2, 10, SitePen.AIR);
        p.set(-1, 1, 10, "barrel[facing=up]");
        p.set(1, 1, 10, "magenta_glazed_terracotta");
        p.set(1, 2, 10, "yellow_glazed_terracotta");
        p.npc(0, 1, 0, "hisoka", 180);
    }

    // ── Morel: el faro ────────────────────────────────────────────────────────

    /** Un faro a franjas con su escalera de caracol, la casa del farero y una pipa enorme que no deja de echar humo. */
    static void lighthouse(SitePen p) {
        Paint rock = of("stone", "cobblestone", "andesite", "stone", "mossy_cobblestone");
        p.round.ball(0, -1, 0, 9, 3.2, 9, 0, rock);
        p.box(-1, 0, -13, 1, 0, -8, of("sand", "gravel", "cobblestone"));
        p.clear(-1, 1, -13, 1, 4, -10);
        for (int i = 0; i < 2; i++) p.box(-1, 1 + i, -9 + i, 1, 1 + i, -9 + i, stair("cobblestone_stairs", "south"));
        p.box(-1, 2, -7, 1, 2, -5, "polished_andesite");
        p.clear(-1, 3, -8, 1, 6, -5);
        // Torre que se estrecha.
        for (int y = 2; y <= 27; y++) {
            double r = 5.4 - (y - 2) * 0.055;
            String band = y <= 4 ? "stone_bricks" : (y - 5) / 5 % 2 == 0 ? "white_concrete" : "red_concrete";
            p.round.disc(0, 0, 0, r - 1.05, y, y, of(y == 2 ? "polished_andesite" : SitePen.AIR));
            p.round.disc(0, 0, r - 1, r, y, y, of(band));
        }
        for (int y = 8; y <= 23; y += 5) {
            int side = (y - 8) / 5 % 4, at = 4;
            int x = side == 0 ? at : side == 2 ? -at : 0, z = side == 1 ? at : side == 3 ? -at : 0;
            p.box(x - (z == 0 ? 1 : 0), y, z - (x == 0 ? 1 : 0), x + (z == 0 ? 1 : 0), y + 1, z + (x == 0 ? 1 : 0), (a, b, c) -> Math.hypot(a, c) > 3.4 ? "light_blue_stained_glass" : null);
        }
        p.clear(0, 3, -6, 0, 4, -4);
        p.door(0, 3, -5, "spruce_door", "south", "left");
        p.box(-1, 5, -6, 1, 5, -6, "red_nether_brick_slab[type=top]");
        // Galería y sala de la luz.
        p.round.disc(0, 0, 0, 6.4, 28, 28, of("polished_andesite"));
        p.round.disc(0, 0, 5.4, 6.4, 27, 27, of("stone_brick_slab[type=top]"));
        p.round.disc(0, 0, 5.5, 6.4, 29, 29, of("iron_bars"));
        p.round.disc(0, 0, 2.9, 3.9, 29, 33, (x, y, z) -> y == 29 ? "red_concrete" : (Math.abs(x) == 3 && Math.abs(z) >= 1 && Math.abs(z) == 2) || (Math.abs(z) == 3 && Math.abs(x) == 2) ? "red_concrete" : "light_blue_stained_glass");
        p.clear(-1, 29, -4, 1, 31, -3);
        p.round.disc(0, 0, 0, 4.8, 34, 34, of("red_nether_bricks"));
        p.cone(0, 0, 4.2, 35, 5, of("red_nether_bricks", "red_nether_bricks", "nether_bricks"));
        p.set(0, 40, 0, "lightning_rod");
        p.post(2, 2, 29, 29, "polished_andesite");
        p.spiral(-2, -2, 5, 3, 28, "spruce_stairs", "spruce_planks");
        p.post(0, 0, 3, 28, "stripped_spruce_log");
        p.post(0, 0, 29, 30, "polished_andesite");
        p.box(-1, 31, -1, 1, 32, 1, (x, y, z) -> Math.abs(x) + Math.abs(z) <= 1 ? "sea_lantern" : null);
        for (int y = 9; y <= 24; y += 5) p.set(1, y, 0, "wall_torch[facing=east]");
        // Casa del farero.
        p.box(5, -1, -2, 12, 2, 6, of("cobblestone", "stone_bricks", "cobblestone"));
        p.box(6, 2, -1, 11, 2, 5, "spruce_planks");
        Kit.shell(p, new Kit.Look("cobblestone", "spruce_log", "white_terracotta", "stripped_spruce_log", "light_blue_stained_glass_pane", "red_terracotta", null), 5, 3, -2, 12, 6, 6, 4);
        for (int x = 5; x <= 12; x++) for (int z = -3; z <= 7; z += 10) p.set(x, 4, z, SitePen.AIR);
        for (int z = -2; z <= 6; z++) p.set(13, 4, z, SitePen.AIR);
        p.gable(4, -3, 13, 7, 6, 1, true, "red_nether_brick_stairs", "spruce_stairs", "red_nether_brick_slab", of("white_terracotta"));
        p.clear(7, 3, -4, 9, 5, -2);
        p.door(8, 3, -2, "spruce_door", "south", "left");
        p.box(7, 2, -3, 9, 2, -3, stair("cobblestone_stairs", "south"));
        p.box(7, 1, -4, 9, 1, -4, stair("cobblestone_stairs", "south"));
        p.box(7, 1, -3, 9, 1, -3, "cobblestone");
        p.set(10, 3, 5, "red_bed[facing=east,part=foot]");
        p.set(11, 3, 5, "red_bed[facing=east,part=head]");
        p.set(6, 3, 5, "smoker[facing=north]");
        p.set(7, 3, 5, "barrel");
        p.set(11, 3, 0, "cartography_table");
        p.hang(8, 6, 2, 0, "lantern");
        // La pipa.
        p.round.tube(-11, 1.5, -8, 1.4, -11, 1.5, -2, 1.0, of("stripped_dark_oak_log[axis=z]"));
        p.round.tube(-11, 1.5, -2, 1.0, -11, 3.5, 2, 0.6, of("stripped_dark_oak_log[axis=z]"));
        p.round.disc(-11, -8, 0, 2.3, 1, 5, of("spruce_planks"));
        p.round.disc(-11, -8, 0, 1.3, 4, 5, of(SitePen.AIR));
        p.round.disc(-11, -8, 0, 1.3, 4, 4, of("campfire"));
        p.round.disc(-11, -8, 1.6, 2.3, 6, 6, of("gold_block"));
        p.npc(0, 3, -6, "morel", 180);
    }

    // ── Silva: la mansión de la montaña ───────────────────────────────────────

    private static final Paint DARK = of("deepslate_bricks", "deepslate_bricks", "deepslate_bricks", "polished_deepslate", "cracked_deepslate_bricks");

    /** Detrás de una puerta que pesa toneladas, una casa negra con agujas y árboles muertos. */
    static void manor(SitePen p) {
        p.yard(-14, -16, 14, -7, 9, (x, y, z) -> Math.abs(x) <= 1 ? "polished_deepslate" : SitePen.chance(x, y, z) < 0.4 ? "podzol" : SitePen.chance(z, y, x) < 0.3 ? "coarse_dirt" : "grass_block");
        // La puerta: tres hojas, cada una más pesada.
        p.box(-15, 0, -18, 15, 0, -16, DARK);
        p.box(-15, 1, -17, 15, 5, -17, (x, y, z) -> y == 5 ? (x & 1) == 0 ? "polished_deepslate_wall" : null : Math.abs(x) % 5 == 0 ? "polished_deepslate" : DARK.at(x, y, z));
        p.box(-6, 1, -18, 6, 10, -16, (x, y, z) -> {
            int ax = Math.abs(x);
            if (ax >= 5) return y <= 9 ? "polished_deepslate" : z == -17 ? "deepslate_tile_wall" : null;
            if (y >= 9) return y == 9 ? "polished_deepslate" : ax == 0 && z == -17 ? "polished_deepslate" : z == -17 ? "deepslate_tile_slab" : null;
            if (z != -17) return SitePen.AIR;
            int leaf = 2 + y / 4;
            return ax <= 1 && y <= 4 ? SitePen.AIR : ax > leaf ? "iron_block" : "chiseled_deepslate";
        });
        p.box(-4, 1, -17, 4, 8, -17, (x, y, z) -> Math.abs(x) <= 1 && y <= 4 ? SitePen.AIR : Math.abs(x) == 2 && y <= 5 || y == 5 && Math.abs(x) <= 2 ? "polished_blackstone" : Math.abs(x) == 4 || y == 8 ? "iron_block" : "gray_concrete");
        p.both(() -> {
            p.set(5, 7, -18, "soul_lantern");
            p.set(14, 6, -17, "soul_lantern");
            p.set(10, 6, -17, "soul_lantern");
            for (int z = -14; z <= -8; z += 3) Kit.lampPost(p, 2, z, "polished_blackstone_wall", "polished_blackstone_wall", "soul_lantern");
        });
        p.tree(-9, -12, 7, 1, "dark_oak_log", null);
        p.tree(8, -13, 6, -1, "dark_oak_log", null);
        p.tree(12, -10, 7, 0, "dark_oak_log", null);
        // La casa: un cuerpo alto, dos alas y dos torres.
        p.box(-14, 0, -6, 14, 1, 12, DARK);
        p.box(-13, 1, -5, 13, 1, 11, (x, y, z) -> (x + z & 1) == 0 ? "polished_blackstone" : "gray_concrete");
        p.room(-13, 1, -5, 13, 8, 11, UnlitWall.INSTANCE, (x, y, z) -> null);
        p.gable(-14, -6, 14, 12, 8, 1, true, "deepslate_tile_stairs", "polished_blackstone_stairs", "deepslate_tile_slab", DARK);
        p.box(-12, 9, -4, 12, 9, 10, (x, y, z) -> Math.floorMod(z, 5) == 3 ? "dark_oak_log[axis=x]" : null);
        // Fachada del centro, más alta y con el portal.
        p.box(-5, 1, -8, 5, 1, -6, DARK);
        p.walls(-5, 2, -8, 5, 15, 1, (x, y, z) -> {
            boolean corner = Math.abs(x) == 5 && (z == -8 || z == 1);
            boolean glass = z == -8 && Math.abs(x) <= 1 + (y < 12 ? 1 : 0) && y >= 8 && y <= 12 && Math.abs(x) != 3;
            return corner ? "polished_blackstone" : y == 15 || y == 7 ? "polished_deepslate" : glass ? "purple_stained_glass_pane" : DARK.at(x, y, z);
        });
        p.clear(-4, 2, -7, 4, 14, 0);
        p.clear(-4, 2, 1, 4, 7, 1);
        p.clear(-1, 2, -8, 1, 5, -8);
        p.both(() -> {
            p.box(2, 2, -9, 2, 6, -9, "polished_blackstone");
            p.set(1, 5, -8, eave("polished_blackstone_stairs", "east"));
            p.set(3, 4, -9, "soul_lantern");
            p.set(3, 3, -9, "polished_blackstone_wall");
            p.set(3, 2, -9, "polished_blackstone_wall");
            p.set(3, 1, -9, "polished_blackstone");
        });
        p.box(-2, 6, -9, 2, 6, -9, "polished_blackstone");
        for (int x = -1; x <= 1; x++) p.set(x, 1, -9, stair("polished_deepslate_stairs", "south"));
        p.gable(-6, -9, 6, 2, 15, 1, false, "deepslate_tile_stairs", "polished_blackstone_stairs", "deepslate_tiles", DARK);
        p.both(() -> {
            p.walls(11, 2, -9, 17, 18, -3, (x, y, z) -> (x == 11 || x == 17) && (z == -9 || z == -3) ? "polished_blackstone"
                    : (x == 14 || z == -6) && y % 6 >= 4 ? "purple_stained_glass_pane" : y == 18 ? "polished_deepslate" : DARK.at(x, y, z));
            p.box(11, 0, -9, 17, 1, -3, DARK);
            p.clear(12, 2, -8, 16, 17, -4);
            p.clear(11, 2, -4, 13, 4, -3);
            p.set(14, 9, -6, "soul_lantern");
        });
        p.spire(10, -10, 18, -2, 18, "deepslate_tile_stairs", "deepslate_tiles", "lightning_rod");
        p.spire(-18, -10, -10, -2, 18, "deepslate_tile_stairs", "deepslate_tiles", "lightning_rod");
        // Gran salón: alfombra, retratos, chimenea y el asiento del cabeza de familia.
        p.box(-1, 2, -7, 1, 2, 7, "purple_carpet");
        p.both(() -> {
            for (int z = 0; z <= 8; z += 4) p.post(5, z, 2, 8, "polished_blackstone");
            for (int z = -2; z <= 8; z += 5) p.set(12, 5, z, "black_wall_banner[facing=west]");
            Kit.table(p, 8, 11, 2, 3, "dark_oak_slab", "dark_oak_stairs");
            p.set(9, 3, 3, "candle[candles=3,lit=true]");
            p.hang(8, 9, 3, 1, "soul_lantern");
            p.set(12, 2, 10, "decorated_pot");
            p.box(7, 2, 10, 10, 4, 10, "bookshelf");
        });
        p.box(-3, 2, 8, 3, 2, 10, "polished_blackstone");
        for (int x = -3; x <= 3; x++) p.set(x, 2, 7, stair("polished_blackstone_stairs", "south"));
        p.set(0, 3, 9, stair("polished_blackstone_stairs", "south"));
        p.box(-1, 3, 10, 1, 6, 10, (x, y, z) -> x == 0 || y <= 5 ? "purple_wool" : null);
        p.both(() -> p.set(2, 3, 9, "soul_lantern"));
        p.npc(0, 3, 8, "silva", 180);
    }

    /** Muro de la mansión: pilares, zócalo y ventanas estrechas moradas. */
    private enum UnlitWall implements Paint {
        INSTANCE;

        @Override
        public String at(int x, int y, int z) {
            int along = Math.abs(x) == 13 ? Math.floorMod(z + 5, 4) : Math.abs(x) % 4;
            return along == (Math.abs(x) == 13 ? 0 : 1) ? "polished_blackstone" : y == 2 || y == 8 ? "polished_deepslate"
                    : along == (Math.abs(x) == 13 ? 2 : 3) && y >= 4 && y <= 6 ? "purple_stained_glass_pane" : DARK.at(x, y, z);
        }
    }

    // ── Kortopi: el templo por duplicado ──────────────────────────────────────

    private static final Paint RED = of("red_sandstone", "red_sandstone", "cut_red_sandstone", "smooth_red_sandstone");

    /** Una pirámide de las tierras rojas donde todo está dos veces: dos tronos, dos estatuas, dos cofres. Solo una mitad es la de verdad. */
    static void temple(SitePen p) {
        p.yard(-4, -16, 4, -12, 7, (x, y, z) -> Math.abs(x) <= 1 ? "cut_red_sandstone" : "red_sand");
        Paint band = (x, y, z) -> switch (y % 6) {
            case 1 -> "orange_terracotta";
            case 3 -> "brown_terracotta";
            case 5 -> "yellow_terracotta";
            default -> RED.at(x, y, z);
        };
        for (int tier = 0; tier < 5; tier++) {
            int r = 13 - tier * 2, y = tier * 3;
            p.box(-r, y == 0 ? -1 : y, -r, r, y + 3, r, band);
            p.walls(-r, y + 3, -r, r, y + 3, r, of("smooth_red_sandstone"));
            p.both(() -> {
                p.set(r, y + 4, -r, "red_sandstone_wall");
                p.set(r, y + 4, r, "red_sandstone_wall");
            });
        }
        // Remate: un templete con dos fuegos.
        p.box(-3, 16, -3, 3, 16, 3, "smooth_red_sandstone");
        p.both(() -> {
            p.post(3, -3, 16, 19, "chiseled_red_sandstone");
            p.post(3, 3, 16, 19, "chiseled_red_sandstone");
            p.set(1, 17, 0, "campfire");
        });
        p.box(-4, 20, -4, 4, 20, 4, (x, y, z) -> Math.max(Math.abs(x), Math.abs(z)) == 4 ? "red_sandstone_slab" : "smooth_red_sandstone");
        p.box(-2, 21, -2, 2, 21, 2, "red_sandstone_slab");
        // Entrada entre dos estatuas iguales.
        p.box(-3, 1, -15, 3, 6, -11, (x, y, z) -> Math.abs(x) <= 1 && y <= 4 ? SitePen.AIR : Math.abs(x) == 3 || y == 6 ? "chiseled_red_sandstone" : y == 5 && Math.abs(x) <= 1 ? "cut_red_sandstone" : RED.at(x, y, z));
        p.both(() -> {
            p.box(5, 1, -15, 7, 1, -13, "smooth_red_sandstone");
            p.box(5, 2, -14, 7, 5, -14, (x, y, z) -> y == 5 || x == 6 || y == 3 ? "terracotta" : null);
            p.set(6, 6, -14, "orange_terracotta");
            p.set(6, 7, -14, "gold_block");
            p.set(4, 1, -16, "red_sandstone_wall");
            p.set(4, 2, -16, "lantern");
        });
        // La sala.
        p.clear(-9, 1, -9, 9, 5, 9);
        p.clear(-7, 6, -7, 7, 8, 7);
        p.clear(-1, 1, -12, 1, 4, -9);
        p.box(-9, 0, -9, 9, 0, 9, (x, y, z) -> x == 0 ? "gold_block" : (Math.abs(x) + Math.floorMod(z, 2) & 1) == 0 ? "smooth_red_sandstone" : "orange_terracotta");
        p.both(() -> {
            for (int z = -6; z <= 6; z += 4) {
                p.post(6, z, 1, 8, "chiseled_red_sandstone");
                p.set(5, 5, z, "lantern[hanging=true]");
                p.set(5, 6, z, "red_sandstone_wall");
            }
            // Un trono a cada lado, iguales hasta el último clavo.
            p.box(2, 1, 6, 5, 1, 8, "smooth_red_sandstone");
            for (int x = 2; x <= 5; x++) p.set(x, 1, 5, stair("smooth_red_sandstone_stairs", "south"));
            p.set(3, 2, 7, stair("smooth_red_sandstone_stairs", "south"));
            p.box(3, 2, 8, 3, 4, 8, "gold_block");
            p.set(2, 2, 8, "chiseled_red_sandstone");
            p.set(4, 2, 8, "chiseled_red_sandstone");
            // Lo que ha ido copiando.
            for (int z = -5; z <= 3; z += 4) {
                p.set(8, 1, z, "red_sandstone_wall");
                p.set(8, 2, z, z == -5 ? "decorated_pot" : z == -1 ? "carved_pumpkin[facing=west]" : "gold_block");
            }
            p.set(8, 1, 8, "barrel[facing=up]");
            p.set(8, 1, -8, "bookshelf");
        });
        p.npc(0, 1, 2, "kortopi", 180);
    }

    // ── Ging: la torre del viento ─────────────────────────────────────────────

    /** Altísima y torcida de tanto añadirle cosas: aspas, balcones y, arriba del todo, un cuarto lleno de mapas. */
    static void windTower(SitePen p) {
        Paint rough = of("cobblestone", "stone_bricks", "stone_bricks", "andesite", "mossy_cobblestone");
        p.box(-7, 0, -7, 7, 0, 7, (x, y, z) -> Math.hypot(x, z) < 8 ? rough.at(x, y, z) : null);
        p.clear(-6, 1, -9, 6, 4, -6);
        p.box(-1, 0, -13, 1, 0, -7, Kit.PATH);
        p.clear(-1, 1, -13, 1, 4, -6);
        for (int y = 1; y <= 42; y++) {
            boolean foot = y <= 3;
            int r = foot ? 5 : 4;
            Paint wall = y % 14 == 0 ? of("polished_andesite") : y < 28 ? rough : (x, h, z) -> Math.abs(x) == 4 && Math.abs(z) == 4 ? "stripped_oak_log" : h % 5 == 0 ? "stripped_oak_log[axis=" + (Math.abs(z) == 4 ? "x" : "z") + "]" : "white_terracotta";
            p.walls(-r, y, -r, r, y, r, wall);
            if (foot) p.walls(-4, y, -4, 4, y, 4, wall);
            p.clear(-3, y, -3, 3, y, 3);
        }
        for (int x = -5; x <= 5; x += 10) for (int z = -5; z <= 5; z += 10) p.post(x, z, 1, 7, "cobblestone");
        // Ventanas y balcones que se van alternando.
        for (int y = 7; y <= 37; y += 6) {
            int side = y / 6 % 4;
            int dx = side == 0 ? 1 : side == 2 ? -1 : 0, dz = side == 1 ? 1 : side == 3 ? -1 : 0;
            p.box(dx * 4 - Math.abs(dz), y, dz * 4 - Math.abs(dx), dx * 4 + Math.abs(dz), y + 1, dz * 4 + Math.abs(dx), "glass_pane");
            p.box(dx * 5 - 2 * Math.abs(dz), y - 2, dz * 5 - 2 * Math.abs(dx), dx * 5 + 2 * Math.abs(dz), y - 2, dz * 5 + 2 * Math.abs(dx), "oak_slab[type=top]");
            p.set(dx * 5 + dz * 2, y - 1, dz * 5 + dx * 2, "lantern");
            p.box(dx * 5 - Math.abs(dz), y - 1, dz * 5 - Math.abs(dx), dx * 5 + Math.abs(dz), y - 1, dz * 5 + Math.abs(dx), (x, h, z) -> SitePen.chance(x, h, z) < 0.6 ? "potted_fern" : null);
        }
        p.clear(-1, 1, -5, 1, 3, -4);
        p.box(-1, 4, -5, 1, 4, -5, stair("cobblestone_stairs", "south"));
        // El cuarto de arriba, más ancho que la torre.
        p.box(-6, 41, -6, 6, 41, 6, "oak_planks");
        p.walls(-6, 40, -6, 6, 40, 6, (x, y, z) -> Math.floorMod(x + z, 3) == 0 ? "stripped_oak_log" : null);
        Kit.shell(p, new Kit.Look("oak_planks", "oak_log", "white_terracotta", "stripped_oak_log", "glass_pane", "spruce_trapdoor", null), -6, 42, -6, 6, 46, 6, 4);
        p.hip(-7, -7, 7, 7, 46, "spruce_stairs", "spruce_planks", 99);
        p.set(0, 54, 0, "lightning_rod");
        p.spiral(-3, -3, 7, 1, 41, "oak_stairs", "oak_planks");
        p.post(0, 0, 1, 40, "stripped_oak_log");
        for (int y = 5; y <= 38; y += 6) p.set(0, y, 1, "wall_torch[facing=south]");
        // Aspas, en la cara del norte.
        p.box(0, 34, -8, 0, 34, -5, "stripped_oak_log[axis=z]");
        for (int arm = 0; arm < 4; arm++) {
            double a = Math.PI / 4 + arm * Math.PI / 2, cx = Math.cos(a), cy = Math.sin(a);
            p.round.tube(0, 34, -8, 0.55, cx * 12, 34 + cy * 12, -8, 0.55, of("stripped_spruce_log"));
            for (double t = 3; t <= 11.5; t += 0.5) for (double w = 0.8; w <= 3; w += 0.5) {
                p.set((int) Math.round(cx * t - cy * w), (int) Math.round(34 + cy * t + cx * w), -8, "white_wool");
            }
        }
        p.set(0, 34, -9, "spruce_planks");
        // Mapas, libros y la cama sin hacer.
        p.set(5, 42, 5, "cartography_table");
        p.set(4, 42, 5, "crafting_table");
        p.box(1, 42, 5, 3, 43, 5, "bookshelf");
        p.set(-5, 42, 4, "red_bed[facing=south,part=foot]");
        p.set(-5, 42, 5, "red_bed[facing=south,part=head]");
        p.set(5, 42, 0, "lectern[facing=west]");
        p.set(5, 42, -5, "barrel[facing=up]");
        p.set(5, 43, -5, "lantern");
        p.box(3, 42, 1, 4, 42, 3, "green_carpet");
        p.hang(3, 48, 2, 1, "lantern");
        // Abajo, un campamento que nadie recogió.
        p.set(5, 1, -9, "campfire");
        p.box(4, 1, -11, 6, 1, -11, "stripped_oak_log[axis=x]");
        for (int x = -9; x <= -5; x++) {
            int h = 3 - Math.abs(x + 7);
            p.box(x, 1, -11, x, Math.max(1, h), -8, (a, y, z) -> y == Math.max(1, h) ? "orange_wool" : null);
        }
        p.npc(3, 42, 2, "ging", 180);
    }
}
