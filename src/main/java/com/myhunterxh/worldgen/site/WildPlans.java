package com.myhunterxh.worldgen.site;

import com.myhunterxh.dimension.continent.Brush.Paint;
import com.myhunterxh.worldgen.site.SitePen.Loot;

import static com.myhunterxh.worldgen.site.SitePen.of;
import static com.myhunterxh.worldgen.site.SitePen.stair;
import static com.myhunterxh.worldgen.site.SitePen.top;

/** Lo que hay lejos de todo: el campamento de los militares, el yacimiento de Nen y lo que han levantado los de Pórpora. */
final class WildPlans {

    private WildPlans() {}

    // ── Campamento militar ────────────────────────────────────────────────────

    /** Una empalizada con dos torres, las tiendas en fila y una mesa de mapas. Nadie dice de qué ejército. */
    static void camp(SitePen p) {
        Paint mud = (x, y, z) -> {
            double c = SitePen.chance(x, y, z);
            return Math.abs(x) <= 1 && z < 2 ? "packed_mud" : c < 0.35 ? "coarse_dirt" : c < 0.5 ? "gravel" : c < 0.6 ? "podzol" : "grass_block";
        };
        p.box(-13, 0, -13, 13, 0, 13, mud);
        p.clear(-13, 1, -13, 13, 10, 13);
        // Empalizada: troncos desiguales acabados en punta.
        p.walls(-13, 0, -13, 13, 5, 13, (x, y, z) -> {
            int high = 3 + (int) (SitePen.chance(x, 0, z) * 2);
            return y <= high ? (x + z & 3) == 0 ? "stripped_spruce_log" : "spruce_log" : y == high + 1 ? "spruce_fence" : null;
        });
        p.walls(-12, 2, -12, 12, 2, 12, (x, y, z) -> z == -12 && Math.abs(x) <= 2 ? null : (x + z & 1) == 0 ? top("spruce_slab") : null);
        // Portón con estacas delante.
        p.clear(-2, 1, -13, 2, 5, -12);
        p.both(() -> {
            p.post(3, -13, 1, 7, "stripped_dark_oak_log");
            p.set(3, 8, -13, "lantern");
            p.set(3, 4, -14, "green_wall_banner[facing=north]");
            for (int x = 5; x <= 11; x += 2) {
                p.round.tube(x, 0.4, -14, 0.4, x, 2.2, -16, 0.3, of("spruce_log"));
                p.set(x, 3, -16, "spruce_fence");
            }
        });
        p.box(-3, 6, -13, 3, 6, -13, "stripped_dark_oak_log[axis=x]");
        // Dos torres en esquinas opuestas.
        tower(p, -10, -10);
        tower(p, 10, 10);
        // Tiendas de tropa, en fila.
        tent(p, 7, -9, 4, 2, "green_wool", "green_terracotta");
        tent(p, 7, -3, 4, 2, "green_wool", "green_terracotta");
        tent(p, -9, 9, 4, 2, "green_wool", "green_terracotta");
        // La del mando: más grande, con la mesa de mapas.
        tent(p, -6, 1, 6, 3, "gray_wool", "light_gray_wool");
        p.set(-6, 1, 1, "cartography_table");
        p.set(-5, 1, 1, "spruce_slab[type=top]");
        p.set(-5, 2, 1, "candle[candles=3,lit=true]");
        p.set(-8, 1, 0, "barrel[facing=up]");
        p.chest(-8, 1, 2, "east", Loot.BARRACKS);
        // Hoguera con bancos y la olla.
        p.set(2, 1, 5, "campfire");
        p.set(1, 1, 5, "cobblestone");
        p.set(3, 1, 5, "cobblestone");
        p.set(2, 1, 6, "cobblestone");
        p.set(2, 1, 4, "cobblestone");
        p.box(0, 1, 8, 4, 1, 8, "stripped_spruce_log[axis=x]");
        p.box(5, 1, 3, 5, 1, 6, "stripped_spruce_log[axis=z]");
        // Cajas, dianas y sacos.
        p.box(10, 1, 3, 12, 1, 5, "barrel[facing=up]");
        p.box(11, 2, 4, 12, 2, 5, "barrel[facing=west]");
        p.set(12, 3, 5, "iron_block");
        for (int x = -5; x <= 1; x += 3) {
            p.set(x, 1, 12, "hay_block");
            p.set(x, 2, 12, "target");
        }
        for (int x = -6; x <= 2; x++) if (x % 3 != 0) p.set(x, 1, 9, "packed_mud");
        p.set(11, 1, -6, "myhunterxh:training_dummy");
        p.set(12, 1, 0, "anvil[facing=north]");
        p.set(12, 1, 1, "grindstone[face=floor,facing=north]");
        // Bandera.
        p.post(3, -2, 1, 9, "stripped_spruce_log");
        p.box(4, 7, -2, 6, 9, -2, (x, y, z) -> x == 6 && y == 8 ? null : y == 8 ? "yellow_wool" : "green_wool");
        p.npc(2, 1, -8, "soldado_peligroso", 180);
        p.npc(3, 1, 9, "soldado_peligroso", 180);
        p.npc(-1, 1, 1, "mercenario_elite", 180);
    }

