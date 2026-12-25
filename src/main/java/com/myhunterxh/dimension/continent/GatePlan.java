package com.myhunterxh.dimension.continent;

import com.myhunterxh.dimension.ShapeNoise;

/**
 * Las Puertas del Confín. Dos hojas de noventa bloques sobre el canal, entre dos torres, con un ojo encima y dos
 * guardianes de piedra delante. {@code y = 0} es la superficie del agua; la isla queda hacia {@code -z}.
 */
public final class GatePlan {

    /** Media anchura del hueco, y desde qué altura hasta cuál llegan las hojas. */
    public static final int HALF = ContinentShape.CANAL;
    public static final int BOTTOM = -18;
    public static final int TOP = 90;
    /** Grosor de una hoja: de {@code -THICK} a {@code THICK}. */
    public static final int THICK = 1;

    private GatePlan() {}

    /** Bloque de las hojas cerradas en un punto. {@code x} de {@code -HALF} a {@code HALF}. */
    public static String door(int x, int y) {
        int ax = Math.abs(x);
        if (ax == 0) return Blocks.CONFIN;                       // la junta
        if (ax >= HALF - 1 || y <= BOTTOM + 1 || y >= TOP - 1) return Blocks.BRICK;
        // Un árbol de luz partido entre las dos hojas: raíces abajo, copa arriba y ocho frutos, uno por Calamidad.
        double cx = ax, cy = y;
        if (ax <= 2 && y > 6 && y < 52 && (ax == 1 || y < 20)) return Blocks.RUNE;
        for (int i = 0; i < 4; i++) {
            double fx = 5.5 + i * 4.6, fy = 76 - i * i * 2.9;
            double d = Math.hypot(cx - fx, cy - fy);
            if (d < 2.3) return i == 0 ? "sea_lantern" : Blocks.RUNE;
            if (d < 3.4) return "polished_blackstone";
            // Rama desde el tronco hasta el fruto.
            double t = (cy - 40 + i * 3) / (fy - 40 + i * 3);
            if (t > 0 && t < 1 && Math.abs(cx - fx * Math.pow(t, 0.62)) < 0.7) return Blocks.RUNE;
            // Raíz.
            double down = (8 - cy) / 17.0;
            if (down > 0 && down < 1 && Math.abs(cx - (2 + (3 + i * 5) * Math.pow(down, 0.7))) < 0.7) return Blocks.RUNE;
        }
        return y % 18 == 0 || ax % 12 == 0 ? "polished_blackstone" : Blocks.DOOR;
    }

    static void draw(Brush b) {
        Brush.Paint wall = (x, y, z) -> ShapeNoise.noise((x + z) / 9.0, y / 6.0, 5) > 0.42 ? Blocks.CONFIN : Blocks.BRICK;
        // Torres: se estrechan en tres cuerpos.
        for (int side = -1; side <= 1; side += 2) {
            tower(b, side, 0, 20, 27, BOTTOM - 8, 58, wall);
            tower(b, side, 0, 17, 23, 58, 104, wall);
            tower(b, side, 2, 14, 18, 104, 132, wall);
            int in = side * (HALF + 1), out = side * (HALF + 31);
            // Costillas y ventanas encendidas en la cara que mira al mar.
            for (int rib = 0; rib < 4; rib++) {
                int x = side * (HALF + 4 + rib * 8);
                b.box(x - 1, BOTTOM, -23 + rib, x + 1, 96 - rib * 12, -17, wall);
                for (int y = 14; y < 88 - rib * 12; y += 12) b.box(x + side * 4 - (side + 1) / 2, y, -21, x + side * 4 + (1 - side) / 2, y + 4, -20, Blocks.RUNE);
            }
            b.box(Math.min(in, out), 100, -21, Math.max(in, out), 103, 21, "polished_blackstone");
            // Braseros en lo alto.
            int cx = side * (HALF + 16);
            b.ball(cx, 134, 0, 8, 6, 8, 0, Brush.of(Blocks.BRICK, Blocks.BRICK, "polished_blackstone"));
            b.disc(cx, 0, 0, 6, 137, 139, Brush.of("magma_block", "magma_block", Blocks.CINDER, "shroomlight"));
        }
        // Dintel, con el arco por debajo y el ojo encima.
        for (int x = -HALF - 4; x <= HALF + 4; x++) {
            int arch = TOP + 1 + (int) Math.round(8 * ShapeNoise.smooth(Math.abs(x) / (double) HALF)) - 8;
            b.box(x, Math.max(TOP + 1, arch), -13, x, 118 + (int) (6 * Math.cos(x / 18.0)), 13, wall);
        }
        for (int x = -19; x <= 19; x++) {
            for (int y = 92; y <= 124; y++) {
                double u = x / 17.0, v = (y - 108) / (8.5 * Math.sqrt(Math.max(0, 1 - u * u)) + 0.01);
                if (Math.abs(u) >= 1 || Math.abs(v) > 1.25) continue;
                double iris = Math.hypot(x, y - 108);
                String block = Math.abs(v) > 0.95 ? "polished_blackstone" : iris < 2.4 ? "black_concrete" : iris < 6.6 ? Blocks.RUNE
                        : iris < 7.8 ? "polished_blackstone" : "smooth_quartz";
                b.box(x, y, -15, x, y, -13, block);
            }
        }
        // Las hojas, cerradas, y el hueco por el que se pasa.
        b.box(-HALF, BOTTOM, -12, HALF, -1, 12, Blocks.WATER);
        for (int x = -HALF; x <= HALF; x++) {
            for (int y = BOTTOM; y <= TOP; y++) b.box(x, y, -THICK, x, y, THICK, door(x, y));
        }
        for (int side = -1; side <= 1; side += 2) guardian(b, side * 62, -44, side);
    }

