package com.myhunterxh.dimension.continent;

import static com.myhunterxh.dimension.ShapeNoise.chance;
import static com.myhunterxh.dimension.ShapeNoise.fbm;
import static com.myhunterxh.dimension.ShapeNoise.noise;

/** Una maravilla por distrito: algo que se ve desde muy lejos y que nadie de este lado sabría explicar. */
final class WonderPlan {

    private WonderPlan() {}

    static void draw(Brush b, Realm realm) {
        switch (realm) {
            case UMBRAL -> fallenTree(b);
            case TIERRA_ROJA -> hand(b);
            case DUNAS -> titan(b);
            case SELVA -> motherTree(b);
            case GRIETA -> spire(b);
            case BLANCO -> eye(b);
            case FRAGUAS -> chain(b);
            case MAR_COLGANTE -> whale(b);
            case TIERRA_VIVA -> mouth(b);
            default -> { }
        }
    }

    /** El Árbol Caído: un tronco hueco de doscientos bloques. Se puede cruzar por dentro. */
    private static void fallenTree(Brush b) {
        Brush.Paint bark = (x, y, z) -> {
            double a = Math.atan2(y - 9, z) * 9 + noise(x / 16.0, y / 5.0, 81) * 2.4;
            return Math.sin(a) > 0.72 ? "dark_oak_wood" : y > 20 && Brush.chance(x, y, z, 82) < 0.5 ? Blocks.UMBRA_MOSS : Blocks.MUTE_LOG;
        };
        double[] line = new double[11 * 4];
        for (int i = 0; i <= 10; i++) {
            line[i * 4] = -92 + i * 19;
            line[i * 4 + 1] = 9 + 2.5 * noise(i / 2.5, 0, 83);
            line[i * 4 + 2] = 14 * noise(i / 5.0, 3, 84);
            line[i * 4 + 3] = 18.5 - i * 0.75;
        }
        b.path(bark, line);
        double[] inner = line.clone();
        for (int i = 0; i <= 10; i++) inner[i * 4 + 3] = line[i * 4 + 3] - 4;
        inner[0] -= 16;
        inner[40] += 16;
        b.path((x, y, z) -> y < 0 ? y == -1 ? Blocks.UMBRA_MOSS : Blocks.UMBRA_SOIL
                : Brush.chance(x, y, z, 85) < 0.0025 ? "shroomlight" : Blocks.AIR, inner);
        // Raíces arrancadas en un extremo, en abanico.
        for (int i = 0; i < 17; i++) {
            double a = Math.toRadians(i * 21.2), reach = 24 + 13 * chance(i, 1, 86), c = Math.cos(a), s = Math.sin(a);
            b.path(Brush.of(Blocks.MUTE_LOG, Blocks.MUTE_LOG, "dark_oak_wood", Blocks.UMBRA_SOIL), -90, 9 + s * 13, c * 13, 5,
                    -100, 11 + s * reach * 0.62, c * reach * 0.62, 3.2, -95 - 9 * chance(i, 2, 86), 12 + s * reach, c * reach, 1.2);
        }
        for (int i = 0; i < 6; i++) {
            double x = 18 + i * 14, side = i % 2 == 0 ? 1 : -1, tall = 18 + 24 * chance(i, 3, 87);
            b.path(bark, x, 14, side * 8, 5, x + 9, 14 + tall * 0.6, side * 22, 3, x + 16, 14 + tall, side * (30 + 8 * chance(i, 4, 87)), 1);
        }
    }

