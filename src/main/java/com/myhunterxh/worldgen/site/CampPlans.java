package com.myhunterxh.worldgen.site;

import com.myhunterxh.worldgen.site.SitePen.Loot;

import static com.myhunterxh.worldgen.site.SitePen.of;
import static com.myhunterxh.worldgen.site.SitePen.top;

/**
 * Los campamentos de quita y pon: una hoguera y dos tiendas, un puesto con barricadas y un campamento cerrado. Se montan sobre el
 * terreno que haya, así que cada cosa va suelta: antes de dibujarla se dice en {@link Ground} dónde se apoya. La gente va por lo que hace:
 * {@code fire} (sentado al fuego), {@code post} (de guardia, quieto), {@code walk} (dando vueltas), {@code watch} (mira desde arriba) y {@code lead}.
 */
public final class CampPlans {

    /** Lo siguiente se apoya en el suelo que haya en ese sitio. */
    public interface Ground { void at(int x, int z); }

    /** De qué color son las tiendas: la tela, el borde y la bandera. */
    public record Cloth(String wool, String edge, String flag) {}

    /** Las familias, soldados sin bandera y salteadores. */
    public static final Cloth[] CLOTHS = {new Cloth("red_wool", "black_wool", "red"), new Cloth("green_wool", "gray_wool", "green"), new Cloth("brown_wool", "orange_wool", "orange")};

    private CampPlans() {}

    // ── Los tres ──────────────────────────────────────────────────────────────

    public static void detail(SitePen p, Ground g, Cloth c) {
        ground(p, g, 6);
        fire(p, g);
        tent(p, g, -5, 1, 4, 2, c);
        tent(p, g, 5, 1, 4, 2, c);
        g.at(0, 6);
        p.set(0, 1, 6, "barrel[facing=up]");
        p.set(1, 1, 6, "hay_block");
        p.chest(-1, 1, 6, "north", Loot.CAMP);
        flag(p, g, 3, -4, c);
        p.npc(-1, 1, 3, "fire", 180);
        p.npc(1, 1, 3, "fire", 180);
        p.npc(-3, 1, -4, "walk", 0);
        p.npc(4, 1, -3, "walk", 0);
    }

    public static void squad(SitePen p, Ground g, Cloth c) {
        ground(p, g, 10);
        fire(p, g);
        tent(p, g, -8, 0, 4, 2, c);
        tent(p, g, 8, 0, 4, 2, c);
        tent(p, g, -7, 7, 4, 2, c);
        // Barricadas delante: dos tramos con estacas y un paso en medio.
        for (int s = -1; s <= 1; s += 2) {
            barricade(p, g, s * 5, -8);
            barricade(p, g, s * 9, -6);
        }
        lookout(p, g, 7, 8, c);
        g.at(0, 8);
        p.box(-2, 1, 9, -1, 1, 9, "barrel[facing=up]");
        p.set(-2, 2, 9, "barrel[facing=up]");
        p.set(1, 1, 9, "hay_block");
        p.set(1, 2, 9, "target");
        p.chest(0, 1, 9, "north", Loot.CAMP);
        flag(p, g, -3, -7, c);
        p.npc(-1, 1, 3, "fire", 180);
        p.npc(1, 1, 3, "fire", 180);
        p.npc(-2, 1, -9, "post", 180);
        p.npc(2, 1, -9, "post", 180);
        p.npc(7, 6, 8, "watch", 180);
        p.npc(-4, 1, -4, "walk", 0);
        p.npc(4, 1, 5, "walk", 0);
        p.npc(0, 1, 6, "walk", 0);
    }

