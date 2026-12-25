package com.myhunterxh.dimension.continent;

import static com.myhunterxh.dimension.ShapeNoise.chance;

/** Lo que dejaron las expediciones anteriores: el campamento, los faros y, mucho más viejos que ellas, los sellos. */
public final class CampPlan {

    /** Altura a la que queda la piedra del sello y la luz del faro. */
    public static final int SEAL_Y = 2;
    public static final int BEACON_Y = 1;

    private CampPlan() {}

    /** @param chest dónde hay cofres; {@code log}, dónde hay un cuaderno */
    static void camp(Brush b, Places places) {
        b.disc(0, 0, 0, 25, -1, -1, (x, y, z) -> chance(x, z, 201) < 0.55 ? "coarse_dirt" : chance(x, z, 202) < 0.5 ? "gravel" : Blocks.UMBRA_SOIL);
        // Muelle hacia la bahía (norte), con los últimos tablones sueltos.
        for (int z = -52; z <= -16; z++) {
            for (int x = -3; x <= 3; x++) {
                if (z < -40 && chance(x, z, 203) < (-40 - z) / 14.0) continue;
                b.set(x, -1, z, Math.abs(x) == 3 ? "spruce_log[axis=z]" : "spruce_planks");
            }
            if (z % 7 == 0) for (int side = -1; side <= 1; side += 2) {
                b.box(side * 3, -20, z, side * 3, 1, z, "spruce_log");
                if (z % 14 == 0) b.set(side * 3, 2, z, "lantern");
            }
        }
        // Tres tiendas; una, hundida.
        tent(b, -15, 3, "white_wool", true);
        tent(b, 14, 8, "light_gray_wool", true);
        tent(b, -6, 17, "gray_wool", false);
        // La hoguera, apagada hace mucho.
        b.disc(1, 4, 0, 2.6, -1, -1, (x, y, z) -> "cobblestone");
        b.set(1, 0, 4, "campfire[lit=false]");
        for (int i = 0; i < 4; i++) b.set(1 + (i < 2 ? (i * 2 - 1) * 3 : 0), 0, 4 + (i < 2 ? 0 : (i * 2 - 5) * 3), "stripped_spruce_log[axis=x]");
        // Mástil con lo que queda de la bandera.
        b.box(9, 0, -8, 9, 17, -8, "stripped_spruce_log");
        for (int x = 10; x <= 17; x++) {
            for (int y = 11; y <= 16; y++) if (chance(x, y, 204) > (x - 10) / 11.0) b.set(x, y, -8, y == 13 || y == 14 ? "orange_wool" : "white_wool");
        }
        // Empalizada hacia tierra, reventada desde fuera.
        for (int deg = 8; deg <= 172; deg += 3) {
            if (deg > 74 && deg < 101) continue;
            double a = Math.toRadians(deg);
            int x = (int) Math.round(Math.cos(a) * 24), z = (int) Math.round(Math.sin(a) * 24);
            b.box(x, -1, z, x, 3 + (int) (3 * chance(deg, 1, 205)), z, "spruce_log");
        }
        for (int i = 0; i < 3; i++) { // tres surcos: algo entró por aquí
            b.tube(-6 + i * 6, 0, 32, 1.7, -4 + i * 4, 0, 19, 0.9, (x, y, z) -> y < 0 ? "black_concrete_powder" : Blocks.AIR);
        }
        crates(b, 7, -13);
        crates(b, -18, -5);
        places.chest(8, 0, -11, "south");
        places.chest(-15, 0, 5, "north");
        b.set(-6, 0, -4, "lectern[facing=south]");
        places.log(-6, 0, -4);
        lighthouse(b, 17, -4);
    }

    private static void tent(Brush b, int cx, int cz, String wool, boolean standing) {
        for (int z = -4; z <= 4; z++) {
            for (int x = -4; x <= 4; x++) {
                int y = 4 - Math.abs(x);
                if (!standing) y = Math.min(y, 1 + (z + 4) / 4);
                if (y >= 0 && (standing || chance(x, z, 206) > 0.25)) b.set(cx + x, y, cz + z, wool);
                if (standing && z == 4) for (int in = 0; in < y; in++) b.set(cx + x, in, cz + z, wool);
            }
        }
        if (!standing) return;
        b.set(cx, 3, cz, "lantern[hanging=true]");
        b.set(cx - 2, 0, cz + 1, "hay_block");
        b.set(cx - 2, 0, cz + 2, "hay_block");
    }