    /** La Mano: cinco dedos de piedra roja que salen del suelo como si algo hubiera querido subir. */
    private static void hand(Brush b) {
        Brush.Paint skin = (x, y, z) -> {
            double v = noise(x / 7.0 + z / 9.0, y / 5.0, 91);
            return Math.abs(v) < 0.07 ? Blocks.CINDER : v > 0.4 ? "red_terracotta" : Blocks.RED_ROCK;
        };
        int base = b.ground(0, 0) - 6;
        b.path(skin, 0, base - 10, 10, 27, 0, base + 22, 4, 24, 0, base + 40, 0, 25);
        double[][] fingers = {{-24, 42, 38}, {-9, 60, 44}, {7, 64, 45}, {22, 50, 40}};
        for (double[] f : fingers) {
            double x = f[0], tall = f[1], bend = f[2] - 30;
            b.path(skin, x * 0.8, base + 40, 2, 9, x, base + 40 + tall * 0.42, 6, 7.6, x * 1.1, base + 40 + tall * 0.75, -bend * 0.4, 6.6, x * 1.08, base + 40 + tall * 0.95, -bend * 1.9, 5.2);
            b.ball(x * 1.08, base + 41 + tall * 0.95, -bend * 1.9 - 4, 4, 2.4, 4, 0, (q, y, z) -> "blackstone"); // la uña
        }
        b.path(skin, 22, base + 18, 2, 9, 42, base + 36, -4, 8, 47, base + 56, -14, 6.4, 40, base + 70, -22, 4.6);
    }

    /** El Titán: un esqueleto tumbado de más de doscientos bloques. */
    private static void titan(Brush b) {
        Brush.Paint bone = (x, y, z) -> Brush.chance(x, y, z, 101) < 0.07 ? "calcite" : Blocks.BONE;
        // Columna, con una vértebra cada ocho bloques, medio enterrada hacia la cola.
        for (int i = 0; i < 24; i++) {
            double x = -118 + i * 8, z = 16 * Math.sin(i / 5.0), y = b.ground((int) x, (int) z) + (i < 6 ? i - 3 : 4 + 3 * Math.sin(i / 3.5));
            double size = 3 + 2.6 * Math.min(1, i / 9.0);
            b.ball(x, y, z, size * 0.7, size, size, 0, bone);
            b.tube(x, y, z, 1.6, x - 2, y + size * 2.6, z, 0.8, bone);
            if (i < 11 || i > 20) continue;
            double tall = 34 + 14 * Math.sin((i - 10) / 11.0 * Math.PI);
            for (int side = -1; side <= 1; side += 2) {
                double w = tall * 0.62;
                b.path(bone, x, y + 1, z, 2.4, x + 1, y + tall * 0.55, z + side * w * 0.8, 2.3, x + 3, y + tall * 0.75, z + side * w * 1.25, 2,
                        x + 6, y + tall * 0.45, z + side * w * 1.6, 1.7, x + 8, y - 4, z + side * w * 1.5, 1.2);
            }
        }
        // Cráneo, apoyado de lado, con sitio para acampar en cada ojo.
        double z = 16 * Math.sin(24 / 5.0) - 2, y = b.ground(88, (int) z) + 14;
        b.ball(88, y + 3, z, 25, 19, 19, 4, bone);
        b.tube(102, y - 8, z, 13, 115, y - 10, z, 8, bone);
        for (int side = -1; side <= 1; side += 2) {
            b.ball(100, y + 6, z + side * 13, 7.5, (q, w, e) -> Blocks.AIR);
            for (int t = 0; t < 7; t++) b.tube(98 + t * 3.2, y - 13, z + side * (10 - t * 0.7), 1.6, 99 + t * 3.2, y - 23, z + side * (9 - t * 0.7), 0.5, bone);
        }
        b.ball(115, y - 3, z, 4, 3, 5, 0, (q, w, e) -> Blocks.AIR);
    }