    /** Tienda a dos aguas con el caballete de oeste a este; {@code half}: ancho a cada lado. La boca da al centro. */
    private static void tent(SitePen p, int cx, int cz, int length, int half, String cloth, String edge) {
        int mouth = cx > 0 ? -1 : 1, x1 = cx - length / 2, x2 = cx + length / 2;
        for (int x = x1; x <= x2; x++) {
            String wool = x == x1 || x == x2 ? edge : cloth;
            for (int i = 0; i <= half; i++) {
                p.set(x, 1 + half - i, cz - i, wool);
                p.set(x, 1 + half - i, cz + i, wool);
            }
            if (x == (mouth < 0 ? x2 : x1)) p.box(x, 1, cz - half + 1, x, half, cz + half - 1, (a, y, z) -> Math.abs(z - cz) <= half + 1 - y ? cloth : null);
        }
        int front = mouth < 0 ? x1 : x2;
        p.set(front, half + 2, cz, "spruce_fence");
        p.box(front + mouth, 0, cz, front + mouth, 0, cz, "packed_mud");
        if (half == 2) {
            p.set(cx + (mouth < 0 ? 1 : -1), 1, cz, "white_bed[facing=" + (mouth < 0 ? "east" : "west") + ",part=head]");
            p.set(cx, 1, cz, "white_bed[facing=" + (mouth < 0 ? "east" : "west") + ",part=foot]");
        }
    }

    private static void tower(SitePen p, int cx, int cz) {
        for (int x = -2; x <= 2; x += 4) for (int z = -2; z <= 2; z += 4) p.post(cx + x, cz + z, 0, 11, "spruce_log");
        p.walls(cx - 2, 4, cz - 2, cx + 2, 4, cz + 2, (x, y, z) -> Math.abs(x - cx) == 2 && Math.abs(z - cz) == 2 ? null : "stripped_spruce_log[axis=" + (Math.abs(z - cz) == 2 ? "x" : "z") + "]");
        p.box(cx - 2, 8, cz - 2, cx + 2, 8, cz + 2, (x, y, z) -> Math.abs(x - cx) == 2 && Math.abs(z - cz) == 2 ? null : "spruce_planks");
        p.walls(cx - 2, 9, cz - 2, cx + 2, 9, cz + 2, (x, y, z) -> Math.abs(x - cx) == 2 && Math.abs(z - cz) == 2 ? null : "spruce_fence");
        p.post(cx, cz, 1, 7, "spruce_log");
        String side = cz < 0 ? "south" : "north";
        for (int y = 1; y <= 8; y++) p.set(cx, y, cz + (cz < 0 ? 1 : -1), "ladder[facing=" + side + "]");
        p.hip(cx - 3, cz - 3, cx + 3, cz + 3, 12, "spruce_stairs", "spruce_planks", 99);
        p.set(cx + 1, 9, cz, "lantern");
    }

    // ── Yacimiento de Nen ─────────────────────────────────────────────────────

    /** Una geoda: la mena forra las paredes y del suelo y del techo salen agujas de cristal. {@code y = 0} es su centro. */
    static void deposit(SitePen p) {
        String ore = "myhunterxh:nen_ore", crystal = "myhunterxh:nen_crystal_block";
        p.round.ball(0, 0, 0, 7.6, 6.6, 7.6, 0, (x, y, z) -> {
            double d = Math.sqrt(x * x / 57.8 + y * y / 43.6 + z * z / 57.8), c = SitePen.chance(x, y, z);
            return d > 0.86 ? c < 0.4 ? ore : c < 0.65 ? "smooth_basalt" : c < 0.8 ? "calcite" : c < 0.86 ? "amethyst_block" : null : SitePen.AIR;
        });
        // Suelo por el que andar.
        p.round.disc(0, 0, 0, 5.9, -5, -4, (x, y, z) -> SitePen.chance(x, y, z) < 0.12 ? ore : "calcite");
        // Agujas.
        int[][] needles = {{-4, -2, 3, 1}, {3, 3, 4, 1}, {4, -3, 2, 1}, {-2, 4, 2, 1}, {-3, 2, -3, 0}, {2, -3, -4, 0}, {4, 1, -2, 0}, {-1, -4, -2, 0}};
        for (int[] n : needles) {
            int from = n[3] == 1 ? -3 : 5, to = from + n[2] - Integer.signum(n[2]);
            for (int y = from; n[2] > 0 ? y <= to : y >= to; y += Integer.signum(n[2])) p.set(n[0], y, n[1], crystal);
            if (Math.abs(n[2]) >= 3) {
                p.set(n[0] + 1, from, n[1], crystal);
                p.set(n[0], from, n[1] + 1, crystal);
            }
            p.set(n[0], to + Integer.signum(n[2]), n[1], "amethyst_cluster[facing=" + (n[2] > 0 ? "up" : "down") + "]");
        }
        // El corazón: un cristal grande que da luz, y lo que dejó quien lo encontró primero.
        p.set(0, -4, 0, crystal);
        p.set(0, -3, 0, "myhunterxh:aura_lantern");
        p.set(0, 4, 0, crystal);
        p.set(0, 5, 0, crystal);
        p.chest(0, -3, 4, "north", Loot.DEPOSIT);
        p.set(1, -3, 4, "barrel[facing=up]");
        p.set(-1, -3, 5, "lantern");
    }

