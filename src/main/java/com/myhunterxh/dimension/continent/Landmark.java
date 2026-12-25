package com.myhunterxh.dimension.continent;

import com.myhunterxh.dimension.island.IslandShape;

import static com.myhunterxh.dimension.ShapeNoise.chance;
import static com.myhunterxh.dimension.ShapeNoise.noise;

/**
 * Lo que hay suelto por cada distrito: restos, plantas gigantes y huellas de algo más grande. Uno por casilla de una
 * cuadrícula, siempre en el mismo sitio. Sin clases de Minecraft.
 */
public final class Landmark {

    /** Lado de una casilla, en chunks. */
    public static final int CELL = 11;
    /** Hasta dónde llega lo construido. */
    public static final int REACH = 34;
    public static final int HEIGHT = 84;
    public static final int DEPTH = 40;

    public final Realm realm;
    /** Cuál de los del distrito es, y número propio para que no haya dos iguales. */
    public final int variant;
    public final int seed;
    public final int x;
    public final int z;
    public final int floor;

    private Landmark(Realm realm, int variant, int seed, int x, int z, int floor) {
        this.realm = realm;
        this.variant = variant;
        this.seed = seed;
        this.x = x;
        this.z = z;
        this.floor = floor;
    }

    /** El que tiene su centro en un chunk, o null. */
    public static Landmark at(int chunkX, int chunkZ) {
        int cellX = Math.floorDiv(chunkX, CELL), cellZ = Math.floorDiv(chunkZ, CELL);
        int inX = (int) (chance(cellX, cellZ, 501) * (CELL - 3)), inZ = (int) (chance(cellX, cellZ, 502) * (CELL - 3));
        if (Math.floorMod(chunkX, CELL) != inX || Math.floorMod(chunkZ, CELL) != inZ) return null;
        int x = chunkX * 16 + 8, z = chunkZ * 16 + 8;
        double far = Math.hypot(x - IslandShape.CENTER_X, z - IslandShape.CENTER_Z);
        if (far < 2_000 || far > ContinentShape.LIMIT) return null;
        Realm realm = ContinentShape.realmAt(x, z);
        if (variants(realm) == 0 || chance(cellX, cellZ, 503) > (realm == Realm.MAR ? 0.35 : 0.86)) return null;
        if (ContinentSite.near(x, z, REACH + 6) != null) return null;
        int seed = (int) (chance(cellX, cellZ, 504) * 100_000), variant = (int) (chance(cellX, cellZ, 505) * variants(realm));
        ContinentShape.Slab slab = realm == Realm.MAR_COLGANTE ? ContinentShape.sky(x, z) : null;
        double ground = slab != null ? slab.top() : ContinentShape.surface(x, z);
        if (slab != null && !slab.exists()) return null;
        if (slab == null && realm != Realm.MAR && ground < ContinentShape.SEA + 2) return null;
        // Ni en una ladera ni en la lava: que se apoye.
        if (slab == null && (Math.abs(ContinentShape.height(x + 9, z) - ContinentShape.height(x - 9, z)) > 12
                || Math.abs(ContinentShape.height(x, z + 9) - ContinentShape.height(x, z - 9)) > 12
                || ContinentShape.lava(realm, x, z, ground) != ContinentShape.NONE)) return null;
        return new Landmark(realm, variant, seed, x, z, realm == Realm.MAR ? ContinentShape.SEA : (int) Math.ceil(ground));
    }

    /** Si hay uno tan cerca que estorbaría a un árbol. */
    static boolean occupied(int x, int z) {
        int cellX = Math.floorDiv(x >> 4, CELL), cellZ = Math.floorDiv(z >> 4, CELL);
        Landmark here = at(cellX * CELL + (int) (chance(cellX, cellZ, 501) * (CELL - 3)), cellZ * CELL + (int) (chance(cellX, cellZ, 502) * (CELL - 3)));
        return here != null && Math.hypot(x - here.x, z - here.z) < 24;
    }

    public static Landmark of(Realm realm, int variant, int seed, int x, int z, int floor) {
        return new Landmark(realm, variant, seed, x, z, floor);
    }