    private static void crates(Brush b, int x, int z) {
        b.box(x, 0, z, x + 1, 1, z + 1, "barrel[facing=up]");
        b.set(x + 2, 0, z, "barrel[facing=south]");
        b.set(x, 2, z + 1, "barrel[facing=east]");
        b.set(x - 1, 0, z + 1, "composter");
    }

    static void beacon(Brush b) {
        b.disc(0, 0, 0, 9, -2, -1, Brush.of("cobbled_deepslate", "cobbled_deepslate", "deepslate_tiles"));
        lighthouse(b, 0, 0);
    }

    /** Faro de la expedición. El cristal que se toca queda abajo, a mano; la luz, arriba, para verla de lejos. */
    private static void lighthouse(Brush b, int cx, int cz) {
        for (int y = 0; y <= 21; y++) {
            double r = 5.4 - y * 0.085;
            int level = y;
            b.disc(cx, cz, 0, r, y, y, (x, q, z) -> Math.hypot(x - cx, z - cz) < r - 1.35 ? Blocks.AIR
                    : level < 4 ? "deepslate_bricks" : level / 4 % 2 == 0 ? "white_terracotta" : "orange_terracotta");
        }
        for (int side = -1; side <= 1; side++) b.box(cx + side, 0, cz - 7, cx + side, side == 0 ? 4 : 3, cz - 4, Blocks.AIR); // la puerta
        b.disc(cx, cz, 0, 5.4, 22, 22, Brush.of("deepslate_tiles"));
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45 + 22.5);
            b.box(cx + (int) Math.round(Math.cos(a) * 3.4), 23, cz + (int) Math.round(Math.sin(a) * 3.4), cx + (int) Math.round(Math.cos(a) * 3.4), 26,
                    cz + (int) Math.round(Math.sin(a) * 3.4), "deepslate_tile_wall");
        }
        b.ball(cx, 24.5, cz, 1.7, Brush.of("sea_lantern", "ochre_froglight"));
        b.disc(cx, cz, 0, 4.4, 27, 27, Brush.of("deepslate_tiles"));
        b.disc(cx, cz, 0, 2.6, 28, 28, Brush.of("deepslate_tiles"));
        b.box(cx, 29, cz, cx, 31, cz, "lightning_rod");
        b.set(cx, 0, cz, "polished_deepslate");
        b.set(cx, BEACON_Y, cz, Blocks.BEACON);
    }

    /** Sello: una losa partida con una piedra dentro, y seis más pequeñas alrededor. */
    static void seal(Brush b, Realm realm, int index) {
        Brush.Paint rock = Brush.of(rockOf(realm), rockOf(realm), Blocks.BRICK);
        b.disc(0, 0, 0, 7, -2, -1, Brush.of(Blocks.BRICK, rockOf(realm), "polished_blackstone"));
        for (int side = -1; side <= 1; side += 2) {
            for (int y = 0; y <= 17 + (side > 0 ? 4 : 0); y++) {
                int lean = y / 7, wide = y > 13 ? 1 : 2;
                b.box(side * 2 + side * lean - (side < 0 ? wide - 1 : 0), y, -1, side * 2 + side * lean + (side > 0 ? wide - 1 : 0), y, 1, rock);
            }
        }
        b.box(-1, 0, -1, 1, SEAL_Y - 1, 1, "polished_blackstone");
        b.set(0, SEAL_Y, 0, Blocks.SEAL);
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + index * 20);
            int x = (int) Math.round(Math.cos(a) * 6), z = (int) Math.round(Math.sin(a) * 6);
            b.box(x, 0, z, x, 1 + (int) (3 * chance(i, index, 207)), z, rock);
        }
    }

    static String rockOf(Realm realm) {
        return switch (realm) {
            case TIERRA_ROJA -> Blocks.RED_ROCK;
            case DUNAS -> Blocks.BONE;
            case SELVA -> "mossy_cobblestone";
            case GRIETA -> Blocks.RIFT_STONE;
            case BLANCO -> Blocks.WHITE;
            case FRAGUAS -> "basalt";
            case TIERRA_VIVA -> Blocks.FLESH;
            default -> Blocks.UMBRA;
        };
    }

    /** Cofres y cuadernos: los rellena quien coloca el plano. */
    public interface Places {
        void chest(int x, int y, int z, String facing);

        void log(int x, int y, int z);
    }
}