    public static void company(SitePen p, Ground g, Cloth c) {
        ground(p, g, 13);
        fire(p, g);
        // Empalizada con dos entradas, la de delante y una pequeña detrás.
        for (int a = 0; a < 360; a += 4) {
            int x = (int) Math.round(Math.cos(Math.toRadians(a)) * 14), z = (int) Math.round(Math.sin(Math.toRadians(a)) * 14);
            if (z < 0 && Math.abs(x) <= 2 || z > 0 && x >= -8 && x <= -5) continue;
            g.at(x, z);
            int high = 2 + (int) (SitePen.chance(x, 0, z) * 2);
            p.post(x, z, 1, high, "spruce_log");
            p.set(x, high + 1, z, "spruce_fence");
        }
        for (int s = -1; s <= 1; s += 2) {
            g.at(s * 3, -14);
            p.post(s * 3, -14, 1, 5, "stripped_dark_oak_log");
            p.set(s * 3, 6, -14, "lantern");
            p.set(s * 3, 4, -15, c.flag + "_wall_banner[facing=north]");
            barricade(p, g, s * 6, -11);
        }
        tent(p, g, -9, -5, 4, 2, c);
        tent(p, g, -10, 1, 4, 2, c);
        tent(p, g, 9, -5, 4, 2, c);
        tent(p, g, 10, 1, 4, 2, c);
        pavilion(p, g, 0, 9, c);
        lookout(p, g, 8, 7, c);
        // El rincón de entrenar, y las cajas.
        g.at(-6, 6);
        p.set(-8, 1, 6, "hay_block");
        p.set(-8, 2, 6, "target");
        p.set(-6, 1, 7, "barrel[facing=up]");
        p.set(-7, 1, 7, "barrel[facing=up]");
        p.set(-7, 2, 7, "barrel[facing=up]");
        p.npc(-1, 1, 3, "fire", 180);
        p.npc(1, 1, 3, "fire", 180);
        p.npc(3, 1, -1, "fire", 90);
        p.npc(-2, 1, -12, "post", 180);
        p.npc(2, 1, -12, "post", 180);
        p.npc(8, 6, 7, "watch", 180);
        p.npc(-6, 1, 11, "post", 0);
        p.npc(-5, 1, -7, "walk", 0);
        p.npc(5, 1, -7, "walk", 0);
        p.npc(-5, 1, 4, "walk", 0);
        p.npc(5, 1, 4, "walk", 0);
        p.npc(0, 1, 6, "lead", 180);
        // Lo que de verdad vale no está a la vista: detrás de la tienda grande.
        g.at(3, 13);
        p.chest(3, 1, 12, "south", Loot.VEILED);
    }

    // ── Piezas ────────────────────────────────────────────────────────────────

