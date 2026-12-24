package com.myhunterxh.dimension.continent;

import static com.myhunterxh.dimension.ShapeNoise.chance;
import static com.myhunterxh.dimension.ShapeNoise.noise;

/**
 * Las cinco guaridas. Ninguna tiene dueño a la vista: se ve dónde duerme la Calamidad, no la Calamidad. Todas comparten
 * el altar del centro ({@link #ALTAR_Y}) y un círculo despejado a su alrededor, que es donde se aguanta su aliento.
 */
public final class LairPlan {

    /** Altura del altar sobre el suelo del centro, y radio libre a su alrededor. */
    public static final int ALTAR_Y = 2;
    public static final int CLEAR = 13;

    private LairPlan() {}

    static void draw(Brush b, Realm realm) {
        switch (realm) {
            case TIERRA_ROJA -> labyrinth(b);
            case DUNAS -> belfry(b);
            case SELVA -> glade(b);
            case GRIETA -> nest(b);
            case BLANCO -> whiteRoom(b);
            default -> { }
        }
    }

    /** Tarima de dos escalones con el altar encima. */
    private static void altar(Brush b, String step, String light) {
        b.disc(0, 0, 0, 5.4, 0, 0, (x, y, z) -> step);
        b.disc(0, 0, 0, 3.2, 1, 1, (x, y, z) -> step);
        for (int i = 0; i < 4; i++) b.set(i < 2 ? (i * 2 - 1) * 4 : 0, 1, i < 2 ? 0 : (i * 2 - 5) * 4, light);
        b.set(0, ALTAR_Y, 0, Blocks.ALTAR);
    }

    // ── Brion: la Ciudad Laberinto ────────────────────────────────────────────

    /** Cada cuántos bloques hay un muro del laberinto. */
    private static final int LANE = 7;