    /** El Árbol Madre: ciento sesenta bloques de tronco. Su copa hace de noche debajo. */
    private static void motherTree(Brush b) {
        Brush.Paint bark = (x, y, z) -> {
            double a = Math.atan2(z, x) * 13 + noise(y / 22.0, Math.atan2(z, x) * 2, 111) * 4;
            return Math.sin(a) > 0.86 ? Blocks.MUTE_LAMP : Math.sin(a) > 0.3 ? "dark_oak_wood" : Blocks.MUTE_LOG;
        };
        b.path(bark, 0, -12, 0, 26, 2, 24, 0, 17, -3, 70, 3, 14, 2, 116, -2, 12, 0, 146, 0, 9);
        for (int i = 0; i < 11; i++) { // raíces como murallas
            double a = Math.toRadians(i * 32.7), c = Math.cos(a), s = Math.sin(a), far = 52 + 34 * chance(i, 1, 112);
            int end = b.ground((int) (c * far), (int) (s * far)), mid = b.ground((int) (c * far * 0.55), (int) (s * far * 0.55));
            b.path(bark, c * 12, 26, s * 12, 7, c * 26, 10, s * 26, 5.5, c * far * 0.55, mid + 4, s * far * 0.55, 4.4, c * far, end - 2, s * far, 2.4);
        }
        Brush.Paint leaves = (x, y, z) -> {
            double n = Brush.chance(x, y, z, 113);
            return n < 0.03 ? Blocks.MUTE_LAMP : n < 0.24 ? null : Blocks.MUTE_LEAVES + "[persistent=true]";
        };
        for (int i = 0; i < 17; i++) {
            double a = i * 2.399, far = i < 3 ? 14 : 34 + 46 * chance(i, 2, 114), c = Math.cos(a), s = Math.sin(a), y = 118 + 38 * chance(i, 3, 114) - far * 0.18;
            b.path(bark, 0, 84 + 3 * i, 0, 6, c * far * 0.5, y - 14, s * far * 0.5, 4, c * far, y - 3, s * far, 2);
            double size = 21 + 13 * chance(i, 4, 114);
            b.ball(c * far, y, s * far, size, size * 0.42, size, 3.5, leaves);
            // Lianas de luz.
            for (int v = 0; v < 5; v++) {
                int x = (int) (c * far + (chance(i, v, 115) - 0.5) * size * 1.5), z = (int) (s * far + (chance(i, v, 116) - 0.5) * size * 1.5), len = 10 + (int) (34 * chance(i, v, 117));
                b.box(x, (int) (y - size * 0.3) - len, z, x, (int) (y - size * 0.3), z, (q, w, e) -> Brush.chance(q, w, e, 118) < 0.12 ? Blocks.MUTE_LAMP : Blocks.MUTE_LEAVES + "[persistent=true]");
            }
        }
    }

    /** La Aguja: cristales que han crecido hacia arriba desde antes de que hubiera arriba. */
    private static void spire(Brush b) {
        int base = b.ground(0, 0) - 12;
        LairPlan.crystal(b, 0, base, 0, 10, 122, -6, 13);
        for (int i = 0; i < 13; i++) {
            double a = i * 2.4, r = 12 + 2.6 * i, c = Math.cos(a), s = Math.sin(a);
            LairPlan.crystal(b, c * r, b.ground((int) (c * r), (int) (s * r)) - 6, s * r, c * (10 + i * 1.6), 74 - i * 4, s * (10 + i * 1.6), 7.5 - i * 0.35);
        }
        b.skin(0, 0, 66, (x, y, z) -> chance(x, z, 121) < 0.9 - Math.hypot(x, z) / 66 ? "amethyst_block" : null);
    }