    /** Tierra pisada alrededor de la hoguera, a trozos. Cada bloque sigue el terreno. */
    private static void ground(SitePen p, Ground g, int r) {
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            double d = Math.sqrt(x * x + z * z), c = SitePen.chance(x, 0, z);
            if (d > r + 0.5 || c > 1.15 - d / (r + 1)) continue;
            g.at(x, z);
            p.set(x, 0, z, c < 0.18 ? "gravel" : c < 0.4 ? "dirt_path" : "coarse_dirt");
        }
    }

    /** La hoguera, encima de paja: así el humo sube y se ve de lejos. */
    private static void fire(SitePen p, Ground g) {
        g.at(0, 0);
        p.set(0, 0, 0, "hay_block");
        p.set(0, 1, 0, "campfire");
        for (int s = -1; s <= 1; s += 2) {
            p.set(s, 1, 0, "cobblestone_slab");
            p.set(0, 1, s, "cobblestone_slab");
        }
        g.at(0, 4);
        p.box(-2, 1, 4, 2, 1, 4, "stripped_spruce_log[axis=x]");
        g.at(4, -1);
        p.box(4, 1, -2, 4, 1, 0, "stripped_spruce_log[axis=z]");
    }

    /** Tienda a dos aguas con el caballete de oeste a este. La boca da al centro. */
    private static void tent(SitePen p, Ground g, int cx, int cz, int length, int half, Cloth c) {
        g.at(cx, cz);
        int mouth = cx > 0 ? -1 : 1, x1 = cx - length / 2, x2 = cx + length / 2, back = mouth < 0 ? x2 : x1;
        for (int x = x1; x <= x2; x++) {
            String wool = x == x1 || x == x2 ? c.edge : c.wool;
            for (int i = 0; i <= half; i++) {
                p.set(x, 1 + half - i, cz - i, wool);
                p.set(x, 1 + half - i, cz + i, wool);
            }
        }
        p.box(back, 1, cz - half + 1, back, half, cz + half - 1, (x, y, z) -> Math.abs(z - cz) <= half - y ? c.wool : null);
        p.set(mouth < 0 ? x1 : x2, half + 2, cz, "spruce_fence");
        p.box(cx - 1, 1, cz, cx + 1, 1, cz, c.edge.replace("_wool", "_carpet"));
    }

    /** La tienda del mando: se anda por dentro, con la mesa de mapas y el cofre al fondo. */
    private static void pavilion(SitePen p, Ground g, int cx, int cz, Cloth c) {
        g.at(cx, cz);
        for (int x = -3; x <= 3; x += 6) for (int z = -2; z <= 2; z += 4) p.post(cx + x, cz + z, 1, 3, "stripped_dark_oak_log");
        p.box(cx - 3, 1, cz + 2, cx + 3, 3, cz + 2, (x, y, z) -> Math.abs(x - cx) == 3 ? null : c.wool);
        for (int s = -3; s <= 3; s += 6) p.box(cx + s, 1, cz - 1, cx + s, 3, cz + 1, c.wool);
        for (int i = 0; i <= 3; i++) {
            int y = 4 + i;
            String wool = i % 2 == 0 ? c.edge : c.wool;
            p.box(cx - 4 + i, y, cz - 3, cx - 4 + i, y, cz + 2, wool);
            p.box(cx + 4 - i, y, cz - 3, cx + 4 - i, y, cz + 2, wool);
            p.box(cx - 3 + i, y, cz + 2, cx + 3 - i, y, cz + 2, c.wool);
        }
        p.box(cx, 7, cz - 3, cx, 7, cz + 2, c.edge);
        p.set(cx, 8, cz - 3, c.flag + "_banner[rotation=8]");
        p.set(cx, 6, cz, "lantern[hanging=true]");
        p.box(cx - 2, 1, cz - 2, cx + 2, 1, cz, c.edge.replace("_wool", "_carpet"));
        p.set(cx - 2, 1, cz + 1, "spruce_trapdoor[half=top,facing=south]");
        p.set(cx + 2, 1, cz + 1, "barrel[facing=up]");
        p.set(cx - 2, 2, cz + 1, "candle[candles=2,lit=true]");
        p.chest(cx, 1, cz + 1, "north", Loot.CAMP);
    }

    /** Estacas cruzadas que miran hacia fuera. */
    private static void barricade(SitePen p, Ground g, int cx, int cz) {
        for (int x = cx - 1; x <= cx + 1; x++) {
            g.at(x, cz);
            p.set(x, 1, cz, "spruce_log[axis=x]");
            p.set(x, 2, cz, x == cx ? "spruce_log[axis=x]" : "spruce_fence");
            p.set(x, 1, cz - 1, "spruce_trapdoor[open=true,facing=north]");
        }
    }

    /** Un puesto de vigía: una plataforma a cuatro bloques con su escala. */
    private static void lookout(SitePen p, Ground g, int cx, int cz, Cloth c) {
        g.at(cx, cz);
        for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2) p.post(cx + x, cz + z, 1, 4, "spruce_log");
        p.box(cx - 1, 5, cz - 1, cx + 1, 5, cz + 1, (x, y, z) -> x == cx && z == cz + 1 ? "ladder[facing=south]" : top("spruce_slab"));
        p.walls(cx - 1, 6, cz - 1, cx + 1, 6, cz + 1, (x, y, z) -> x == cx && z == cz + 1 ? null : "spruce_fence");
        for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2) p.post(cx + x, cz + z, 7, 8, "spruce_fence");
        p.box(cx - 1, 9, cz - 1, cx + 1, 9, cz + 1, of(c.wool));
        p.set(cx, 10, cz, c.edge.replace("_wool", "_carpet"));
        p.post(cx, cz, 1, 4, "spruce_log");
        for (int y = 1; y <= 4; y++) p.set(cx, y, cz + 1, "ladder[facing=south]");
    }

    private static void flag(SitePen p, Ground g, int x, int z, Cloth c) {
        g.at(x, z);
        p.post(x, z, 1, 4, "stripped_spruce_log");
        p.set(x, 5, z, "spruce_fence");
        p.set(x, 4, z - 1, c.flag + "_wall_banner[facing=north]");
        p.set(x, 3, z + 1, "wall_torch[facing=south]");
    }
}
