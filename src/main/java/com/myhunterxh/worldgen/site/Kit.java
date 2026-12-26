package com.myhunterxh.worldgen.site;

import static com.myhunterxh.worldgen.site.SitePen.of;
import static com.myhunterxh.worldgen.site.SitePen.stair;
import static com.myhunterxh.worldgen.site.SitePen.top;

import com.myhunterxh.dimension.continent.Brush.Paint;

/** Piezas que se repiten de un edificio a otro. */
final class Kit {

    static final Paint STONE = of("stone_bricks", "stone_bricks", "stone_bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks");
    static final Paint PATH = of("gravel", "dirt_path", "dirt_path", "dirt_path", "coarse_dirt", "gravel");

    private Kit() {}

    /**
     * De qué está hecha una fachada: zócalo, postes, relleno, viga, cristal, contraventana y alféizar. Lo que sea {@code null} no se pone.
     */
    record Look(String base, String post, String fill, String beam, String glass, String shutter, String sill) {}

    /** Las cuatro paredes con postes cada {@code every} bloques y una ventana entre cada dos. {@code y1} es la primera fila sobre el suelo. */
    static void shell(SitePen p, Look look, int x1, int y1, int z1, int x2, int y2, int z2, int every) {
        p.clear(x1 + 1, y1, z1 + 1, x2 - 1, y2, z2 - 1);
        front(p, look, "north", x1, x2, z1, y1, y2, every);
        front(p, look, "south", x1, x2, z2, y1, y2, every);
        front(p, look, "west", z1, z2, x1, y1, y2, every);
        front(p, look, "east", z1, z2, x2, y1, y2, every);
    }

    /** Una sola pared, de {@code from} a {@code to}, en la línea {@code at}, que mira hacia {@code side}. */
    static void front(SitePen p, Look look, String side, int from, int to, int at, int y1, int y2, int every) {
        boolean alongX = side.equals("north") || side.equals("south");
        int out = side.equals("north") || side.equals("west") ? -1 : 1;
        for (int i = from; i <= to; i++) {
            int along = Math.min(i - from, to - i) % every;
            boolean post = along == 0, window = look.glass != null && along == every / 2;
            for (int y = y1; y <= y2; y++) {
                boolean pane = window && y > y1 && y < y2 - 1;
                String block = post ? look.post : y == y2 ? look.beam + "[axis=" + (alongX ? "x" : "z") + "]" : y == y1 ? look.base : pane ? look.glass : look.fill;
                put(p, alongX, i, y, at, block);
                if (pane && look.shutter != null) for (int d = -1; d <= 1; d += 2) {
                    if (every > 2) put(p, alongX, i + d, y, at + out, look.shutter + "[open=true,facing=" + side + "]");
                }
            }
            if (window && look.sill != null) put(p, alongX, i, y1, at + out, top(look.sill));
        }
    }

    private static void put(SitePen p, boolean alongX, int i, int y, int at, String block) {
        if (alongX) p.set(i, y, at, block);
        else p.set(at, y, i, block);
    }

    /** Farola de camino. */
    static void lampPost(SitePen p, int x, int z, String foot, String pole, String lantern) {
        p.set(x, 1, z, foot);
        p.post(x, z, 2, 3, pole);
        p.set(x, 4, z, lantern);
    }

    /** Mata junto a una pared. */
    static void hedge(SitePen p, int x1, int z1, int x2, int z2, int y, String leaves) {
        p.box(x1, y, z1, x2, y, z2, (x, h, z) -> SitePen.chance(x, h, z) < 0.55 ? leaves + "[persistent=true]" : SitePen.chance(z, h, x) < 0.4 ? "flowering_azalea" : null);
    }

    /** Chimenea que echa humo. */
    static void chimney(SitePen p, int x, int z, int y1, int y2, String brick) {
        p.post(x, z, y1, y2, brick);
        p.set(x, y2 + 1, z, "campfire");
        for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 1}, {0, 1, 2}, {0, -1, 3}}) {
            p.set(x + d[0], y2 + 1, z + d[1], "spruce_trapdoor[open=true,facing=" + new String[] {"east", "west", "south", "north"}[d[2]] + "]");
        }
    }

    /** Mesa con su hilera de sillas a los dos lados, de este a oeste. */
    static void table(SitePen p, int x1, int x2, int y, int z, String slab, String chair) {
        p.box(x1, y, z, x2, y, z, top(slab));
        for (int x = x1; x <= x2; x++) {
            p.set(x, y, z - 1, stair(chair, "north"));
            p.set(x, y, z + 1, stair(chair, "south"));
        }
    }

    /** Fuente redonda con un chorro en medio. */
    static void fountain(SitePen p, int x, int z, int r, String wall, String slab) {
        p.round.disc(x, z, 0, r + 0.4, 0, 0, of(wall));
        p.round.disc(x, z, r - 0.6, r + 0.4, 1, 1, of(wall));
        p.round.disc(x, z, 0, r - 0.7, 1, 1, of("water"));
        p.post(x, z, 1, 2, wall);
        p.set(x, 3, z, slab);
    }
}
