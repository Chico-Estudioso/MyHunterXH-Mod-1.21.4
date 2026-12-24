package com.myhunterxh.dimension.island;

import com.myhunterxh.dimension.island.SitePlan.Canvas;

/**
 * El Palacio del centro de la isla: una avenida con los Guardianes a los lados, una escalinata y una sala del trono
 * enorme y vacía. Mira al sur. Las medidas de la sala las usa también el combate. Sin clases de Minecraft.
 */
public final class PalacePlan {

    /** Suelo de la sala, desde la altura del lugar. */
    public static final int HALL_FLOOR = 4;
    /** Paredes interiores de la sala: medio ancho, fondo norte y puerta sur. */
    public static final int HALL_HALF = 15;
    public static final int HALL_NORTH = -44;
    public static final int HALL_SOUTH = 4;
    /** Alto de la sala hasta donde arranca la bóveda. */
    private static final int WALL = 17;
    /** Donde se pelea: centro del suelo despejado. */
    public static final int ARENA_Z = -14;
    /** Peldaño en el que está sentado el Primero. */
    public static final int SEAT_Z = -31;
    public static final int SEAT_Y = HALL_FLOOR + 2;
    /** Donde aparece quien viaja hasta aquí: al principio de la avenida. */
    public static final int ARRIVAL_Z = 54;
    private static final int STAIRS_SOUTH = 16;
    private static final int GUARDS = 6;

    private static final String WHITE = "smooth_quartz";
    private static final String BRICK = "quartz_bricks";
    private static final String PILLAR = "quartz_pillar";
    private static final String GOLD = "gold_block";
    private static final String PALE = "calcite";
    private static final String DARK = "polished_blackstone";
    private static final String GLOW = "sea_lantern";
    private static final String AIR = "air";

    private PalacePlan() {}

    static void draw(Canvas c) {
        ground(c);
        avenue(c);
        platform(c);
        hall(c);
        vault(c);
        facade(c);
        throne(c);
        for (int x : new int[]{-23, 23}) for (int z : new int[]{HALL_NORTH + 2, HALL_SOUTH - 2}) tower(c, x, z);
    }