    private static void tower(Brush b, int side, int inset, int deep, int wide, int from, int to, Brush.Paint wall) {
        int in = side * (HALF + 1 + inset), out = side * (HALF + 5 + wide);
        b.box(Math.min(in, out), from, -deep, Math.max(in, out), to, deep, wall);
    }

    /** Un encapuchado de noventa bloques con las manos sobre una espada clavada en el fondo. */
    private static void guardian(Brush b, int cx, int cz, int side) {
        Brush.Paint robe = (x, y, z) -> (Math.floorMod(x + z / 2, 7) < 2 && y < 60) ? Blocks.CONFIN : ShapeNoise.noise((x + z) / 6.0, y / 14.0, 9) > 0.5 ? "polished_blackstone" : Blocks.BRICK;
        Brush.Paint plain = (x, y, z) -> ShapeNoise.noise((x + z) / 7.0, y / 7.0, 10) > 0.45 ? Blocks.CONFIN : Blocks.BRICK;
        b.tube(cx, -30, cz, 19, cx, 26, cz, 15, robe);
        b.tube(cx, 26, cz, 15, cx, 58, cz, 12, robe);
        b.ball(cx, 62, cz, 17, 9, 11, 0, plain);                         // hombros
        b.ball(cx, 80, cz, 9.5, 12, 10, 0, plain);                       // capucha
        b.ball(cx, 78, cz - 7, 6, 8, 6, 0, (x, y, z) -> "black_concrete"); // la sombra de dentro
        for (int eye = -1; eye <= 1; eye += 2) b.box(cx + eye * 3, 79, cz - 13, cx + eye * 3, 80, cz - 12, Blocks.RUNE);
        for (int arm = -1; arm <= 1; arm += 2) {
            b.path(plain, cx + arm * 15, 60, cz, 6, cx + arm * 15, 42, cz - 9, 5.5, cx + arm * 3, 38, cz - 18, 4);
        }
        b.box(cx - 2, -30, cz - 21, cx + 2, 34, cz - 19, Brush.of("polished_blackstone", "polished_blackstone", Blocks.CONFIN));
        b.box(cx - 9, 34, cz - 22, cx + 9, 37, cz - 18, "polished_blackstone");
        b.box(cx - 1, 37, cz - 21, cx + 1, 47, cz - 19, Blocks.BRICK);
        b.ball(cx, 49, cz - 20, 2.4, (x, y, z) -> Blocks.RUNE);
    }

    /** Media anchura de las hojas de una puerta sellada, y su alto sin contar el arco. */
    public static final int SEALED_HALF = 17;
    private static final int SEALED_TOP = 50;

    /** Puerta sellada de la Segunda Muralla: más baja, sin guardianes y sin rendija. Mira hacia el centro. */
    static void sealed(Brush b, double towards) {
        double cos = Math.cos(towards), sin = Math.sin(towards);
        Brush.Paint wall = Brush.of(Blocks.BRICK, Blocks.BRICK, Blocks.BRICK, Blocks.CONFIN);
        for (int x = -46; x <= 46; x++) {
            for (int z = -46; z <= 46; z++) {
                int along = (int) Math.round(-x * sin + z * cos), deep = (int) Math.round(x * cos + z * sin), side = Math.abs(along);
                if (side > 34 || deep < -9 || deep > 24) continue;
                int base = Math.min(b.ground(x, z), 0) - 3;
                if (side > 17) {
                    b.box(x, base, z, x, 78 - Math.max(0, -deep) * 2 - (side - 17), z, wall);
                } else if (deep >= -4) {
                    double arch = arch(side);
                    for (int y = base; y <= 78; y++) {
                        if (y >= arch || y < 0) b.set(x, y, z, wall.at(x, y, z));
                        else if (deep >= 0) b.set(x, y, z, deep < SEALED_THICK ? leaf(along, y) : Blocks.AIR); // detrás, el túnel hasta el desfiladero
                    }
                }
            }
        }
    }

    /** Lo gruesas que son. */
    public static final int SEALED_THICK = 2;

    private static double arch(int side) { return SEALED_TOP + 14 * Math.sqrt(1 - Brush.sq(side / 18.0)); }

    private static String leaf(int along, int y) {
        double d = Math.hypot(along, y - 30);
        return along == 0 ? "polished_blackstone" : Math.abs(d - 11) < 1.1 || Math.abs(d - 4) < 0.9 ? Blocks.RUNE : Blocks.DOOR;
    }

    /** Un bloque de las hojas: dónde está, contado desde el centro de la puerta, a cuántas columnas de la junta y de qué es. */
    public record Leaf(int x, int y, int z, int side, String block) {}

    /** Las dos hojas de una puerta sellada, bloque a bloque: para abrirlas y cerrarlas. */
    public static java.util.List<Leaf> sealedLeaves(ContinentSite gate) {
        double towards = Math.atan2(gate.z - com.myhunterxh.dimension.island.IslandShape.CENTER_Z, gate.x - com.myhunterxh.dimension.island.IslandShape.CENTER_X);
        double cos = Math.cos(towards), sin = Math.sin(towards);
        java.util.List<Leaf> out = new java.util.ArrayList<>();
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                int along = (int) Math.round(-x * sin + z * cos), deep = (int) Math.round(x * cos + z * sin), side = Math.abs(along);
                if (side > SEALED_HALF || deep < 0 || deep >= SEALED_THICK) continue;
                for (int y = 0; y < arch(side); y++) out.add(new Leaf(x, y, z, side, leaf(along, y)));
            }
        }
        return out;
    }
}