    /** El Ojo: un lago redondo en mitad del blanco. Mira siempre hacia arriba. */
    private static void eye(Brush b) {
        for (int x = -118; x <= 118; x++) {
            for (int z = -118; z <= 118; z++) {
                double u = x / 116.0, lid = 62 * Math.sqrt(Math.max(0, 1 - u * u)), d = Math.hypot(x, z);
                if (Math.abs(u) >= 1 || Math.abs(z) > lid + 7) continue;
                int g = b.ground(x, z);
                double a = Math.atan2(z, x);
                if (Math.abs(z) > lid) {                                                     // el párpado
                    int tall = 5 + (int) Math.round(5 * Math.cos(u * 1.5) - Math.abs(Math.abs(z) - lid - 3.5));
                    b.box(x, g, z, x, g + tall, z, Brush.of("snow_block", "snow_block", Blocks.SALT));
                    continue;
                }
                if (d > 50) {
                    double vein = Math.abs(noise(x / 26.0, z / 13.0, 131));
                    b.box(x, g - 1, z, x, g, z, vein < 0.03 ? "red_stained_glass" : Blocks.WHITE);
                } else if (d > 16) {
                    double ray = noise(a * 15, d / 40, 132);
                    String iris = d > 47 ? "blue_concrete" : d < 19 ? "gold_block" : ray > 0.28 ? "light_blue_concrete" : ray < -0.3 ? "blue_ice" : "packed_ice";
                    int dip = (int) ((50 - d) / 8);
                    b.box(x, g - dip - 1, z, x, g - dip, z, iris);
                    b.box(x, g - dip + 1, z, x, g, z, Blocks.AIR);
                } else {                                                                     // la pupila, sin fondo
                    b.box(x, g - 5, z, x, g, z, Blocks.AIR);
                    b.box(x, -DEEP, z, x, g - 6, z, d > 14.6 ? "black_concrete" : Blocks.AIR);
                    b.set(x, -DEEP, z, d < 5 ? "sea_lantern" : "black_concrete");
                    if (d <= 14.6) b.box(x, -DEEP + 1, z, x, -DEEP + 5, z, Blocks.WATER);
                }
            }
        }
    }

    /** Hasta dónde bajan la pupila del Ojo y la garganta de la Boca. */
    private static final int DEEP = 40;

    /** La Cadena: sujetaba algo. Está rota por arriba. */
    private static void chain(Brush b) {
        Brush.Paint iron = (x, y, z) -> {
            double rust = noise((x + z) / 5.0, y / 5.0, 141);
            return Math.abs(rust) < 0.035 ? Blocks.CINDER : rust > 0.2 ? "polished_basalt" : "polished_blackstone";
        };
        double x = -88, y = b.ground(-88, 0) - 2;
        for (int i = 0; i < 9; i++) {
            double t = i / 8.0, nx = x + 21 - 5 * t, ny = y + 8 + 15 * t;
            link(b, iron, x, y, nx, ny, i % 2 == 0, i == 8);
            x = nx - 2;
            y = ny - 1;
        }
        b.ball(-94, b.ground(-94, 0), 0, 20, 12, 20, 0, Brush.of("blackstone", "basalt", "blackstone", Blocks.CINDER));
    }