    private static int variants(Realm realm) {
        return switch (realm) {
            case MAR -> 2;
            case UMBRAL, TIERRA_ROJA, DUNAS, SELVA, GRIETA, BLANCO, FRAGUAS, TIERRA_VIVA -> 4;
            case MAR_COLGANTE -> 2;
            default -> 0;
        };
    }

    /** Número entre 0 y 1 propio de este. */
    private double roll(int i) { return chance(seed, i, 506); }

    public void draw(Brush b, CampPlan.Places places) {
        switch (realm) {
            case MAR -> { if (variant == 0) wreck(b, places); else seaArch(b); }
            case UMBRAL -> {
                switch (variant) {
                    case 0, 1 -> deadTree(b);
                    case 2 -> claws(b);
                    default -> lostCamp(b, places);
                }
            }
            case TIERRA_ROJA -> {
                switch (variant) {
                    case 0 -> ruin(b, places);
                    case 1 -> pods(b);
                    case 2 -> fumarole(b);
                    default -> thornArch(b);
                }
            }
            case DUNAS -> {
                switch (variant) {
                    case 0, 1 -> ribs(b);
                    case 2 -> skull(b, places);
                    default -> smallBell(b);
                }
            }
            case SELVA -> {
                switch (variant) {
                    case 0, 1 -> giantTree(b);
                    case 2 -> mushrooms(b);
                    default -> flowerLamps(b);
                }
            }
            case GRIETA -> {
                switch (variant) {
                    case 0, 1 -> crystals(b);
                    case 2 -> looseNest(b, places);
                    default -> balancedRocks(b);
                }
            }
            case BLANCO -> {
                switch (variant) {
                    case 0 -> slab(b);
                    case 1 -> saltTeeth(b);
                    case 2 -> frozen(b, places);
                    default -> stairs(b);
                }
            }
            case FRAGUAS -> {
                switch (variant) {
                    case 0, 1 -> columns(b);
                    case 2 -> obsidian(b);
                    default -> fumarole(b);
                }
            }
            case MAR_COLGANTE -> { if (variant == 0) hangingTree(b); else crystals(b); }
            case TIERRA_VIVA -> {
                switch (variant) {
                    case 0 -> eyeball(b);
                    case 1 -> hairs(b);
                    case 2 -> teeth(b);
                    default -> blisters(b);
                }
            }
            default -> { }
        }
    }

    // ── Mar ───────────────────────────────────────────────────────────────────

    /** Un barco de la primera expedición, partido y encallado en una roca. */
    private void wreck(Brush b, CampPlan.Places places) {
        b.ball(0, -9, 0, 17, 12, 11, 0, Brush.of(Blocks.CONFIN, Blocks.CONFIN, "stone"));
        for (int x = -20; x <= 20; x++) {
            double half = 5.2 * Math.sqrt(Math.max(0, 1 - Brush.sq(x / 21.0)));
            int up = 2 + Math.abs(x) / 7 + (x > 0 ? x / 5 : 0);
            if (x > 3 && x < 7) continue;
            for (int y = 0; y <= 6; y++) {
                double w = half * (0.55 + 0.45 * Math.min(1, y / 4.0));
                for (int z = -6; z <= 6; z++) {
                    boolean wall = Math.abs(z) <= w && Math.abs(z) > w - 1.2, deck = y == 4 && Math.abs(z) <= w;
                    if ((wall || deck || y == 0 && Math.abs(z) <= w) && chance(x * 13 + y, z, 511) > 0.14) b.set(x, y + up, z, wall ? "dark_oak_planks" : "spruce_planks");
                }
            }
        }
        b.tube(-6, 5, 0, 0.9, -10, 26, 4, 0.7, (x, y, z) -> "stripped_spruce_wood");
        for (int i = 0; i < 26; i++) b.set(-9 - i % 6, 12 + i / 3, 3 + i % 2, roll(i) < 0.55 ? "white_wool" : null);
        places.chest(-13, 8, 0, "south");
    }

    private void seaArch(Brush b) {
        double tall = 26 + 14 * roll(1), wide = 15 + 5 * roll(2);
        Brush.Paint rock = (x, y, z) -> noise((x + z) / 6.0, y / 5.0, 512) > 0.4 ? "stone" : Blocks.CONFIN;
        b.path(rock, -wide, -22, 0, 8, -wide * 0.9, tall * 0.6, 2, 6, -4, tall, 0, 4.6, wide * 0.7, tall * 0.7, -2, 5.4, wide, -22, 0, 7.6);
    }

