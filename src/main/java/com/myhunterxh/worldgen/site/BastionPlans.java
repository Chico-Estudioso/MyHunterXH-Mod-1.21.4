package com.myhunterxh.worldgen.site;

import com.myhunterxh.dimension.continent.Brush.Paint;
import com.myhunterxh.worldgen.site.Kit.Look;
import com.myhunterxh.worldgen.site.SitePen.Loot;

import static com.myhunterxh.worldgen.site.SitePen.eave;
import static com.myhunterxh.worldgen.site.SitePen.of;
import static com.myhunterxh.worldgen.site.SitePen.stair;
import static com.myhunterxh.worldgen.site.SitePen.top;

/**
 * Los lugares grandes con guarnición. A la gente no la nombra el plano: dice su puesto ({@code post} de guardia, {@code watch} en alto,
 * {@code walk} de ronda, {@code fire} descansando, {@code lead} quien manda) y su zona, que es quien se entera a la vez.
 */
final class BastionPlans {

    private static final Paint WALL = of("deepslate_bricks", "deepslate_bricks", "deepslate_bricks", "deepslate_bricks", "deepslate_bricks", "cracked_deepslate_bricks", "deepslate_tiles");
    private static final Paint FOOT = of("cobbled_deepslate", "polished_deepslate", "cobbled_deepslate", "blackstone");
    private static final Paint COURT = of("polished_andesite", "stone", "andesite", "gravel", "stone", "cobblestone");
    private static final Paint DAMP = of("stone_bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks", "mossy_cobblestone");
    private static final Look HOUSE = new Look("polished_blackstone_bricks", "dark_oak_log", "white_terracotta", "stripped_dark_oak_log", "red_stained_glass_pane", "dark_oak_trapdoor", "dark_oak_slab");
    private static final Look BARN = new Look("cobbled_deepslate", "dark_oak_log", "spruce_planks", "stripped_dark_oak_log", "black_stained_glass_pane", null, null);

    private BastionPlans() {}

    // ── La fortaleza ──────────────────────────────────────────────────────────