    // ── Pórpora ───────────────────────────────────────────────────────────────

    private static final String STONE = "myhunterxh:porpora_stone", ROCK = "myhunterxh:porpora_rock", LOG = "myhunterxh:porpora_log";
    private static final Paint WALL = of(STONE, STONE, STONE, ROCK);

    /** Un fortín redondo con seis agujas y un cristal que flota en medio. Es de quienes guardan la isla. */
    static void porporaCamp(SitePen p) {
        p.round.disc(0, 0, 0, 13.4, 0, 0, (x, y, z) -> {
            double d = Math.hypot(x, z);
            return d < 3.4 ? "amethyst_block" : d > 8.4 && d < 9.4 ? "purpur_block" : Math.abs(x) <= 1 && z < 0 ? "purpur_block" : ROCK;
        });
        p.round.disc(0, 0, 0, 13.4, 1, 10, of(SitePen.AIR));
        p.box(-1, 0, -15, 1, 0, -12, "purpur_block");
        p.clear(-1, 1, -15, 1, 5, -12);
        // Muralla con almenas y paso de ronda.
        p.round.disc(0, 0, 12, 13.4, 0, 4, WALL);
        p.round.disc(0, 0, 12.6, 13.4, 5, 5, (x, y, z) -> (x + z & 1) == 0 ? "purpur_block" : "purpur_slab");
        p.round.disc(0, 0, 10.7, 12, 4, 4, of(top("purpur_slab")));
        // Seis agujas: dos en la entrada.
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(-90 + 22 + i * 63.2);
            int x = (int) Math.round(Math.cos(a) * 12.4), z = (int) Math.round(Math.sin(a) * 12.4);
            p.round.disc(x, z, 0, 2.3, 0, 7, WALL);
            p.round.disc(x, z, 0, 2.8, 8, 8, of("purpur_block"));
            p.cone(x, z, 2.2, 9, 5, of("amethyst_block", "purple_concrete", "purple_concrete"));
            p.set(x, 14, z, "end_rod");
            p.set(x, 5, z - 2, "shroomlight");
            p.set(x, 5, z + 2, "shroomlight");
        }
        // Puerta en arco.
        p.box(-2, 1, -14, 2, 6, -11, (x, y, z) -> Math.abs(x) <= 1 && y <= 4 ? SitePen.AIR : z == -11 ? null : y == 6 && Math.abs(x) == 2 ? null : "purpur_pillar");
        p.set(0, 5, -14, "amethyst_block");
        // El cristal que flota, con su anillo y sus cadenas.
        p.round.ball(0, 6, 0, 1.7, 2.8, 1.7, 0, of("amethyst_block", "myhunterxh:nen_crystal_block", "amethyst_block"));
        p.set(0, 1, 0, "shroomlight");
        p.round.disc(0, 0, 2.4, 3.4, 1, 1, (x, y, z) -> Math.abs(x) + Math.abs(z) == 4 && x != 0 && z != 0 ? "purpur_pillar" : null);
        p.round.disc(0, 0, 2.4, 3.4, 2, 2, (x, y, z) -> Math.abs(x) + Math.abs(z) == 4 && x != 0 && z != 0 ? "amethyst_cluster[facing=up]" : null);
        // Pabellones de guardia, a los lados, y su huerto de hongos.
        p.both(() -> {
            for (int z = 0; z <= 4; z += 4) for (int x = 6; x <= 10; x += 4) p.post(x, z, 1, 3, LOG);
            p.hip(5, -1, 11, 5, 4, "purpur_stairs", "purpur_block", 2);
            p.set(8, 5, 2, "purple_concrete");
            p.set(8, 1, 3, "purple_bed[facing=south,part=foot]");
            p.set(8, 1, 4, "purple_bed[facing=south,part=head]");
            p.set(10, 1, 2, "barrel[facing=up]");
            p.hang(8, 4, 1, 0, "soul_lantern");
        });
        for (int i = 0; i < 5; i++) {
            double a = Math.toRadians(50 + i * 20);
            int x = (int) Math.round(Math.cos(a) * 9), z = (int) Math.round(Math.sin(a) * 9);
            p.round.tube(x, 1, z, 0.5, x, 2 + i % 2, z, 0.5, of("mushroom_stem"));
            p.round.disc(x, z, 0, 1.4, 3 + i % 2, 3 + i % 2, of(i % 2 == 0 ? "purple_wool" : "magenta_wool"));
        }
        p.npc(3, 1, -9, "porpora_centinela", 180);
        p.npc(-3, 1, -9, "porpora_espectro", 180);
        p.npc(-5, 1, -4, "porpora_titiritero", 180);
        p.npc(5, 1, -4, "porpora_conjurador", 180);
        p.npc(0, 1, 5, "porpora_vidente", 180);
    }

    /** Una corta a cielo abierto: se baja por una rampa en espiral pegada a la pared, con un castillete encima. */
    static void porporaMine(SitePen p) {
        Paint vein = (x, y, z) -> SitePen.chance(x, y, z) < 0.24 ? "myhunterxh:nen_ore" : SitePen.chance(z, y, x) < 0.06 ? "amethyst_block" : WALL.at(x, y, z);
        p.round.disc(0, 0, 0, 10.6, 0, 0, of(ROCK, "coarse_dirt", ROCK, "gravel"));
        p.round.disc(0, 0, 0, 10.6, 1, 6, of(SitePen.AIR));
        // El hoyo se estrecha hacia abajo.
        for (int y = 0; y >= -9; y--) {
            double r = 7.6 + y * 0.12;
            p.round.disc(0, 0, r, r + 1.1, y, y, y == 0 ? of("purpur_block") : vein);
            p.round.disc(0, 0, 0, r, y, y, of(y == -9 ? ROCK : SitePen.AIR));
        }
        // Rampa.
        for (int i = 0; i <= 180; i++) {
            double a = Math.toRadians(-90 + i * 2.2), y = 0 - i / 180.0 * 8.6;
            int floor = (int) Math.floor(y);
            for (double r = 4.6; r <= 6.8; r += 0.5) {
                int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                p.set(x, floor, z, "purpur_block");
                p.box(x, floor + 1, z, x, floor + 3, z, SitePen.AIR);
            }
        }
        for (int i = 0; i <= 6; i++) {
            double a = Math.toRadians(-90 + i * 56), y = Math.floor(-(i * 56 / 2.2) / 180.0 * 8.6);
            int x = (int) Math.round(Math.cos(a) * 7), z = (int) Math.round(Math.sin(a) * 7);
            if (i > 0) p.set(x, (int) y + 3, z, "shroomlight");
        }
        p.box(-1, 0, -13, 1, 0, -8, "purpur_block");
        p.clear(-1, 1, -13, 1, 4, -5);
        // Castillete.
        for (int x = -8; x <= 8; x += 16) for (int z = 0; z <= 4; z += 4) p.round.tube(x, 0, z, 0.5, x / 4.0, 9, z == 0 ? 1 : 3, 0.5, of(LOG));
        p.box(-3, 9, 0, 3, 9, 4, (x, y, z) -> z == 0 || z == 4 || Math.abs(x) == 3 ? LOG : "purpur_slab");
        p.box(-1, 10, 1, 1, 10, 3, "purpur_block");
        p.set(0, 11, 2, "shroomlight");
        for (int y = 8; y >= -4; y--) p.set(0, y, 2, "chain");
        p.box(-1, -5, 1, 1, -5, 3, "barrel[facing=up]");
        // Al borde: vagonetas, montones y cajas.
        p.box(3, 1, -9, 6, 1, -9, "rail[shape=east_west]");
        p.box(7, 1, -5, 8, 1, -4, ROCK);
        p.set(8, 2, -5, "myhunterxh:nen_ore");
        p.box(-8, 1, -5, -7, 2, -4, "barrel[facing=up]");
        p.set(-6, 1, -7, "lantern");
        p.set(5, 1, -8, "lantern");
        // Abajo: charco de luz y sacos.
        p.set(0, -9, 0, "shroomlight");
        p.set(-3, -8, 1, "barrel[facing=up]");
        p.npc(-1, -8, -1, "porpora_alquimista", 180);
        p.npc(2, -8, -1, "porpora_centinela", 180);
    }
}