    /** Explanada redonda, despejada hasta el cielo. */
    private static void ground(Canvas c) {
        int r = 60;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            double d = Math.hypot(x, z);
            if (d > r + 0.5) continue;
            boolean ring = d > 57.5 || Math.abs(d - 50) < 0.8;
            c.set(x, -1, z, ring ? DARK : (x * 7 + z * 13 & 15) == 0 ? "diorite" : PALE);
            for (int y = 0; y < 8; y++) c.set(x, y, z, AIR);
        }
    }

    // ── Avenida ───────────────────────────────────────────────────────────────

    private static void avenue(Canvas c) {
        for (int z = STAIRS_SOUTH; z <= 58; z++) for (int x = -4; x <= 4; x++) {
            int a = Math.abs(x);
            c.set(x, -1, z, a == 4 ? GOLD : a == 3 ? DARK : (x + z & 1) == 0 ? WHITE : BRICK);
        }
        String[] guards = {"porpora_centinela", "porpora_alquimista", "porpora_espectro",
                "porpora_conjurador", "porpora_titiritero", "porpora_vidente"};
        for (int i = 0; i < GUARDS; i++) {
            int z = 46 - i * 5;
            for (int side = -1; side <= 1; side += 2) {
                // Peana y guardián, mirando a la avenida. Entre uno y otro, un pebetero.
                for (int x = 6; x <= 8; x++) for (int dz = -1; dz <= 1; dz++) c.set(side * x, -1, z + dz, BRICK);
                c.npc(side * 7, 0, z, guards[i], "guardian", "", side > 0 ? 90 : 270);
                if (i < GUARDS - 1) lamp(c, side * 7, z - 2);
            }
        }
        // Estanques negros a los lados: reflejan el Palacio al acercarse.
        for (int side = -1; side <= 1; side += 2) for (int x = 14; x <= 25; x++) for (int z = 22; z <= 44; z++) {
            boolean rim = x == 14 || x == 25 || z == 22 || z == 44;
            c.set(side * x, -1, z, rim ? DARK : "water");
            if (!rim) c.set(side * x, -2, z, "black_concrete");
        }
        // Obeliscos en la entrada: se ven desde el altiplano.
        for (int side = -1; side <= 1; side += 2) {
            for (int y = 0; y < 22; y++) {
                int half = y < 2 ? 2 : y < 16 ? 1 : 0;
                for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) {
                    c.set(side * 10 + x, y, 53 + z, y == 2 || y == 15 ? GOLD : y < 2 ? DARK : half == 0 ? GOLD : BRICK);
                }
            }
            c.set(side * 10, 22, 53, "end_rod");
        }
    }

    private static void lamp(Canvas c, int x, int z) {
        c.set(x, 0, z, DARK);
        c.set(x, 1, z, PILLAR);
        c.set(x, 2, z, GOLD);
        c.set(x, 3, z, "soul_lantern");
    }

    // ── Basamento y escalinata ────────────────────────────────────────────────

    private static void platform(Canvas c) {
        for (int y = 0; y < HALL_FLOOR; y++) {
            int out = HALL_FLOOR - 1 - y;
            for (int x = -28 - out; x <= 28 + out; x++) for (int z = HALL_NORTH - 5 - out; z <= HALL_SOUTH + 4 + out; z++) {
                boolean edge = Math.abs(x) == 28 + out || z == HALL_NORTH - 5 - out || z == HALL_SOUTH + 4 + out;
                c.set(x, y, z, edge && y == HALL_FLOOR - 1 ? GOLD : edge ? WHITE : PALE);
            }
        }
        // Escalinata: once de ancho, dos bloques por peldaño.
        for (int step = 0; step < HALL_FLOOR; step++) {
            for (int z = HALL_SOUTH + 5; z <= STAIRS_SOUTH - step * 2; z++) for (int x = -6; x <= 6; x++) {
                boolean rail = Math.abs(x) == 6;
                boolean nose = z == STAIRS_SOUTH - step * 2;
                c.set(x, step, z, rail ? DARK : nose ? "quartz_stairs[facing=north]" : WHITE);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int x = 7; x <= 9; x++) for (int z = HALL_SOUTH + 8; z <= HALL_SOUTH + 10; z++) for (int y = 0; y < 6; y++) {
                c.set(side * x, y, z, y == 5 ? GOLD : WHITE);
            }
            c.set(side * 8, 6, HALL_SOUTH + 9, "soul_campfire");
        }
    }

    // ── Sala del trono ────────────────────────────────────────────────────────

    private static void hall(Canvas c) {
        int out = HALL_HALF + 2;
        for (int x = -out; x <= out; x++) for (int z = HALL_NORTH - 2; z <= HALL_SOUTH + 2; z++) {
            int a = Math.abs(x);
            boolean wall = a > HALL_HALF || z < HALL_NORTH || z > HALL_SOUTH;
            c.set(x, HALL_FLOOR - 1, z, wall ? WHITE : floor(x, z));
            for (int y = HALL_FLOOR; y < HALL_FLOOR + WALL; y++) {
                if (!wall) {
                    c.set(x, y, z, AIR);
                    continue;
                }
                int h = y - HALL_FLOOR;
                // Ventanales altos y estrechos entre columna y columna, a los lados.
                boolean window = a > HALL_HALF && z > HALL_NORTH && z < HALL_SOUTH && Math.floorMod(z, 8) == 2 && h >= 3 && h <= 13;
                c.set(x, y, z, window ? (a == out ? "white_stained_glass" : AIR)
                        : h == 0 || h == WALL - 1 ? GOLD : h == 1 ? DARK : a == out || z < HALL_NORTH - 1 ? BRICK : WHITE);
            }
        }
        // Dos hileras de columnas. Con el suelo despejado entre ellas para pelear.
        for (int z = HALL_NORTH + 4; z <= HALL_SOUTH - 2; z += 8) for (int side = -1; side <= 1; side += 2) {
            int cx = side * 12;
            for (int y = HALL_FLOOR; y < HALL_FLOOR + WALL; y++) {
                int h = y - HALL_FLOOR;
                boolean cap = h == 0 || h >= WALL - 2;
                for (int x = -1; x <= 1; x++) for (int dz = -1; dz <= 1; dz++) {
                    boolean corner = x != 0 && dz != 0;
                    if (corner && !cap) continue;
                    c.set(cx + x, y, z + dz, cap ? (h == WALL - 2 ? GOLD : WHITE) : PILLAR);
                }
            }
            c.set(cx - side * 2, HALL_FLOOR + 5, z, "soul_lantern[hanging=true]");
            c.set(cx - side * 2, HALL_FLOOR + 6, z, "gold_block");
        }
    }

    /** Ajedrez blanco con un anillo negro y dorado en el centro: marca el sitio del combate. */
    private static String floor(int x, int z) {
        double d = Math.hypot(x, z - ARENA_Z);
        if (Math.abs(d - 9) < 0.55) return GOLD;
        if (Math.abs(d - 8) < 0.55) return DARK;
        if (d < 1.2) return GLOW;
        if (Math.abs(x) == HALL_HALF) return DARK;
        if (d < 8 && (Math.abs(x) == Math.abs(z - ARENA_Z) || x == 0 || z == ARENA_Z)) return DARK;
        return ((x >> 1) + (z >> 1) & 1) == 0 ? WHITE : "polished_diorite";
    }

    /** Bóveda de medio cañón con una franja de luz en lo alto. */
    private static void vault(Canvas c) {
        int base = HALL_FLOOR + WALL, out = HALL_HALF + 2;
        for (int z = HALL_NORTH - 2; z <= HALL_SOUTH + 2; z++) {
            boolean end = z < HALL_NORTH || z > HALL_SOUTH;
            boolean rib = Math.floorMod(z - HALL_NORTH - 4, 8) == 0;
            for (int x = -out - 1; x <= out + 1; x++) for (int y = 0; y <= out + 1; y++) {
                double d = Math.hypot(x, y * 1.25);
                if (d > out + 0.5) continue;
                boolean shell = d > out - 1.4;
                if (!shell && !end) {
                    c.set(x, base + y, z, AIR);
                    continue;
                }
                boolean sky = shell && Math.abs(x) <= 1;
                c.set(x, base + y, z, sky && !end ? "white_stained_glass" : rib && shell ? GOLD : shell ? BRICK : WHITE);
            }
        }
        for (int z = HALL_NORTH - 2; z <= HALL_SOUTH + 2; z += 4) c.set(0, base + 15, z, GOLD);
    }

    // ── Fachada ───────────────────────────────────────────────────────────────

    private static void facade(Canvas c) {
        int front = HALL_SOUTH + 2;
        // Portón: nueve de ancho y doce de alto, siempre abierto.
        for (int x = -5; x <= 5; x++) for (int y = HALL_FLOOR; y <= HALL_FLOOR + 13; y++) for (int z = HALL_SOUTH + 1; z <= front; z++) {
            int h = y - HALL_FLOOR;
            boolean frame = Math.abs(x) == 5 || h == 13 || h + Math.abs(x) > 14;
            c.set(x, y, z, frame ? GOLD : AIR);
        }
        // Columnata exterior y ojo sobre la puerta.
        for (int x : new int[]{-15, -10, 10, 15}) for (int y = HALL_FLOOR; y < HALL_FLOOR + WALL; y++) {
            int h = y - HALL_FLOOR;
            c.set(x, y, front + 1, h == 0 || h == WALL - 1 ? GOLD : PILLAR);
        }
        int ey = HALL_FLOOR + WALL + 5;
        for (int x = -7; x <= 7; x++) for (int y = -4; y <= 4; y++) {
            double lid = Math.abs(y) / 3.6 + (x / 7.4) * (x / 7.4);
            if (lid > 1) continue;
            double iris = Math.hypot(x, y);
            c.set(x, ey + y, front + 1, iris < 1.3 ? "black_concrete" : iris < 2.6 ? GLOW : lid > 0.72 ? GOLD : "white_concrete");
        }
    }

    // ── Trono ─────────────────────────────────────────────────────────────────

    /** Cinco gradas y un trono demasiado grande para nadie. */
    private static void throne(Canvas c) {
        for (int step = 0; step < 5; step++) {
            int south = SEAT_Z + 3 - step * 2, half = 9 - step;
            for (int x = -half; x <= half; x++) for (int z = HALL_NORTH; z <= south; z++) {
                c.set(x, HALL_FLOOR + step, z, z == south ? "quartz_stairs[facing=north]" : Math.abs(x) == half ? GOLD : WHITE);
            }
        }
        int base = HALL_FLOOR + 5, back = HALL_NORTH + 1;
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 11; y++) {
            int a = Math.abs(x);
            if (y > 8 && a > 11 - y) continue;
            c.set(x, base + y, back, a == 3 || y > 8 ? GOLD : DARK);
            if (y < 2 && a <= 3) for (int z = 1; z <= 3; z++) c.set(x, base + y, back + z, a == 3 ? GOLD : y == 1 && z == 3 ? WHITE : DARK);
        }
        for (int side = -1; side <= 1; side += 2) for (int z = 1; z <= 3; z++) c.set(side * 3, base + 2, back + z, GOLD);
        c.set(0, base + 9, back + 1, GLOW);
    }

    // ── Torres ────────────────────────────────────────────────────────────────

    private static void tower(Canvas c, int cx, int cz) {
        int top = HALL_FLOOR + 30;
        for (int y = HALL_FLOOR; y <= top; y++) {
            boolean band = y == HALL_FLOOR || y == top || (y - HALL_FLOOR) % 10 == 0;
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
                double d = Math.hypot(x, z);
                if (d > (band ? 4.9 : 4.3) || d < 3 && y != top) continue;
                boolean slit = (x == 0 || z == 0) && (y - HALL_FLOOR) % 10 >= 4 && (y - HALL_FLOOR) % 10 <= 7;
                c.set(cx + x, y, cz + z, band ? GOLD : slit ? "white_stained_glass" : (y & 3) == 0 ? WHITE : BRICK);
            }
        }
        for (int k = 0; k < 12; k++) {
            double r = 4.6 * (1 - k / 12.0);
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
                if (Math.hypot(x, z) <= r) c.set(cx + x, top + 1 + k, cz + z, k % 4 == 3 ? GOLD : WHITE);
            }
        }
        c.set(cx, top + 13, cz, "end_rod");
    }
}