    // ── El Umbral ─────────────────────────────────────────────────────────────

    /** Tronco muerto y de pie, más ancho que una casa. */
    private void deadTree(Brush b) {
        double tall = 26 + 26 * roll(1), wide = 3.4 + 2.4 * roll(2), lean = 7 * (roll(3) - 0.5);
        Brush.Paint bark = (x, y, z) -> Math.sin(Math.atan2(z, x) * 7 + y / 9.0) > 0.7 ? "dark_oak_wood" : Blocks.MUTE_LOG;
        b.path(bark, 0, -5, 0, wide * 1.7, 0, 5, 0, wide, lean * 0.5, tall * 0.6, 0, wide * 0.8, lean, tall, lean * 0.4, wide * 0.45);
        b.tube(0, 0, 0, wide * 0.55, lean * 0.4, tall * 0.5, 0, wide * 0.4, (x, y, z) -> y < 0 ? null : Blocks.AIR);
        for (int side = -1; side <= 1; side++) b.box(side, 0, (int) -wide - 2, side, 3 - Math.abs(side), 0, Blocks.AIR);
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + 40 * roll(10 + i)), c = Math.cos(a), s = Math.sin(a), y = tall * (0.45 + 0.09 * i), far = 8 + 11 * roll(20 + i);
            b.path(bark, lean * y / tall, y, 0, wide * 0.42, c * far * 0.6, y + 4, s * far * 0.6, 1.3, c * far, y + 10 + 5 * roll(30 + i), s * far, 0.6);
            b.path(bark, c * wide, 2, s * wide, wide * 0.6, c * (wide + 8), b.ground((int) (c * (wide + 8)), (int) (s * (wide + 8))) - 1, s * (wide + 8), 0.9);
        }
        b.set(0, 0, 1, "shroomlight");
    }

    /** Tres surcos paralelos. Quien los hizo pasó sin parar. */
    private void claws(Brush b) {
        double a = Math.toRadians(360 * roll(1)), c = Math.cos(a), s = Math.sin(a);
        for (int i = -1; i <= 1; i++) {
            for (int t = -26; t <= 26; t++) {
                double deep = 5.5 * Math.sqrt(1 - Brush.sq(t / 27.0)), side = i * 8 + 2.5 * Math.sin(t / 14.0);
                int x = (int) Math.round(c * t - s * side), z = (int) Math.round(s * t + c * side), g = b.ground(x, z);
                b.ball(x, g + 1, z, 2.2, deep, 2.2, 0, (q, y, w) -> y <= g - deep + 1.6 ? "black_concrete_powder" : Blocks.AIR);
            }
        }
    }

    private void lostCamp(Brush b, CampPlan.Places places) {
        b.skin(0, 0, 8, (x, y, z) -> chance(x, z, 513) < 0.6 ? "coarse_dirt" : null);
        for (int x = -3; x <= 3; x++) {
            for (int z = -4; z <= 3; z++) if (chance(x, z, seed) > 0.3) b.set(x, b.ground(x, z) + 1 + Math.max(0, 2 - Math.abs(x)), z, "light_gray_wool");
        }
        b.set(6, b.ground(6, 0) + 1, 0, "campfire[lit=false]");
        b.set(-6, b.ground(-6, 2) + 1, 2, "barrel[facing=up]");
        places.chest(5, b.ground(5, -4) + 1, -4, "south");
        b.box(-5, b.ground(-5, -5) + 1, -5, -5, b.ground(-5, -5) + 6, -5, "stripped_spruce_log");
        b.box(-4, b.ground(-5, -5) + 5, -5, -3, b.ground(-5, -5) + 6, -5, "orange_wool");
    }

    // ── Tierra Roja ───────────────────────────────────────────────────────────

    /** Una esquina de algo que fue enorme. */
    private void ruin(Brush b, CampPlan.Places places) {
        int size = 13 + (int) (6 * roll(1));
        for (int i = -size; i <= size; i++) {
            for (int side = 0; side < 2; side++) {
                int x = side == 0 ? i : -size, z = side == 0 ? -size : i, g = b.ground(x, z);
                int tall = (int) (15 - Math.abs(i + size) * 0.42 + 5 * noise(i / 4.0, side * 9, seed));
                if (tall <= 0 || Math.floorMod(i, 7) == 3 && tall > 4 && tall < 13) tall = Math.max(tall - 6, 0);
                for (int y = -3; y <= tall; y++) {
                    for (int t = 0; t < 2; t++) {
                        b.set(side == 0 ? x : x + t, g + y, side == 0 ? z + t : z, noise(i / 5.0, y / 4.0, seed + 3) > 0.35 ? "moss_block" : y % 5 == 4 ? Blocks.RED_ROCK : "red_nether_bricks");
                    }
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            int x = (int) (size * (roll(5 + i) - 0.3)), z = (int) (size * (roll(9 + i) - 0.3)), g = b.ground(x, z);
            b.disc(x, z, 0, 1.6, g - 1, g + 3 + (int) (9 * roll(13 + i)), (q, y, w) -> "red_nether_bricks");
        }
        places.chest(-size + 4, b.ground(-size + 4, -size + 4) + 1, -size + 4, "south");
    }

    /** Vainas cerradas. Alguna late. */
    private void pods(Brush b) {
        for (int i = 0; i < 7; i++) {
            double a = i * 2.4, r = 3 + i * 3.1, size = 2.6 + 3.2 * roll(i);
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r), g = b.ground(x, z);
            b.ball(x, g + size * 1.25, z, size, size * 1.5, size, 1.3, (q, y, w) -> Math.sin(Math.atan2(w - z, q - x) * 5) > 0.8 ? "shroomlight" : "nether_wart_block");
            b.path((q, y, w) -> "mangrove_wood", x, g + 1, z, size * 0.5, x * 0.5, g + 0.5, z * 0.5, 1, 0, b.ground(0, 0) - 1, 0, 0.8);
        }
    }

    private void fumarole(Brush b) {
        boolean ash = realm == Realm.FRAGUAS;
        for (int i = 0; i < 4; i++) {
            double a = i * 1.9 + roll(i), r = i * 7.5;
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r), g = b.ground(x, z), tall = 5 + (int) (9 * roll(10 + i));
            b.tube(x, g - 3, z, 5.6, x, g + tall, z, 2.4, (q, y, w) -> noise(q / 3.0 + y / 4.0, w / 3.0, 515) > 0.3 ? "magma_block" : ash ? "basalt" : Blocks.RED_ROCK);
            b.box(x, g, z, x, g + tall + 3, z, Blocks.AIR);
            b.set(x, g, z, "campfire[signal_fire=true]");
            b.set(x, g - 1, z, "hay_block");
        }
    }

    private void thornArch(Brush b) {
        double tall = 24 + 18 * roll(1), wide = 20 + 9 * roll(2), a = Math.PI * roll(3), c = Math.cos(a), s = Math.sin(a);
        Brush.Paint bark = (x, y, z) -> Math.abs(noise((x + z) / 6.0, y / 6.0, 516)) < 0.06 ? Blocks.VEIN : "mangrove_wood";
        double[] line = new double[9 * 4];
        for (int i = 0; i <= 8; i++) {
            double t = i / 8.0 * Math.PI, side = -Math.cos(t) * wide;
            line[i * 4] = c * side;
            line[i * 4 + 1] = i == 0 || i == 8 ? b.ground((int) (c * side), (int) (s * side)) - 4 : Math.sin(t) * tall;
            line[i * 4 + 2] = s * side;
            line[i * 4 + 3] = 3.2 - 1.3 * Math.sin(t);
            if (i > 0 && i < 8) b.path(bark, line[i * 4], line[i * 4 + 1], line[i * 4 + 2], 1.4, line[i * 4] * 1.12, line[i * 4 + 1] + 7, line[i * 4 + 2] * 1.12, 0.5);
        }
        b.path(bark, line);
    }

    // ── Dunas de Hueso ────────────────────────────────────────────────────────

    private void ribs(Brush b) {
        double a = Math.PI * roll(1), c = Math.cos(a), s = Math.sin(a), size = 13 + 9 * roll(2);
        Brush.Paint bone = (x, y, z) -> Blocks.BONE;
        for (int i = -3; i <= 3; i++) {
            double along = i * 7, tall = size * (1 - Math.abs(i) * 0.12), g = b.ground((int) (c * along), (int) (s * along));
            for (int side = -1; side <= 1; side += 2) {
                if (roll(20 + i * 2 + side) < 0.16) continue;
                double w = tall * 0.8 * side;
                b.path(bone, c * along, g - 1, s * along, 1.9, c * along - s * w * 0.8, g + tall * 0.55, s * along + c * w * 0.8, 1.7,
                        c * along - s * w * 0.85, g + tall * 0.95, s * along + c * w * 0.85, 1.4, c * along - s * w * 0.4, g + tall * 1.35, s * along + c * w * 0.4, 0.8);
            }
            b.ball(c * along, g, s * along, 2.8, bone);
        }
    }

    private void skull(Brush b, CampPlan.Places places) {
        int g = b.ground(0, 0);
        Brush.Paint bone = (x, y, z) -> Blocks.BONE;
        b.ball(0, g + 4, 0, 10, 9, 9, 2.4, bone);
        b.tube(8, g + 1, 0, 5.4, 16, g, 0, 3.6, bone);
        for (int side = -1; side <= 1; side += 2) {
            b.ball(7.5, g + 6, side * 5, 3.2, (x, y, z) -> Blocks.AIR);
            b.path(bone, -3, g + 10, side * 7, 2, -8, g + 17, side * 13, 1.6, -4, g + 22, side * 16, 0.7); // cuernos
        }
        b.box(-4, g + 1, -3, 4, g + 4, 3, Blocks.AIR);
        b.disc(0, 0, 0, 6, g, g, (x, y, z) -> Blocks.BONE_DUST);
        places.chest(-4, g + 1, 0, "east");
    }

    /** Una campana de mano para algo que tenía manos muy grandes. */
    private void smallBell(Brush b) {
        int g = b.ground(0, 0);
        for (int y = 0; y <= 13; y++) {
            double r = 3.2 + 4.4 * Math.pow(1 - y / 13.0, 2);
            int up = y;
            for (int x = -9; x <= 9; x++) {
                for (int z = -9; z <= 9; z++) {
                    double d = Math.hypot(x, z);
                    if (d <= r && (d > r - 1.4 || up > 12)) b.set(x + up / 3, g - 2 + up, z, up == 2 ? "gold_block" : chance(x + up, z, 517) < 0.4 ? "weathered_copper" : "oxidized_copper");
                }
            }
        }
        b.path((x, y, z) -> Blocks.BONE, 4, g + 11, 0, 1.6, 8, g + 24, 1, 1.4);
    }

    // ── Selva Muda ────────────────────────────────────────────────────────────

    private void giantTree(Brush b) {
        double tall = 38 + 16 * roll(1), wide = 2.6 + 1.5 * roll(2);
        Brush.Paint bark = (x, y, z) -> Math.sin(Math.atan2(z, x) * 5 + y / 7.0) > 0.93 ? Blocks.MUTE_LAMP : Blocks.MUTE_LOG;
        Brush.Paint leaves = (x, y, z) -> Brush.chance(x, y, z, 518) < 0.03 ? Blocks.MUTE_LAMP : Brush.chance(x, y, z, 519) < 0.15 ? null : Blocks.MUTE_LEAVES + "[persistent=true]";
        b.path(bark, 0, -5, 0, wide * 1.9, 0, 6, 0, wide, 1, tall, -1, wide * 0.7);
        for (int i = 0; i < 6; i++) {
            double a = i * 1.05 + roll(3), c = Math.cos(a), s = Math.sin(a), far = 9 + 7 * roll(10 + i), y = tall - 7 + 8 * roll(20 + i);
            b.path(bark, 0, y - 10, 0, wide * 0.5, c * far, y, s * far, 1);
            b.ball(c * far, y + 1, s * far, 9 + 4 * roll(30 + i), 4.6, 9 + 4 * roll(30 + i), 2.2, leaves);
            b.path(bark, c * wide, 4, s * wide, wide * 0.6, c * (wide + 9), b.ground((int) (c * (wide + 9)), (int) (s * (wide + 9))) - 1, s * (wide + 9), 0.9);
        }
        b.ball(0, tall + 3, 0, 13, 6.5, 13, 2.4, leaves);
    }

    private void mushrooms(Brush b) {
        for (int i = 0; i < 6; i++) {
            double a = i * 2.4, r = 4 * i, size = 4 + 6 * roll(i);
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r), g = b.ground(x, z), tall = 8 + (int) (19 * roll(10 + i));
            b.tube(x, g - 1, z, 1.7, x, g + tall, z, 1.2, (q, y, w) -> "mushroom_stem");
            b.ball(x, g + tall, z, size, size * 0.6, size, 1.5, (q, y, w) -> y < g + tall ? null : Brush.chance(q, y, w, 521) < 0.16 ? Blocks.MUTE_LAMP : "warped_wart_block");
            b.disc(x, z, 0, size - 1, g + tall, g + tall, (q, y, w) -> "verdant_froglight");
        }
    }

    /** Flores que solo se abren cuando no hay ruido. */
    private void flowerLamps(Brush b) {
        for (int i = 0; i < 9; i++) {
            double a = i * 2.4, r = 3.1 * i + 2, c = Math.cos(a), s = Math.sin(a);
            int x = (int) (c * r), z = (int) (s * r), g = b.ground(x, z), tall = 7 + (int) (12 * roll(i));
            b.path((q, y, w) -> "warped_wart_block", x, g - 1, z, 0.8, x + c * 2, g + tall * 0.6, z + s * 2, 0.7, x + c * 5, g + tall, z + s * 5, 0.6);
            String petal = i % 3 == 0 ? "magenta_wool" : "purple_wool";
            for (int p = 0; p < 5; p++) {
                double t = Math.toRadians(p * 72);
                b.ball(x + c * 5 + Math.cos(t) * 2, g + tall, z + s * 5 + Math.sin(t) * 2, 1.5, 0.9, 1.5, 0, (q, y, w) -> petal);
            }
            b.ball(x + c * 5, g + tall, z + s * 5, 1.2, (q, y, w) -> Blocks.MUTE_LAMP);
        }
    }

    // ── La Grieta y el Mar Colgante ───────────────────────────────────────────

    private void crystals(Brush b) {
        for (int i = 0; i < 6; i++) {
            double a = i * 1.1 + roll(9), r = i == 0 ? 0 : 6 + 6 * roll(i), c = Math.cos(a), s = Math.sin(a);
            int g = b.ground((int) (c * r), (int) (s * r));
            if (realm == Realm.MAR_COLGANTE) g = -2;
            LairPlan.crystal(b, c * r, g - 3, s * r, c * 7, 12 + 24 * roll(10 + i) + (i == 0 ? 12 : 0), s * 7, 2 + 2.4 * roll(20 + i));
        }
    }

    private void looseNest(Brush b, CampPlan.Places places) {
        Brush.Paint stick = Brush.of("stripped_oak_wood", "stripped_spruce_wood", "spruce_wood");
        int g = b.ground(0, 0) + 1;
        for (int i = 0; i < 34; i++) {
            double a = 2 * Math.PI * roll(i), r = 9 + 4 * roll(40 + i), turn = a + Math.PI / 2 + 0.5 * (roll(80 + i) - 0.5), up = g + (r - 9) * 1.4;
            double x = Math.cos(a) * r, z = Math.sin(a) * r;
            b.tube(x - Math.cos(turn) * 5, up - 1, z - Math.sin(turn) * 5, 0.9, x + Math.cos(turn) * 5, up + 1, z + Math.sin(turn) * 5, 0.8, stick);
        }
        b.disc(0, 0, 0, 9, g - 1, g - 1, (x, y, z) -> chance(x, z, 523) < 0.5 ? "hay_block" : "brown_wool");
        for (int i = 0; i < 3; i++) b.ball(Math.cos(i * 2.1) * 4, g + 2, Math.sin(i * 2.1) * 4, 2.3, 3.1, 2.3, 0, (x, y, z) -> "calcite");
        places.chest(0, g, 0, "south");
    }

    /** Rocas apiladas en un equilibrio que no debería aguantar. */
    private void balancedRocks(Brush b) {
        double y = b.ground(0, 0);
        for (int i = 0; i < 5; i++) {
            double r = 7.4 - i * 0.9 + 2 * roll(i), tall = r * (0.55 + 0.3 * roll(10 + i));
            b.ball(3 * (roll(20 + i) - 0.5), y + tall, 3 * (roll(30 + i) - 0.5), r, tall, r, 0, (x, q, z) -> noise(x / 5.0, z / 5.0 + q / 3.0, 524) > 0.35 ? "amethyst_block" : Blocks.RIFT_STONE);
            y += tall * 1.86;
        }
    }

    private void hangingTree(Brush b) {
        double tall = 13 + 9 * roll(1);
        b.path((x, y, z) -> "stripped_warped_hyphae", 0, -4, 0, 2.4, 2, tall * 0.6, 0, 1.6, -1, tall, 1, 1);
        for (int i = 0; i < 5; i++) {
            double a = i * 1.26, c = Math.cos(a) * 6, s = Math.sin(a) * 6;
            b.ball(c, tall + 1, s, 6, 2.8, 6, 1.5, (x, y, z) -> Brush.chance(x, y, z, 525) < 0.06 ? "sea_lantern" : "azalea_leaves[persistent=true]");
            for (int v = 0; v < 4; v++) {
                int x = (int) (c + 8 * (roll(i * 9 + v) - 0.5)), z = (int) (s + 8 * (roll(i * 9 + v + 50) - 0.5));
                b.box(x, (int) tall - 3 - (int) (7 * roll(i * 9 + v + 90)), z, x, (int) tall, z, "azalea_leaves[persistent=true]");
            }
        }
    }

    // ── Blanco Sin Fin ────────────────────────────────────────────────────────

    private void slab(Brush b) {
        int tall = 26 + (int) (26 * roll(1)), g = b.ground(0, 0);
        b.box(-4, g - 3, -1, 4, g + tall, 1, Blocks.WHITE);
        if (roll(2) < 0.5) b.box(-1, g + tall / 2, -1, 1, g + tall / 2 + 2, 1, "sea_lantern");
    }

    private void saltTeeth(Brush b) {
        for (int i = 0; i < 11; i++) {
            double a = i * 2.4, r = 2.6 * i, tall = 6 + 17 * roll(i) * (1 - i / 16.0);
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r), g = b.ground(x, z);
            b.tube(x, g - 2, z, 1.6 + tall * 0.1, x + 2 * (roll(20 + i) - 0.5), g + tall, z, 0.5, (q, y, w) -> noise(q / 3.0, y / 5.0, 526) > 0.4 ? "calcite" : Blocks.SALT);
        }
    }

    /** Una expedición entera, parada a media zancada dentro del hielo. */
    private void frozen(Brush b, CampPlan.Places places) {
        for (int i = 0; i < 6; i++) {
            int x = i * 5 - 13, z = (int) (4 * Math.sin(i * 1.3)), g = b.ground(x, z) + 1;
            b.box(x - 1, g - 1, z - 1, x + 1, g + 3, z + 1, i % 2 == 0 ? "packed_ice" : "blue_ice");
            b.box(x, g, z, x, g + 1, z, i == 0 ? "orange_wool" : "gray_wool");
            b.set(x, g + 2, z, "carved_pumpkin[facing=west]");
            b.box(x - 1, g + 1, z, x - 1, g + 2, z, "ice");
        }
        places.chest(17, b.ground(17, 0) + 1, 0, "west");
    }

    /** Una escalera que sube a ninguna parte. */
    private void stairs(Brush b) {
        int g = b.ground(0, 0), steps = 22 + (int) (16 * roll(1));
        for (int i = 0; i < steps; i++) {
            int x = i - steps / 2;
            if (Math.abs(x) > REACH - 2) continue;
            b.box(x, g + i - (i < 5 ? i + 2 : 2), -3, x, g + i, 3, Blocks.WHITE);
        }
    }

    // ── Las Fraguas ───────────────────────────────────────────────────────────

    private void columns(Brush b) {
        for (int gx = -5; gx <= 5; gx++) {
            for (int gz = -5; gz <= 5; gz++) {
                double x = gx * 5 + (gz & 1) * 2.5, z = gz * 4.3, d = Math.hypot(x, z);
                if (d > 25) continue;
                int g = b.ground((int) x, (int) z), tall = (int) ((26 - d) * (0.5 + 0.9 * chance(gx, gz, seed)));
                boolean hot = chance(gx, gz, seed + 1) < 0.12;
                b.disc(x, z, 0, 2.6, g - 3, g + tall, (q, y, w) -> hot && y == g + tall ? "magma_block" : "basalt");
            }
        }
    }

    private void obsidian(Brush b) {
        for (int i = 0; i < 8; i++) {
            double a = i * 2.4, r = 3 * i, c = Math.cos(a), s = Math.sin(a), tall = 12 + 20 * roll(i);
            int g = b.ground((int) (c * r), (int) (s * r));
            b.tube(c * r, g - 3, s * r, 3, c * (r + tall * 0.35), g + tall, s * (r + tall * 0.35), 0.5, (x, y, z) -> Brush.chance(x, y, z, 527) < 0.05 ? "crying_obsidian" : "obsidian");
        }
    }

    // ── Tierra Viva ───────────────────────────────────────────────────────────

    private void eyeball(Brush b) {
        double r = 7 + 5 * roll(1), a = 2 * Math.PI * roll(2), c = Math.cos(a) * 0.8, s = Math.sin(a) * 0.8;
        double y0 = b.ground(0, 0) + r * 0.45;
        b.ball(0, y0, 0, r, (x, y, z) -> {
            double look = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, (x * c + (y - y0) * 0.6 + z * s) / Math.max(1, Math.sqrt(x * x + Brush.sq(y - y0) + z * z))))));
            return look < 13 ? "black_concrete" : look < 31 ? noise(x / 1.5, z / 1.5, 528) > 0 ? "yellow_concrete" : "orange_concrete" : look < 35 ? "black_concrete"
                    : Math.abs(noise(x / 5.0, z / 5.0 + y / 5.0, 529)) < 0.05 ? "red_concrete" : "white_concrete";
        });
        b.disc(0, 0, r * 0.8, r * 1.35, b.ground(0, 0) - 1, b.ground(0, 0) + 2, (x, y, z) -> Blocks.FLESH);
    }

    private void hairs(Brush b) {
        for (int i = 0; i < 26; i++) {
            double x = 52 * (roll(i) - 0.5), z = 52 * (roll(40 + i) - 0.5), tall = 14 + 26 * roll(80 + i);
            int g = b.ground((int) x, (int) z);
            b.path((q, y, w) -> "black_wool", x, g - 2, z, 1, x + 1.5, g + tall * 0.6, z, 0.8, x + 5, g + tall, z + 2, 0.6);
        }
    }

    private void teeth(Brush b) {
        double a = Math.PI * roll(1), c = Math.cos(a), s = Math.sin(a);
        for (int row = -1; row <= 1; row += 2) {
            for (int i = -5; i <= 5; i++) {
                double x = c * i * 5 - s * row * 9, z = s * i * 5 + c * row * 9, tall = 9 + 6 * roll(i + 20 + row * 7);
                int g = b.ground((int) x, (int) z);
                b.path((q, y, w) -> Blocks.BONE, x, g - 3, z, 2.8, x + s * row * 3, g + tall, z - c * row * 3, 0.8);
            }
        }
    }

    private void blisters(Brush b) {
        for (int i = 0; i < 7; i++) {
            double t = i * 2.4, r = 3.4 * i, size = 3 + 4 * roll(i);
            int x = (int) (Math.cos(t) * r), z = (int) (Math.sin(t) * r), g = b.ground(x, z);
            b.ball(x, g, z, size, size * 0.9, size, 1.2, (q, y, w) -> "pink_stained_glass");
            b.ball(x, g, z, size - 1.3, size * 0.9 - 1.3, size - 1.3, 0, (q, y, w) -> Brush.chance(q, y, w, 530) < 0.2 ? "shroomlight" : Blocks.VEIN);
        }
    }
}