    private static void labyrinth(Brush b) {
        Brush.Paint wall = (x, y, z) -> {
            double moss = noise((x + z) / 8.0, y / 6.0, 21), worn = noise((x - z) / 5.0, y / 3.0, 20);
            return moss > 0.42 ? "moss_block" : worn > 0.5 ? "cracked_nether_bricks" : y % 5 == 4 ? Blocks.RED_ROCK : "red_nether_bricks";
        };
        b.disc(0, 0, 0, 62, -1, -1, (x, y, z) -> chance(x, z, 22) < 0.5 ? Blocks.RED_LOAM : chance(x, z, 23) < 0.6 ? "red_nether_bricks" : "moss_block");
        for (int ring = 0; ring < 7; ring++) {
            double r = 17 + ring * LANE;
            int tall = 8 + ring % 3 * 2;
            for (int x = -62; x <= 62; x++) {
                for (int z = -62; z <= 62; z++) {
                    double d = Math.hypot(x, z);
                    if (Math.abs(d - r) > 1.1) continue;
                    double a = Math.toDegrees(Math.atan2(z, x)) + 180;
                    if (gap(ring, a, r)) continue;
                    // Muros comidos por arriba: es una ciudad en ruinas.
                    int top = tall - (int) (5 * Math.max(0, noise(x / 9.0, z / 9.0, 24)));
                    b.box(x, 0, z, x, top, z, wall);
                    if (chance(x, z, 25) < 0.025) b.box(x, Math.max(1, top - 5), z, x, top, z, Blocks.VEIN);
                }
            }
            // Tabiques entre un anillo y el siguiente: obligan a rodear.
            if (ring == 6) continue;
            for (int i = 0; i < 3 + ring; i++) {
                double a = Math.toRadians(360.0 * (i + chance(ring, i, 26)) / (3 + ring));
                for (double t = r + 1; t < r + LANE; t += 0.5) {
                    int x = (int) Math.round(Math.cos(a) * t), z = (int) Math.round(Math.sin(a) * t);
                    if (!gapNear(ring, a, r) && !gapNear(ring + 1, a, r + LANE)) b.box(x, 0, z, x, tall - 2, z, wall);
                }
            }
        }
        // Raíces que lo atraviesan todo y el capullo cerrado del centro, colgando de ellas.
        Brush.Paint root = (x, y, z) -> Math.abs(noise((x + z) / 9.0, y / 9.0, 30)) < 0.05 ? Blocks.VEIN : noise(x / 5.0, z / 5.0 + y / 4.0, 35) > 0.35 ? "stripped_mangrove_wood" : "mangrove_wood";
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + 18), c = Math.cos(a), s = Math.sin(a);
            b.path(root, c * 60, -3, s * 60, 3.4, c * 44, 13, s * 44, 3, c * 27, 24, s * 27, 2.6, c * 9, 31, s * 9, 2.2, 0, 34, 0, 2);
        }
        b.ball(0, 25, 0, 10, 12, 10, 2.5, (x, y, z) -> {
            double a = Math.atan2(z, x) * 4 + y * 0.35;
            return Math.sin(a) > 0.82 ? "shroomlight" : Brush.chance(x, y, z, 27) < 0.2 ? "crimson_hyphae" : "nether_wart_block";
        });
        b.ball(0, 25, 0, 4, 5, 4, 0, (x, y, z) -> "shroomlight");
        altar(b, "polished_blackstone", "shroomlight");
    }

    private static double gapAngle(int ring) { return 360 * chance(ring, 7, 28); }

    private static boolean gap(int ring, double a, double r) {
        double half = Math.toDegrees(2.3 / r);
        double g = gapAngle(ring);
        return dist(a, g) < half || dist(a, g + 150 + 40 * chance(ring, 3, 29)) < half;
    }

    private static boolean gapNear(int ring, double radians, double r) {
        double a = Math.toDegrees(radians) + 180, g = gapAngle(ring);
        return dist(a, g) < 18 || dist(a, g + 150 + 40 * chance(ring, 3, 29)) < 18;
    }

    private static double dist(double a, double b) { return com.myhunterxh.dimension.ShapeNoise.angleDist(a, b); }

    // ── Hellbell: el Campanario ───────────────────────────────────────────────

    private static void belfry(Brush b) {
        Brush.Paint bone = (x, y, z) -> Blocks.BONE;
        // Seis costillas que se cierran arriba, como un campanario.
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + 30), c = Math.cos(a), s = Math.sin(a);
            b.path(bone, c * 46, -6, s * 46, 5, c * 50, 20, s * 50, 4.2, c * 41, 45, s * 41, 3.6, c * 22, 62, s * 22, 3, c * 3, 68, s * 3, 2.6);
        }
        b.ball(0, 69, 0, 7, 5, 7, 0, bone);
        // La campana: treinta bloques de cobre viejo, con la boca abierta hacia el altar.
        for (int y = 20; y <= 52; y++) {
            double t = (y - 20) / 32.0, r = 9 + 11 * Math.pow(1 - t, 2.2) + (t > 0.93 ? -6 * (t - 0.93) / 0.07 : 0);
            int level = y;
            b.disc(0, 0, t > 0.9 ? 0 : r - 2.2, r, y, y, (x, q, z) -> level == 24 || level == 25 || level == 44 ? "gold_block"
                    : level == 34 && Math.floorMod(x * 3 + z * 5, 11) < 5 ? Blocks.CINDER
                    : Brush.chance(x, q, z, 31) < 0.3 ? "weathered_copper" : Brush.chance(x, q, z, 32) < 0.25 ? "exposed_copper" : "oxidized_copper");
        }
        b.tube(0, 52, 0, 1.6, 0, 68, 0, 1.6, (x, y, z) -> "chiseled_deepslate");
        b.tube(0, 28, 0, 1.4, 0, 50, 0, 1.4, (x, y, z) -> "chiseled_deepslate"); // el badajo
        b.ball(0, 24, 0, 4.2, (x, y, z) -> "netherite_block");
        // Suelo agrietado en círculos, como si hubiera sonado muchas veces.
        b.skin(0, 0, 58, (x, y, z) -> {
            double d = Math.hypot(x, z) + 1.5 * noise(x / 7.0, z / 7.0, 33);
            return Math.floorMod((int) d, 9) < 2 ? "soul_sand" : d < 40 && chance(x, z, 34) < 0.1 ? Blocks.BONE : null;
        });
        altar(b, "bone_block", "ochre_froglight");
    }

    // ── Ai: el claro ──────────────────────────────────────────────────────────

    private static void glade(Brush b) {
        b.skin(0, 0, 60, (x, y, z) -> chance(x, z, 41) < 0.8 ? Blocks.MUTE_MOSS : "moss_block");
        // Estanque de niebla alrededor del altar, con cuatro pasos.
        b.disc(0, 0, 14, 24, -4, -1, (x, y, z) -> y == -4 ? "sea_lantern" : Math.abs(x) < 2 || Math.abs(z) < 2 ? "smooth_quartz" : Blocks.WATER);
        // Doce árboles pálidos inclinados hacia el centro, cada uno con un hueco como una cara.
        Brush.Paint bark = (x, y, z) -> noise((x - z) / 2.5, y / 11.0, 44) > 0.38 ? "stripped_pale_oak_wood" : "pale_oak_wood";
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(i * 30 + 15), c = Math.cos(a), s = Math.sin(a), tall = 34 + 10 * chance(i, 1, 42);
            b.path(bark, c * 45, -4, s * 45, 4.6, c * 43, tall * 0.5, s * 43, 3.4, c * 31, tall, s * 31, 2.4, c * 17, tall + 6, s * 17, 1.4);
            for (int k = 0; k < 4; k++) {
                double r = 38 - k * 7;
                b.ball(c * r, tall - 2 + k * 2, s * r, 6.5 - k * 0.6, 3.2, 6.5 - k * 0.6, 0,
                        (x, y, z) -> Brush.chance(x, y, z, 43) < 0.12 ? Blocks.MUTE_LAMP : Blocks.MUTE_LEAVES + "[persistent=true]");
            }
            face(b, c * 41.6, 11, s * 41.6, -c, -s);
        }
        // Lo que flota: esferas de luz fría, inmóviles.
        for (int i = 0; i < 9; i++) {
            double a = i * 2.4, r = 9 + 2.6 * i;
            b.ball(Math.cos(a) * r, 13 + i * 2.2, Math.sin(a) * r, 1.7, (x, y, z) -> "pearlescent_froglight");
        }
        altar(b, "smooth_quartz", "pearlescent_froglight");
    }

    /** Dos ojos y una boca abierta, mirando hacia (dx, dz). */
    private static void face(Brush b, double x, double y, double z, double dx, double dz) {
        double px = -dz, pz = dx;
        for (int eye = -1; eye <= 1; eye += 2) b.ball(x + px * eye * 1.7 + dx, y + 3, z + pz * eye * 1.7 + dz, 1.2, (q, w, e) -> "black_concrete");
        b.ball(x + dx, y - 1, z + dz, 1.5, 2.4, 1.5, 0, (q, w, e) -> "black_concrete");
    }

    // ── Pap: el nido ──────────────────────────────────────────────────────────

    private static void nest(Brush b) {
        b.disc(0, 0, 0, 34, -2, -1, (x, y, z) -> chance(x, z, 51) < 0.5 ? "brown_wool" : chance(x, z, 52) < 0.5 ? "pink_wool" : "hay_block");
        // Cuenco trenzado: palos enormes, cada uno un poco torcido.
        Brush.Paint stick = Brush.of("stripped_oak_wood", "stripped_spruce_wood", "oak_wood", "spruce_wood", "stripped_dark_oak_wood");
        for (int i = 0; i < 74; i++) {
            double a = 2 * Math.PI * chance(i, 1, 53), r = 33 + 9 * chance(i, 2, 53), up = (r - 32) * 1.5 + 4 * chance(i, 3, 53);
            double turn = a + (chance(i, 4, 53) - 0.5) * 0.4 + Math.PI / 2, len = 11 + 8 * chance(i, 5, 53), tilt = 5 * (chance(i, 6, 53) - 0.5);
            double x = Math.cos(a) * r, z = Math.sin(a) * r;
            b.tube(x - Math.cos(turn) * len, up - tilt, z - Math.sin(turn) * len, 1.5, x + Math.cos(turn) * len, up + tilt, z + Math.sin(turn) * len, 1.1, stick);
        }
        // Huevos, unos enteros y otros abiertos por dentro.
        for (int i = 0; i < 7; i++) {
            double a = Math.toRadians(i * 51 + 10), x = Math.cos(a) * 23, z = Math.sin(a) * 23, size = 4.6 + 2.2 * chance(i, 9, 54);
            boolean open = i % 3 == 1;
            b.ball(x, size * 0.9, z, size, size * 1.35, size, 1.4, (q, y, w) -> open && y > size * 1.2 + 1.5 * noise(q / 2.0, w / 2.0, 55) ? null
                    : Brush.chance(q, y, w, 56) < 0.13 ? "pink_terracotta" : "calcite");
        }
        // Lo que guarda: el brillo de todo lo que alguna vez le gustó a alguien.
        b.disc(0, 0, 7, 17, 0, 0, (x, y, z) -> chance(x, z, 57) < 0.05 ? "gold_block" : chance(x, z, 58) < 0.05 ? "lantern" : null);
        for (int i = 0; i < 5; i++) {
            double a = Math.toRadians(i * 72 + 40);
            crystal(b, Math.cos(a) * 52, -2, Math.sin(a) * 52, Math.cos(a) * 8, 22 + 12 * chance(i, 4, 59), Math.sin(a) * 8, 4.5);
        }
        altar(b, "pink_concrete", "shroomlight");
    }

    static void crystal(Brush b, double x, double y, double z, double leanX, double tall, double leanZ, double wide) {
        // Vetas a lo largo, como en un cristal de verdad.
        Brush.Paint p = (q, w, e) -> noise((q - e) / 3.0, (w + q) / 19.0, 61) > 0.3 ? "amethyst_block" : Blocks.RIFT_CRYSTAL;
        b.tube(x, y, z, wide, x + leanX * 0.8, y + tall * 0.8, z + leanZ * 0.8, wide * 0.78, p);
        b.tube(x + leanX * 0.8, y + tall * 0.8, z + leanZ * 0.8, wide * 0.78, x + leanX, y + tall, z + leanZ, 0.6, p);
    }

    // ── Zobae: la sala blanca ─────────────────────────────────────────────────

    private static void whiteRoom(Brush b) {
        b.disc(0, 0, 0, 62, -3, -1, (x, y, z) -> y < -1 ? "smooth_quartz" : Math.floorMod(x, 8) == 0 || Math.floorMod(z, 8) == 0 ? "light_gray_concrete" : Blocks.WHITE);
        // Una cuadrícula de pilares sin una sola marca, cada uno con alguien dentro.
        for (int gx = -3; gx <= 3; gx++) {
            for (int gz = -3; gz <= 3; gz++) {
                int x = gx * 16, z = gz * 16;
                double d = Math.hypot(x, z);
                if (d < CLEAR + 6 || d > 56) continue;
                int tall = 22 + (int) (d * 0.35) + (int) (8 * chance(gx, gz, 71));
                b.box(x - 3, 0, z - 3, x + 3, tall, z + 3, Blocks.WHITE);
                if (chance(gx, gz, 72) > 0.62) continue;
                // El hueco mira al altar; dentro del hielo, una silueta.
                boolean alongX = Math.abs(x) >= Math.abs(z);
                int face = -Integer.signum(alongX ? x : z);
                for (int side = -1; side <= 1; side++) {
                    for (int y = 1; y <= 4; y++) {
                        String in = side == 0 && y <= 3 ? y == 3 ? "gray_concrete" : "black_concrete" : "blue_ice";
                        b.set(alongX ? x + face * 2 : x + side, y, alongX ? z + side : z + face * 2, in);
                        b.set(alongX ? x + face * 3 : x + side, y, alongX ? z + side : z + face * 3, "ice");
                    }
                }
            }
        }
        // Techo partido: un anillo suspendido que no se apoya en nada.
        for (int i = 0; i < 40; i++) {
            if (chance(i, 0, 73) < 0.2) continue;
            double a = Math.toRadians(i * 9);
            int x = (int) Math.round(Math.cos(a) * 24), z = (int) Math.round(Math.sin(a) * 24), y = 38 + (int) (3 * noise(i / 5.0, 0, 74));
            b.box(x - 1, y, z - 1, x + 1, y + 2, z + 1, i % 5 == 0 ? "sea_lantern" : Blocks.WHITE);
        }
        altar(b, "smooth_quartz", "sea_lantern");
    }
}