    /** Muralla con cuatro torres, patio, y la mansión de la familia al fondo. Debajo, un sótano al que también se llega por el desagüe. */
    static void fortress(SitePen p) {
        p.yard(-31, -31, 31, 31, 6, (x, y, z) -> SitePen.chance(x, y, z) < 0.18 ? "coarse_dirt" : "grass_block");
        p.box(-3, 0, -36, 3, 0, -29, (x, y, z) -> SitePen.chance(x, y, z) < 0.12 * (-28 - z) - 0.4 ? null : Kit.PATH.at(x, y, z));
        p.box(-26, 0, -26, 26, 0, 26, COURT);
        rampart(p);
        for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2) tower(p, 26 * x, 26 * z, z > 0 ? 17 : 14);
        gate(p);
        court(p);
        house(p);
        cellar(p);
        garrison(p);
    }

    /** Cuatro lienzos de tres bloques de grueso, con paso de ronda por arriba. */
    private static void rampart(SitePen p) {
        int r = 26, high = 9;
        for (int i = -r; i <= r; i++) for (int side = 0; side < 4; side++) {
            for (int d = -1; d <= 1; d++) for (int y = -2; y <= high; y++) on(p, side, i, r + d, y, y <= 1 ? FOOT : y == high ? of("polished_deepslate") : WALL);
            boolean rib = Math.floorMod(i, 7) == 0;
            if (rib) {
                for (int y = -1; y <= 6; y++) on(p, side, i, r + 2, y, y <= 1 ? FOOT : of("polished_deepslate"));
                on(p, side, i, r + 2, 7, of(stair("deepslate_brick_stairs", inward(side))));
            }
            on(p, side, i, r + 2, high, of(eave("deepslate_brick_stairs", inward(side))));
            on(p, side, i, r + 2, high + 1, of("deepslate_bricks"));
            on(p, side, i, r + 2, high + 2, of(Math.floorMod(i, 3) == 0 ? "deepslate_brick_slab" : "deepslate_bricks"));
            // Por dentro, una barandilla con farolillos.
            on(p, side, i, r - 1, high + 1, of(Math.floorMod(i, 9) == 0 ? "polished_blackstone_wall" : "dark_oak_fence"));
            if (Math.floorMod(i, 9) == 0) on(p, side, i, r - 1, high + 2, of("lantern"));
        }
        // Dos escaleras de piedra suben desde el patio, pegadas al muro de la entrada.
        p.both(() -> {
            for (int i = 0; i <= high; i++) {
                int x = 9 + i;
                for (int z = -24; z <= -23; z++) {
                    if (i < high) p.set(x, i + 1, z, stair("deepslate_brick_stairs", "east"));
                    if (i > 0) p.box(x, 1, z, x, i, z, WALL);
                }
                p.clear(x, i + 2, -24, x, i + 4, -23);
            }
            p.box(18, high, -25, 21, high, -23, "polished_deepslate");
            p.clear(18, high + 1, -25, 20, high + 3, -23);
            p.box(18, high - 1, -24, 21, high - 1, -23, WALL);
        });
    }

    private static String inward(int side) { return new String[] {"south", "west", "north", "east"}[side]; }

    /** Un bloque de un lienzo: {@code i} a lo largo, {@code far} hacia fuera. Lados: norte, este, sur y oeste. */
    private static void on(SitePen p, int side, int i, int far, int y, Paint paint) {
        int x = side == 1 ? far : side == 3 ? -far : i, z = side == 0 ? -far : side == 2 ? far : i;
        p.set(x, y, z, paint.at(x, y, z));
    }

    /** Torre redonda con tejado de aguja. Se entra desde el paso de ronda. */
    private static void tower(SitePen p, int cx, int cz, int high) {
        p.round.disc(cx, cz, 0, 5.4, -2, 1, FOOT);
        p.round.disc(cx, cz, 0, 4.6, 2, high, WALL);
        p.round.disc(cx, cz, 0, 5.4, 8, 8, of("polished_deepslate"));
        p.round.disc(cx, cz, 0, 3.4, 10, high, of(SitePen.AIR));
        p.round.disc(cx, cz, 0, 3.4, 9, 9, of("dark_oak_planks"));
        // Los dos arcos que dan al paso de ronda.
        int sx = -Integer.signum(cx), sz = -Integer.signum(cz);
        p.clear(Math.min(cx + sx * 3, cx + sx * 6), 10, cz - 0, Math.max(cx + sx * 3, cx + sx * 6), 12, cz);
        p.clear(cx, 10, Math.min(cz + sz * 3, cz + sz * 6), cx, 12, Math.max(cz + sz * 3, cz + sz * 6));
        for (int y = 12; y < high - 1; y += 1) for (int[] d : new int[][] {{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) {
            if (y == 12 && (d[0] == 4 * sx || d[1] == 4 * sz)) continue;
            p.set(cx + d[0], y, cz + d[1], "iron_bars");
        }
        p.round.disc(cx, cz, 0, 6.4, high + 1, high + 1, of("polished_blackstone_bricks"));
        p.cone(cx, cz, 6.2, high + 2, 12, of("deepslate_tiles", "deepslate_tiles", "deepslate_tiles", "polished_blackstone_bricks"));
        p.post(cx, cz, high + 14, high + 15, "lightning_rod");
        p.set(cx, high, cz, "lantern[hanging=true]");
        p.set(cx - sx * 2, 10, cz - sz * 2, "barrel[facing=up]");
    }

    private static void gate(SitePen p) {
        p.box(-8, -2, -31, 8, 13, -23, WALL);
        p.box(-8, -2, -31, 8, 1, -23, FOOT);
        p.box(-3, 0, -32, 3, 0, -22, Kit.PATH);
        p.clear(-3, 1, -31, 3, 6, -23);
        p.both(() -> {
            for (int z = -31; z <= -23; z += 4) {
                p.box(3, 1, z, 3, 5, z, "polished_blackstone");
                p.set(2, 6, z, eave("polished_blackstone_stairs", "east"));
                p.set(3, 6, z, "polished_blackstone");
            }
            // Dos cubos que flanquean la puerta.
            p.round.disc(8, -31, 0, 3.4, -2, 1, FOOT);
            p.round.disc(8, -31, 0, 2.6, 2, 16, WALL);
            p.round.disc(8, -31, 0, 3.4, 13, 13, of("polished_deepslate"));
            p.cone(8, -31, 3.8, 17, 8, of("deepslate_tiles"));
            p.set(8, 25, -31, "lightning_rod");
            p.set(5, 5, -32, "lantern");
            p.set(5, 4, -32, "polished_blackstone_wall");
            p.set(5, 3, -32, "polished_blackstone_wall");
            p.set(5, 2, -32, "polished_blackstone");
            p.box(4, 9, -32, 4, 9, -32, "red_wall_banner[facing=north]");
            // Cuerpo de guardia a cada lado del paso.
            p.clear(4, 1, -29, 7, 4, -25);
            p.box(4, 1, -29, 4, 4, -28, WALL);
            p.box(4, 1, -26, 4, 4, -25, WALL);
            p.set(4, 4, -27, "polished_blackstone");
            p.box(7, 1, -29, 7, 2, -29, "barrel[facing=up]");
            p.box(7, 1, -25, 7, 1, -26, "dark_oak_slab[type=top]");
            p.set(7, 2, -25, "candle[candles=2,lit=true]");
            p.set(6, 4, -27, "lantern[hanging=true]");
        });
        p.box(-3, 6, -30, 3, 7, -30, "iron_bars"); // el rastrillo, levantado
        // Sala sobre la puerta, abierta al paso de ronda.
        p.box(-7, 9, -30, 7, 9, -24, "dark_oak_planks");
        p.clear(-7, 10, -29, 7, 12, -24);
        p.clear(-8, 10, -27, 8, 12, -25);
        for (int x = -4; x <= 4; x += 4) p.box(x, 10, -31, x, 11, -31, "iron_bars");
        p.box(-1, 10, -29, 1, 10, -29, "dark_oak_fence");
        p.box(-1, 11, -29, 1, 11, -29, "gray_carpet");
        p.set(0, 12, -27, "lantern[hanging=true]");
        p.box(-7, 10, -24, -5, 10, -24, "barrel[facing=up]");
        int peak = p.hip(-10, -33, 10, -21, 14, "deepslate_tile_stairs", "deepslate_tiles", 5);
        p.box(-5, peak + 1, -27, 5, peak + 1, -27, "deepslate_tile_wall");
    }

    private static void court(SitePen p) {
        p.box(-2, 0, -22, 2, 0, 0, "polished_blackstone");
        Kit.fountain(p, 0, -13, 4, "polished_blackstone_bricks", "polished_blackstone_slab");
        p.both(() -> {
            for (int z = -20; z <= -4; z += 8) Kit.lampPost(p, 6, z, "polished_blackstone", "polished_blackstone_wall", "lantern");
        });
        // Al oeste, las cuadras; al este, el taller donde se guarda lo que entra.
        p.box(-24, 0, -14, -17, 0, 6, "coarse_dirt");
        for (int z = -14; z <= 6; z += 5) {
            p.post(-17, z, 1, 4, "dark_oak_log");
            if (z < 6) p.box(-24, 1, z, -18, 1, z, "dark_oak_fence");
        }
        p.box(-24, 1, 6, -18, 1, 6, "dark_oak_fence");
        p.box(-24, 5, -15, -15, 7, 7, (x, y, z) -> y == 5 + (-15 - x) / 4 ? (-15 - x) % 4 < 2 ? "deepslate_tile_slab" : top("deepslate_tile_slab") : null);
        for (int z = -12; z <= 3; z += 5) {
            p.box(-24, 1, z, -24, 1, z + 1, "hay_block");
            p.set(-23, 1, z + 2, "water_cauldron[level=3]");
        }
        Kit.shell(p, BARN, 15, 1, -13, 24, 5, 3, 4);
        p.box(16, 0, -12, 23, 0, 2, "spruce_planks");
        p.gable(14, -14, 25, 4, 5, 1, false, "deepslate_tile_stairs", "dark_oak_stairs", "deepslate_tile_slab", of("spruce_planks"));
        p.clear(15, 1, -7, 15, 3, -4);
        for (int z = -8; z <= -3; z += 5) p.box(14, 1, z, 14, 3, z, "dark_oak_log");
        p.box(14, 4, -8, 14, 4, -3, "stripped_dark_oak_log[axis=z]");
        for (int z = -11; z <= 1; z += 3) p.box(21, 1, z, 23, SitePen.chance(z, 1, 4) < 0.5 ? 2 : 1, z + 1, "barrel[facing=up]");
        p.set(17, 1, 1, "smithing_table");
        p.set(18, 1, 1, "anvil");
        p.hang(19, 6, -5, 1, "lantern");
        p.chest(22, 1, -12, "south", Loot.SUPPLIES);
        // Un carro a medio descargar.
        p.box(8, 1, -9, 10, 1, -7, top("spruce_slab"));
        p.box(9, 2, -9, 10, 2, -8, "barrel[facing=up]");
        for (int x = 7; x <= 11; x += 4) p.box(x, 1, -8, x, 1, -8, "dark_oak_trapdoor[open=true,facing=" + (x < 9 ? "west" : "east") + "]");
    }

    /** La mansión: dos plantas, un cuerpo adelantado con el portal y dos alas. */
    private static void house(SitePen p) {
        p.box(-17, -1, 2, 17, 0, 22, "polished_blackstone_bricks");
        p.box(-16, 0, 3, 16, 0, 21, (x, y, z) -> (x + z & 1) == 0 ? "polished_blackstone" : "polished_deepslate");
        Kit.shell(p, HOUSE, -16, 1, 4, 16, 6, 21, 4);
        p.box(-15, 6, 5, 15, 6, 20, "dark_oak_planks");
        Kit.shell(p, HOUSE, -16, 7, 4, 16, 11, 21, 4);
        p.gable(-17, 3, 17, 22, 11, 1, true, "deepslate_tile_stairs", "polished_blackstone_brick_stairs", "deepslate_tile_slab", of("white_terracotta"));
        // El cuerpo del centro.
        p.box(-6, 0, 0, 6, 0, 4, "polished_blackstone");
        Kit.shell(p, HOUSE, -6, 1, 1, 6, 6, 8, 3);
        Kit.shell(p, HOUSE, -6, 7, 1, 6, 13, 8, 3);
        p.clear(-5, 1, 2, 5, 5, 8);
        p.clear(-5, 7, 2, 5, 12, 8);
        p.box(-5, 6, 2, 5, 6, 8, "dark_oak_planks");
        p.gable(-7, 0, 7, 9, 13, 1, false, "deepslate_tile_stairs", "polished_blackstone_brick_stairs", "deepslate_tiles", of("white_terracotta"));
        p.box(-1, 15, 1, 1, 16, 1, "red_stained_glass_pane");
        p.clear(-1, 1, 1, 1, 4, 1);
        p.both(() -> {
            p.box(2, 1, 0, 2, 5, 0, "polished_blackstone");
            p.box(5, 1, -2, 5, 5, -2, "polished_blackstone_wall");
            p.set(3, 4, 0, "lantern");
            p.set(3, 3, 0, "polished_blackstone_wall");
            p.set(3, 2, 0, "polished_blackstone_wall");
            p.set(3, 1, 0, "polished_blackstone");
            p.set(4, 11, 0, "red_wall_banner[facing=north]");
            Kit.hedge(p, 8, 3, 15, 3, 1, "dark_oak_leaves");
        });
        p.box(-6, 6, -3, 6, 6, 0, (x, y, z) -> z == -3 || Math.abs(x) == 6 ? "polished_blackstone" : "dark_oak_planks");
        p.box(-6, 7, -3, 6, 7, -3, "polished_blackstone_wall");
        p.box(-6, 7, -2, -6, 7, 0, "polished_blackstone_wall");
        p.box(6, 7, -2, 6, 7, 0, "polished_blackstone_wall");
        p.clear(-1, 7, 1, 1, 9, 1);
        p.box(-3, 0, -4, 3, 0, 0, "polished_blackstone");
        Kit.chimney(p, 13, 12, 12, 23, "polished_blackstone_bricks");
        Kit.chimney(p, -13, 12, 12, 23, "polished_blackstone_bricks");
        // Dentro: vestíbulo con la escalera al fondo, comedor al este y biblioteca al oeste.
        p.box(-1, 1, 2, 1, 1, 13, "red_carpet");
        p.box(-7, 1, 9, -7, 5, 20, HOUSE.fill());
        p.box(7, 1, 9, 7, 5, 20, HOUSE.fill());
        p.box(-7, 1, 5, -7, 5, 8, HOUSE.fill());
        p.box(7, 1, 5, 7, 5, 8, HOUSE.fill());
        p.clear(-7, 1, 11, -7, 3, 13);
        p.clear(7, 1, 11, 7, 3, 13);
        for (int i = 0; i < 6; i++) {
            p.box(-1, i + 1, 14 + i, 1, i + 1, 14 + i, stair("dark_oak_stairs", "south"));
            if (i > 0) p.box(-1, 1, 14 + i, 1, i, 14 + i, "dark_oak_planks");
            p.clear(-1, i + 2, 14 + i, 1, Math.max(i + 4, 9), 14 + i);
        }
        p.box(-2, 7, 14, -2, 7, 18, "dark_oak_fence");
        p.box(2, 7, 14, 2, 7, 18, "dark_oak_fence");
        p.box(-2, 7, 13, 2, 7, 13, "dark_oak_fence");
        for (int x = -12; x <= 12; x += 12) p.hang(x, 6, 11, 0, "lantern");
        p.box(10, 1, 9, 13, 1, 16, (x, y, z) -> x == 11 || x == 12 ? top("dark_oak_slab") : z % 2 == 0 ? stair("dark_oak_stairs", x == 10 ? "west" : "east") : null);
        p.set(11, 2, 11, "candle[candles=3,lit=true]");
        p.set(12, 2, 15, "candle[candles=3,lit=true]");
        p.box(-15, 1, 20, -9, 4, 20, "bookshelf");
        p.box(-15, 1, 5, -9, 4, 5, (x, y, z) -> x % 4 == 0 ? null : "bookshelf");
        p.set(-12, 1, 12, "lectern[facing=north]");
        p.set(-10, 1, 9, stair("dark_oak_stairs", "south"));
        // Arriba, el despacho de quien manda, sobre la entrada.
        for (int x = -12; x <= 12; x += 12) p.hang(x, 12, 12, 0, "lantern");
        p.box(-3, 7, 4, 3, 7, 6, "red_carpet");
        p.box(-2, 7, 9, 2, 7, 9, top("dark_oak_slab"));
        p.set(0, 7, 10, stair("dark_oak_stairs", "south"));
        p.set(1, 8, 9, "candle[candles=2,lit=true]");
        p.set(-15, 7, 6, "red_bed[facing=west,part=head]");
        p.set(-14, 7, 6, "red_bed[facing=west,part=foot]");
        p.set(15, 7, 6, "red_bed[facing=east,part=head]");
        p.set(14, 7, 6, "red_bed[facing=east,part=foot]");
        p.box(8, 7, 20, 14, 8, 20, (x, y, z) -> x % 3 == 0 ? null : "bookshelf");
        p.chest(4, 7, 3, "west", Loot.CAMP);
        p.set(-4, 7, 3, "decorated_pot");
    }

    /** El sótano: celdas, la bodega y la cámara. Se baja por la biblioteca, o se llega por el desagüe. */
    private static void cellar(SitePen p) {
        p.box(-16, -8, 5, 16, -2, 21, DAMP);
        p.box(-15, -8, 6, 15, -8, 20, of("polished_deepslate", "polished_deepslate", "cobbled_deepslate"));
        p.clear(-15, -7, 6, 15, -3, 20);
        for (int x = -10; x <= 10; x += 5) for (int z = 10; z <= 16; z += 6) {
            p.post(x, z, -7, -4, "polished_blackstone_bricks");
            p.set(x, -3, z, "chiseled_polished_blackstone");
            p.set(x + 1, -4, z, "polished_blackstone_wall");
            p.set(x + 1, -5, z, "lantern[hanging=true]");
        }
        // Escalera desde la biblioteca.
        for (int i = 0; i < 8; i++) {
            int z = 7 + i;
            p.box(-15, -7, z, -14, -i, z, DAMP);
            p.box(-15, -i, z, -14, -i, z, stair("deepslate_brick_stairs", "north"));
            p.clear(-15, 1 - i, z, -14, Math.max(3 - i, 0), z);
            if (i > 0) p.set(-13, 1, z, "dark_oak_fence");
        }
        p.box(-15, 1, 15, -13, 1, 15, "dark_oak_fence");
        // Dos celdas al norte.
        for (int x = -10; x <= 0; x += 5) p.box(x, -7, 6, x, -3, 9, DAMP);
        p.box(-9, -7, 9, -1, -3, 9, (x, y, z) -> x == -5 ? null : "iron_bars");
        p.clear(-3, -7, 9, -3, -6, 9);
        p.set(-8, -7, 6, "hay_block");
        p.set(-2, -7, 6, "hay_block");
        p.set(-9, -5, 6, "chain");
        // La bodega.
        for (int z = 18; z <= 20; z += 2) p.box(-8, -7, z, 4, z == 18 ? -7 : -6, z, (x, y, w) -> x % 4 == 0 ? null : "barrel[facing=" + (w == 18 ? "up" : "north") + "]");
        // La cámara: muros de piedra negra, una reja abierta y, dentro, lo que la familia no enseña a nadie.
        p.box(6, -7, 6, 6, -3, 20, (x, y, z) -> z >= 12 && z <= 14 ? null : "polished_blackstone_bricks");
        p.box(6, -4, 12, 6, -3, 14, "iron_bars");
        p.set(14, -7, 19, "myhunterxh:jenny_vault");
        p.box(12, -7, 6, 15, -6, 6, "barrel[facing=south]");
        p.box(14, -7, 11, 15, -7, 15, "polished_blackstone");
        p.chest(14, -6, 13, "west", Loot.VEILED);
        p.set(14, -6, 11, "gold_block");
        p.set(15, -6, 15, "candle[candles=4,lit=true]");
        p.box(15, -4, 12, 15, -3, 14, "red_wool");
        // El desagüe: sale fuera de la muralla, entre la maleza.
        p.box(-33, -9, 16, -16, -4, 20, DAMP);
        p.clear(-33, -7, 17, -16, -5, 19);
        p.box(-33, -8, 18, -17, -8, 18, "water");
        for (int x = -32; x <= -18; x += 7) p.set(x, -5, 17, "lantern[hanging=true]");
        for (int x = -31; x <= -17; x += 3) if (SitePen.chance(x, 1, 1) < 0.6) p.set(x, -5, 19, "cobweb");
        p.box(-37, -9, 16, -33, 0, 20, DAMP);
        p.clear(-36, -7, 17, -33, -5, 19);
        p.clear(-36, -4, 18, -35, 0, 19);
        p.box(-36, -7, 18, -36, 0, 18, "ladder[facing=east]");
        p.box(-37, 0, 16, -33, 0, 20, (x, y, z) -> x <= -35 && x >= -36 && z >= 18 && z <= 19 ? null : SitePen.chance(x, y, z) < 0.5 ? "mossy_cobblestone" : "grass_block");
        p.set(-35, 0, 19, "iron_bars");
        for (int[] at : new int[][] {{-37, 17}, {-37, 20}, {-34, 17}, {-33, 20}, {-34, 20}}) p.set(at[0], 1, at[1], "dark_oak_leaves[persistent=true]");
    }

    private static void garrison(SitePen p) {
        for (int s = -1; s <= 1; s += 2) {
            p.npc(4 * s, 1, -34, "post", "puerta", 180);
            p.npc(15 * s, 10, -26, "watch", "puerta", 180);
            p.npc(3 * s, 1, -3, "post", "patio", 180);
            p.npc(26 * s, 10, 4, "walk", "muralla", s > 0 ? 270 : 90);
        }
        p.npc(9, 1, -5, "fire", "patio", 180);
        p.npc(-9, 1, -11, "walk", "patio", 0);
        p.npc(9, 1, 12, "post", "casa", 90);
        p.npc(-9, 1, 13, "post", "casa", 270);
        p.npc(0, 7, 11, "lead", "casa", 180);
        p.npc(3, -7, 13, "post", "sotano", 90);
        p.npc(9, -7, 15, "post", "sotano", 90);
    }

    // ── El cuartel ────────────────────────────────────────────────────────────

    private static final Look HUT = new Look("stone_bricks", "stripped_spruce_log", "spruce_planks", "stripped_spruce_log", "glass_pane", "spruce_trapdoor", null);
    private static final Look KEEP = new Look("cobblestone", "stone_bricks", "stone_bricks", "stripped_spruce_log", "iron_bars", null, null);

    /** Empalizada con foso, patio de armas, dos barracones, la armería y la casa de mando. Por detrás, a la valla le falta un trozo. */
    static void barracks(SitePen p) {
        p.yard(-26, -26, 26, 26, 7, (x, y, z) -> SitePen.chance(x, y, z) < 0.25 ? "coarse_dirt" : "grass_block");
        p.box(-2, 0, -31, 2, 0, -20, (x, y, z) -> SitePen.chance(x, y, z) < 0.15 * (-24 - z) - 0.4 ? null : Kit.PATH.at(x, y, z));
        p.box(-9, 0, -20, 9, 0, 5, (x, y, z) -> Math.abs(x) == 9 || z == -20 || z == 5 ? "stone_bricks" : SitePen.chance(x, y, z) < 0.3 ? "coarse_dirt" : "gravel");
        fence(p);
        for (int x = -21; x <= 21; x += 42) lookout(p, x, -21);
        lookout(p, 21, 21);
        // Barracones a los lados.
        for (int s = -1; s <= 1; s += 2) hut(p, s);
        armoury(p);
        command(p);
        // Patio de armas: dianas, muñecos de paja y la bandera.
        for (int x = -6; x <= 6; x += 4) {
            p.set(x, 1, 3, "hay_block");
            p.set(x, 2, 3, "target");
        }
        for (int x = -6; x <= 6; x += 12) {
            p.post(x, -13, 1, 2, "spruce_fence");
            p.set(x, 3, -13, "carved_pumpkin[facing=north]");
        }
        p.box(-1, 0, -9, 1, 0, -7, "stone_bricks");
        p.set(0, 1, -8, "stone_brick_wall");
        p.post(0, -8, 2, 11, "spruce_fence");
        p.box(1, 9, -8, 4, 11, -8, (x, y, z) -> y == 10 ? "white_wool" : "green_wool");
        for (int x = -10; x <= 10; x += 20) for (int z = -18; z <= 4; z += 11) Kit.lampPost(p, x, z, "cobblestone_wall", "spruce_fence", "lantern");
        p.set(5, 1, -17, "campfire");
        for (int[] at : new int[][] {{5, -15}, {3, -17}, {7, -17}}) p.set(at[0], 1, at[1], "spruce_log[axis=" + (at[0] == 5 ? "x" : "z") + "]");
        // Quién hay.
        for (int s = -1; s <= 1; s += 2) {
            p.npc(4 * s, 1, -27, "post", "puerta", 180);
            p.npc(21 * s, 8, -21, "watch", "puerta", 180);
            p.npc(8 * s, 1, -2, "walk", "patio", 0);
        }
        p.npc(5, 1, -14, "fire", "patio", 180);
        p.npc(3, 1, -16, "fire", "patio", 270);
        p.npc(21, 8, 21, "watch", "fondo", 0);
        p.npc(17, 1, 13, "post", "fondo", 180);
        p.npc(-4, 1, 12, "post", "mando", 180);
        p.npc(3, 1, 17, "lead", "mando", 180);
    }

    private static void fence(SitePen p) {
        for (int i = -24; i <= 24; i++) for (int side = 0; side < 4; side++) {
            if (side == 0 && Math.abs(i) <= 2 || side == 2 && i >= -17 && i <= -15) continue;
            int tall = 4 + (int) (SitePen.chance(i, side, 5) * 1.6);
            for (int y = -1; y <= tall; y++) on(p, side, i, 24, y, of("spruce_log"));
            on(p, side, i, 24, tall + 1, of(Math.floorMod(i, 2) == 0 ? "spruce_fence" : SitePen.AIR));
            on(p, side, i, 23, 3, of(top("spruce_slab")));
            if (Math.floorMod(i, 6) == 0) for (int y = 1; y <= 2; y++) on(p, side, i, 23, y, of("spruce_fence"));
        }
        // El trozo que falta: troncos caídos y una lona mal puesta.
        p.box(-17, 1, 25, -15, 1, 25, "spruce_log[axis=x]");
        p.set(-14, 1, 25, "spruce_leaves[persistent=true]");
        p.set(-18, 1, 25, "spruce_leaves[persistent=true]");
        // Portón.
        p.both(() -> {
            p.box(3, -1, -25, 4, 7, -23, "stripped_spruce_log");
            p.set(3, 8, -24, "lantern");
            p.set(5, 4, -25, "green_wall_banner[facing=north]");
        });
        p.box(-4, 7, -24, 4, 7, -24, "stripped_spruce_log[axis=x]");
        p.box(-4, 6, -24, 4, 6, -24, "spruce_fence");
    }

    /** Torre de vigía de madera, con escalera de mano. */
    private static void lookout(SitePen p, int x, int z) {
        int in = -Integer.signum(z);
        for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) p.post(x + dx, z + dz, 0, 11, "stripped_spruce_log");
        p.box(x - 2, 7, z - 2, x + 2, 7, z + 2, "spruce_planks");
        p.walls(x - 3, 8, z - 3, x + 3, 8, z + 3, (a, b, c) -> "spruce_fence");
        p.walls(x - 3, 7, z - 3, x + 3, 7, z + 3, (a, b, c) -> top("spruce_slab"));
        p.hip(x - 3, z - 3, x + 3, z + 3, 12, "spruce_stairs", "spruce_planks", 99);
        for (int y = 3; y <= 5; y += 2) for (int d = -1; d <= 1; d++) {
            p.set(x + d, y, z - 2, "spruce_fence");
            p.set(x + d, y, z + 2, "spruce_fence");
        }
        p.post(x, z + in, 1, 6, "stripped_spruce_log");
        p.box(x, 1, z, x, 7, z, "ladder[facing=" + (in > 0 ? "north" : "south") + "]");
        p.set(x, 7, z + in, "spruce_planks");
        p.set(x + 1, 11, z + 1, "lantern[hanging=true]");
        p.set(x + 1, 12, z + 1, "spruce_planks");
    }

    private static void hut(SitePen p, int s) {
        int a = Math.min(s * 12, s * 21), b = Math.max(s * 12, s * 21);
        p.box(a, 0, -14, b, 0, 3, "spruce_planks");
        Kit.shell(p, HUT, a, 1, -14, b, 4, 3, 4);
        p.gable(a - 1, -15, b + 1, 4, 4, 1, false, "stone_brick_stairs", "spruce_stairs", "stone_brick_slab", of("spruce_planks"));
        String out = s > 0 ? "west" : "east";
        p.clear(s * 12, 1, -6, s * 12, 2, -5);
        p.box(s * 11, 3, -7, s * 11, 3, -4, stair("spruce_stairs", s > 0 ? "east" : "west"));
        for (int z = -13; z <= 2; z += 3) {
            if (z == -4) continue;
            p.set(s * 20, 1, z, "green_bed[facing=" + (s > 0 ? "east" : "west") + ",part=head]");
            p.set(s * 19, 1, z, "green_bed[facing=" + (s > 0 ? "east" : "west") + ",part=foot]");
            p.set(s * 20, 1, z + 1, "barrel[facing=up]");
        }
        p.box(s * 14, 1, 0, s * 14, 1, 2, top("spruce_slab"));
        p.set(s * 14, 2, 1, "lantern");
        p.set(s * 13, 3, -11, "lantern[hanging=true]");
        p.set(s * 13, 4, -11, "spruce_planks");
        Kit.chimney(p, s * 17, 2, 5, 11, "cobblestone");
        p.set(s * 11, 1, -12, "barrel[facing=" + out + "]");
    }

    /** La armería: piedra, rejas y una puerta que se abre desde dentro. Tiene un respiradero por detrás. */
    private static void armoury(SitePen p) {
        p.box(11, 0, 10, 21, 0, 18, "stone_bricks");
        Kit.shell(p, KEEP, 11, 1, 10, 21, 5, 18, 5);
        p.box(10, 6, 9, 22, 6, 19, "stone_bricks");
        p.walls(10, 7, 9, 22, 7, 19, (x, y, z) -> (x + z & 1) == 0 ? "stone_brick_wall" : "stone_brick_slab");
        p.clear(15, 1, 10, 16, 3, 10);
        p.set(14, 3, 9, "lantern");
        p.set(14, 2, 9, "stone_brick_wall");
        p.set(14, 1, 9, "stone_bricks");
        p.box(12, 1, 17, 20, 1, 17, (x, y, z) -> x % 3 == 0 ? "grindstone[face=floor]" : x % 3 == 1 ? "barrel[facing=up]" : null);
        p.set(12, 1, 11, "smithing_table");
        p.set(20, 1, 11, "blast_furnace[facing=west]");
        p.hang(16, 6, 14, 0, "lantern");
        p.chest(20, 1, 14, "west", Loot.CAMP);
        // Detrás, una habitación tapiada: se entra por el respiradero, a gatas desde la valla.
        p.box(12, 1, 15, 20, 5, 15, STONES);
        p.clear(18, 1, 15, 18, 2, 15);
        p.clear(12, 1, 16, 20, 5, 17);
        p.chest(12, 1, 16, "east", Loot.VEILED);
        p.set(13, 5, 17, "lantern[hanging=true]");
        p.box(19, 1, 17, 20, 2, 17, "barrel[facing=north]");
        p.clear(15, 1, 18, 15, 2, 18);
        p.set(15, 1, 19, "azalea");
    }

    private static final Paint STONES = Kit.STONE;

    /** La casa de mando. */
    private static void command(SitePen p) {
        p.box(-9, 0, 9, 7, 0, 21, "spruce_planks");
        Kit.shell(p, HUT, -8, 1, 10, 6, 5, 20, 4);
        p.gable(-9, 9, 7, 21, 5, 1, true, "stone_brick_stairs", "spruce_stairs", "stone_brick_slab", of("spruce_planks"));
        p.clear(-2, 1, 10, -1, 3, 10);
        p.box(-4, 0, 7, 1, 0, 9, "stone_bricks");
        for (int x = -4; x <= 1; x += 5) p.post(x, 7, 1, 3, "stripped_spruce_log");
        p.box(-5, 4, 6, 2, 4, 7, (x, y, z) -> z == 6 ? "stone_brick_slab" : top("stone_brick_slab"));
        // Dentro: la mesa del mapa, literas y el escritorio de quien manda.
        p.box(-6, 1, 14, -3, 1, 16, top("spruce_slab"));
        p.box(-5, 2, 15, -4, 2, 15, "green_carpet");
        p.set(-6, 2, 14, "candle[candles=2,lit=true]");
        p.box(2, 1, 16, 4, 1, 16, top("spruce_slab"));
        p.set(2, 2, 16, "lantern");
        p.box(-7, 1, 19, 0, 3, 19, (x, y, z) -> x % 3 == 0 ? null : "bookshelf");
        p.set(5, 1, 12, "myhunterxh:mission_board");
        p.hang(-1, 5, 14, 0, "lantern");
        p.box(-7, 5, 14, 5, 5, 14, "stripped_spruce_log[axis=x]");
        Kit.chimney(p, 4, 19, 5, 13, "cobblestone");
    }
}