    /** Un eslabón ovalado entre dos puntos, de canto o tumbado. */
    private static void link(Brush b, Brush.Paint iron, double x1, double y1, double x2, double y2, boolean flat, boolean broken) {
        double[] points = new double[17 * 4];
        double len = Math.hypot(x2 - x1, y2 - y1), ux = (x2 - x1) / len, uy = (y2 - y1) / len, cx = (x1 + x2) / 2, cy = (y1 + y2) / 2;
        int count = broken ? 11 : 17;
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI / 8 + Math.PI * 0.6, along = Math.cos(a) * (len / 2 + 4), side = Math.sin(a) * 7.5;
            points[i * 4] = cx + ux * along - (flat ? 0 : uy * side);
            points[i * 4 + 1] = cy + uy * along + (flat ? 0 : ux * side);
            points[i * 4 + 2] = flat ? side : 0;
            points[i * 4 + 3] = 3.1;
        }
        b.path(iron, java.util.Arrays.copyOf(points, count * 4));
    }

    /** La Ballena: un fósil entero, suspendido donde se murió. */
    private static void whale(Brush b) {
        Brush.Paint bone = (x, y, z) -> Brush.chance(x, y, z, 151) < 0.1 ? "prismarine" : Blocks.BONE;
        for (int i = 0; i < 26; i++) {
            double x = -96 + i * 6.6, y = 10 * Math.sin(i / 6.0), size = 1.8 + 3.4 * Math.sin(Math.PI * Math.min(1, i / 22.0));
            b.ball(x, y, 0, size * 0.75, size, size, 0, bone);
            if (i > 8 && i < 21) {
                double w = 24 * Math.sin((i - 8) / 13.0 * Math.PI) + 5;
                for (int side = -1; side <= 1; side += 2) {
                    b.path(bone, x, y, 0, 1.8, x + 1, y - w * 0.3, side * w, 1.8, x + 3, y - w * 1.1, side * w * 1.1, 1.5, x + 6, y - w * 1.65, side * w * 0.55, 1);
                }
            }
        }
        b.path(bone, 72, 0, 0, 13, 92, -4, 0, 10, 118, -10, 0, 3.4);
        for (int side = -1; side <= 1; side += 2) {
            b.path(bone, 66, -10, side * 9, 3, 92, -21, side * 11, 2.6, 116, -17, side * 3, 1.8);
            b.ball(74, 1, side * 11, 4.4, (x, y, z) -> Blocks.AIR);
            b.ball(74, 1, side * 7, 2, (x, y, z) -> "sea_lantern");
            b.path(bone, 40, -18, side * 24, 3, 30, -32, side * 46, 2.6, 14, -38, side * 58, 1.2);     // aletas
            b.path(bone, -96, -9, 0, 2.6, -110, -6, side * 16, 2.2, -120, -2, side * 30, 1);            // cola
        }
        b.ball(20, -52, 0, 34, 9, 26, 0, (x, y, z) -> y > -46 + 2 * noise(x / 9.0, z / 9.0, 152) ? "moss_block" : Blocks.RIFT_STONE); // la isla que se la llevó
    }

    /** La Boca. No está claro que esté dormida. */
    private static void mouth(Brush b) {
        for (int x = -84; x <= 84; x++) {
            for (int z = -84; z <= 84; z++) {
                double d = Math.hypot(x, z * 1.25) + 3 * fbm(x / 20.0, z / 20.0, 2, 161);
                if (d > 78) continue;
                int g = b.ground(x, z);
                if (d > 56) {                                                                // el labio
                    int tall = (int) Math.round(11 * Math.sqrt(1 - Brush.sq((d - 67) / 11.5)));
                    if (tall > 0) b.box(x, g - 2, z, x, Math.max(g, 0) + tall, z, (q, y, w) -> Math.abs(noise(q / 11.0 + y / 9.0, w / 11.0, 162)) < 0.06 ? Blocks.VEIN : Blocks.FLESH);
                    continue;
                }
                int deep = (int) (DEEP - 4 - 24 * Math.pow(d / 56, 5));
                b.box(x, -deep, z, x, Math.max(g, 12), z, Blocks.AIR);
                b.box(x, -deep - 3, z, x, -deep - 1, z, (q, y, w) -> Brush.chance(q, y, w, 163) < 0.3 ? Blocks.VEIN : Blocks.FLESH);
                if (deep > DEEP - 8) b.set(x, -deep, z, "nether_wart_block");
            }
        }
        for (int row = 0; row < 3; row++) {
            int count = 30 - row * 6;
            for (int i = 0; i < count; i++) {
                double a = 2 * Math.PI * (i + row * 0.5) / count, r = 56 - row * 8, c = Math.cos(a) * r, s = Math.sin(a) * r / 1.25, tall = 19 - row * 3 + 6 * chance(i, row, 164);
                b.path((x, y, z) -> Blocks.BONE, c, 2 - row * 11, s, 3.6, c * 0.94, 2 - row * 11 + tall * 0.6, s * 0.94, 2.6, c * 0.8, 2 - row * 11 + tall, s * 0.8, 0.8);
            }
        }
        b.path((x, y, z) -> Brush.chance(x, y, z, 165) < 0.25 ? "red_wool" : "pink_concrete", 0, -DEEP + 6, 4, 13, 6, -DEEP + 13, -10, 10, 22, -DEEP + 22, -22, 6); // la lengua
    }
}
