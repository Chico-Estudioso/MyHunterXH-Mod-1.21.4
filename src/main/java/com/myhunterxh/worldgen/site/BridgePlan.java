package com.myhunterxh.worldgen.site;

import com.myhunterxh.dimension.continent.Brush.Paint;
import com.myhunterxh.worldgen.site.SitePen.Loot;

import static com.myhunterxh.worldgen.site.SitePen.eave;
import static com.myhunterxh.worldgen.site.SitePen.of;
import static com.myhunterxh.worldgen.site.SitePen.stair;
import static com.myhunterxh.worldgen.site.SitePen.top;

/**
 * El puente. Va a lo largo de z y se estira hasta donde llegue el río: {@code half} es medio cauce y {@code water}, lo que baja el agua desde
 * la orilla. Sube hacia el centro, con una torre en cada orilla y otra en medio. Por el lado de +x cuelga una pasarela que casi nadie mira: baja
 * de una orilla, atraviesa el pilar del centro y sube por la otra.
 */
public final class BridgePlan {

    /** Cauces que admite, de lado a lado. */
    public static final int NARROWEST = 24, WIDEST = 72;
    /** Lo más alto que puede estar la orilla sobre el agua, y lo menos. */
    public static final int HIGHEST = 10, LOWEST = 2;
    /** Lo que ocupa cada orilla: la torre y un trozo de camino. */
    public static final int BANK = 18;
    /** Y lo que ocupa a cada lado de su eje. */
    public static final int SIDE = 11;
    /** De la orilla para fuera, hasta dónde ya se está en el puente: la torre, sin los que guardan la puerta. */
    public static final int TOLL = 8;

    private static final Paint STONE = of("stone_bricks", "stone_bricks", "stone_bricks", "stone_bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks", "andesite");
    private static final Paint WET = of("mossy_stone_bricks", "mossy_cobblestone", "stone_bricks", "cobblestone");
    private static final Paint ROAD = of("polished_andesite", "polished_andesite", "stone_bricks", "andesite", "polished_andesite", "cobblestone");
    private static final int TOWER = 6, MID = 10;

    private final SitePen p;
    private final int half, water, rise, low, bed;

    private BridgePlan(SitePen p, int half, int water) {
        this.p = p;
        this.half = half;
        this.water = water;
        rise = crest(half);
        low = Math.min(2 - water, rise - 4); // que quepa el cuarto entre la pasarela y el paso
        bed = -depth(water);
    }

    /** Lo que baja desde la orilla: hasta el fondo del río y un poco más. */
    public static int depth(int water) { return water + 12; }

    /** Lo que sube el paso hasta el centro. */
    public static int crest(int half) { return Math.min(5, half / 4); }

    public static void draw(SitePen p, int half, int water) { new BridgePlan(p, half, water).draw(); }

    /** Cuánto sube el paso ahí, en medios bloques. */
    private int step(int z) {
        double t = Math.abs(z) <= 7 ? 0 : Math.min(1.0, (Math.abs(z) - 7) / (double) (half - 7));
        return (int) Math.round(2 * rise * (1 - t * t));
    }

    /** Donde pisa quien esté en ese punto del paso. */
    private int foot(int z) { return (step(z) + 1) / 2 + 1; }

    private void draw() {
        banks();
        span();
        for (int z = pier(); z < half - 4; z += pier()) for (int s = -1; s <= 1; s += 2) pillar(s * z);
        middle();
        for (int s = -1; s <= 1; s += 2) gate(s);
        catwalk();
        people();
    }

    /** Separación entre pilares: la que reparta el cauce en trozos iguales de unos doce bloques. */
    private int pier() { return Math.max(9, (int) Math.round((half - 6) / Math.max(1.0, Math.round((half - 6) / 12.0)))  + 6); }

    // ── Las orillas ───────────────────────────────────────────────────────────

    private void banks() {
        for (int s = -1; s <= 1; s += 2) {
            int in = s * (half + 1), out = s * (half + BANK - 1);
            p.box(-6, bed, Math.min(in, s * (half + 3)), 6, 0, Math.max(in, s * (half + 3)), STONE);
            for (int z = Math.min(in, out); z <= Math.max(in, out); z++) for (int x = -3; x <= 3; x++) {
                if (Math.abs(z) > half + 13 && SitePen.chance(x, 0, z) < 0.12 * (Math.abs(z) - half - 12)) continue; // el camino se deshace
                p.set(x, 0, z, Math.abs(z) > half + 12 ? Kit.PATH.at(x, 0, z) : ROAD.at(x, 0, z));
            }
            for (int x = -5; x <= 5; x += 10) Kit.lampPost(p, x, s * (half + 14), "cobblestone_wall", "spruce_fence", "lantern");
        }
    }

    // ── El paso ───────────────────────────────────────────────────────────────

    private void span() {
        int gap = pier();
        for (int z = -half; z <= half; z++) {
            int h = step(z), deck = h / 2, a = Math.abs(z);
            // El arco: entre pilar y pilar, media vuelta por debajo.
            int from = a <= MID - 3 ? 0 : (a - 0) / gap * gap, to = from + gap;
            if (to > half - 4) to = half;
            double mid = (from + to) / 2.0, u = Math.min(1.0, Math.abs(a - mid) / ((to - from) / 2.0));
            int drop = (int) Math.round((1 - Math.sqrt(1 - u * u)) * Math.min(6, deck + water - 2));
            for (int x = -5; x <= 5; x++) for (int y = deck - 2 - drop; y < deck; y++) p.set(x, y, z, y < -water ? WET.at(x, y, z) : STONE.at(x, y, z));
            for (int x = -4; x <= 4; x++) {
                p.set(x, deck, z, ROAD.at(x, deck, z));
                if (h % 2 == 1) p.set(x, deck + 1, z, Math.abs(x) == 4 ? "stone_brick_slab" : "andesite_slab");
            }
            for (int x = -5; x <= 5; x += 10) {
                p.set(x, deck, z, "stone_bricks");
                p.set(x, deck + 1, z, "stone_bricks");
                p.set(x, deck + 2, z, a % 4 == 0 ? "chiseled_stone_bricks" : "stone_brick_wall");
                if (a % 8 == 4 && a > MID && a < half - 1) {
                    p.set(x, deck + 3, z, "stone_brick_wall");
                    p.set(x, deck + 4, z, "lantern");
                }
                p.set(x + Integer.signum(x), deck - 1, z, eave("stone_brick_stairs", x > 0 ? "west" : "east"));
            }
        }
    }

    /** Un pilar, con el tajamar que parte la corriente. */
    private void pillar(int z) {
        int deck = step(z) / 2;
        p.box(-5, bed, z - 1, 5, deck - 1, z + 1, (x, y, w) -> y <= -water + 1 ? WET.at(x, y, w) : STONE.at(x, y, w));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Math.min(s * 6, s * 6), bed, z - 1, Math.max(s * 6, s * 6), -water + 1, z + 1, WET);
            p.box(s * 7, bed, z, s * 7, -water + 1, z, WET);
            p.set(s * 6, -water + 2, z, stair("stone_brick_stairs", s > 0 ? "west" : "east"));
        }
    }

    // ── La torre de en medio ──────────────────────────────────────────────────

    private void middle() {
        int deck = rise, y = deck + 1;
        // El pilar grande, con su cuarto por dentro.
        p.box(-MID, bed, -5, MID, deck - 1, 5, (x, h, z) -> h <= -water + 1 ? WET.at(x, h, z) : STONE.at(x, h, z));
        p.box(-MID, deck, -6, MID, deck, 6, ROAD);
        for (int x = -MID; x <= MID; x++) for (int s = -1; s <= 1; s += 2) if (Math.abs(x) > 5) p.set(x, deck - 1, s * 6, eave("stone_brick_stairs", s > 0 ? "north" : "south"));
        p.clear(7, low + 1, -6, 9, low + 3, 6);
        p.clear(1, low + 1, -3, 6, low + 3, 3);
        p.box(1, low, -4, 9, low, 5, "spruce_planks");
        p.set(5, low + 1, -3, "barrel[facing=up]");
        p.set(4, low + 1, -3, "barrel[facing=up]");
        p.set(4, low + 2, -3, "candle[candles=2,lit=true]");
        p.set(6, low + 1, 3, "red_bed[facing=west,part=foot]");
        p.set(5, low + 1, 3, "red_bed[facing=west,part=head]");
        p.set(5, low + 3, 0, "lantern[hanging=true]");
        p.chest(2, low + 1, 0, "east", Loot.VEILED);
        // La torre: se pasa por debajo.
        p.box(-9, y, -5, 9, y + 13, 5, STONE);
        p.clear(-3, y, -5, 3, y + 5, 5);
        for (int z = -5; z <= 5; z++) for (int s = -1; s <= 1; s += 2) {
            p.set(s * 3, y + 5, z, eave("stone_brick_stairs", s > 0 ? "east" : "west"));
            p.set(s * 3, y + 4, z, z % 5 == 0 ? eave("stone_brick_stairs", s > 0 ? "east" : "west") : SitePen.AIR);
        }
        for (int s = -1; s <= 1; s += 2) {
            // Un cuarto a cada lado, abierto al paso.
            p.clear(Math.min(s * 4, s * 8), y, -4, Math.max(s * 4, s * 8), y + 4, 4);
            p.box(Math.min(s * 4, s * 4), y, -4, s * 4, y + 4, -2, STONE);
            p.box(s * 4, y, 2, s * 4, y + 4, 4, STONE);
            for (int z = -2; z <= 2; z += 4) p.box(s * 9, y + 1, z, s * 9, y + 2, z, "iron_bars");
            p.set(s * 6, y + 4, 0, "lantern[hanging=true]");
        }
        p.box(-8, y, -4, -7, y, -4, "barrel[facing=up]");
        p.set(-8, y + 1, -4, "barrel[facing=up]");
        p.box(-8, y, 3, -8, y, 4, "hay_block");
        p.set(-6, y, 4, "fletching_table");
        p.chest(8, y, -4, "west", Loot.CAMP);
        // Escalera de mano a la sala de arriba.
        p.box(8, y, 4, 8, y + 7, 4, "ladder[facing=north]");
        p.clear(-8, y + 7, -4, 8, y + 11, 4);
        p.box(-8, y + 6, -4, 8, y + 6, 4, "spruce_planks");
        p.set(8, y + 6, 4, "ladder[facing=north]");
        p.set(8, y + 7, 4, "ladder[facing=north]");
        for (int x = -6; x <= 6; x += 4) for (int s = -1; s <= 1; s += 2) p.box(x, y + 8, s * 5, x, y + 9, s * 5, "iron_bars");
        for (int s = -1; s <= 1; s += 2) p.box(s * 9, y + 8, -1, s * 9, y + 9, 1, "iron_bars");
        p.box(-2, y + 7, -1, 1, y + 7, 0, top("spruce_slab"));
        p.set(-3, y + 7, 0, stair("spruce_stairs", "west"));
        p.set(2, y + 7, -1, stair("spruce_stairs", "east"));
        p.set(0, y + 8, 0, "candle[candles=3,lit=true]");
        p.box(-8, y + 7, 2, -8, y + 8, 4, "bookshelf");
        p.hang(0, y + 12, 0, 0, "lantern");
        relief(y);
        // Remate: cornisa y tejado alto.
        for (int x = -10; x <= 10; x++) for (int s = -1; s <= 1; s += 2) p.set(x, y + 13, s * 6, eave("stone_brick_stairs", s > 0 ? "north" : "south"));
        for (int z = -6; z <= 6; z++) for (int s = -1; s <= 1; s += 2) p.set(s * 10, y + 13, z, eave("stone_brick_stairs", s > 0 ? "west" : "east"));
        p.box(-10, y + 14, -6, 10, y + 14, 6, "polished_deepslate");
        int peak = p.hip(-10, -6, 10, 6, y + 15, "deepslate_tile_stairs", "deepslate_tiles", 7);
        p.set(-3, peak, 0, "deepslate_tile_wall");
        p.set(3, peak, 0, "deepslate_tile_wall");
        p.set(-3, peak + 1, 0, "lightning_rod");
        p.set(3, peak + 1, 0, "lightning_rod");
        for (int s = -1; s <= 1; s += 2) for (int x = -7; x <= 7; x += 14) banner(x, y + 10, s * 6, s);
    }

    /** Que no sea un cubo: esquinas más oscuras, una moldura a media altura, contrafuertes y arcos ciegos en los costados. */
    private void relief(int y) {
        for (int x = -9; x <= 9; x += 18) for (int z = -5; z <= 5; z += 10) p.box(x, y, z, x, y + 12, z, "polished_deepslate");
        for (int x = -10; x <= 10; x++) for (int s = -1; s <= 1; s += 2) if (Math.abs(x) > 3) p.set(x, y + 6, s * 6, top("stone_brick_slab"));
        for (int z = -5; z <= 5; z++) for (int s = -1; s <= 1; s += 2) p.set(s * 10, y + 6, z, top("stone_brick_slab"));
        for (int s = -1; s <= 1; s += 2) {
            for (int z = -4; z <= 4; z += 4) {
                p.box(s * 10, y, z, s * 10, y + 4, z, STONE);
                p.set(s * 10, y + 5, z, stair("stone_brick_stairs", s > 0 ? "west" : "east"));
            }
            // El arco del paso, con su clave.
            for (int x = -4; x <= 4; x += 8) p.box(x, y, s * 6, x, y + 4, s * 6, "polished_deepslate");
            for (int x = -4; x <= 4; x++) p.set(x, y + 5, s * 6, x == 0 ? "chiseled_deepslate" : Math.abs(x) == 4 ? eave("deepslate_brick_stairs", x > 0 ? "west" : "east") : "deepslate_bricks");
            for (int x = -8; x <= 8; x += 16) p.box(x, y + 11, s * 6, x, y + 12, s * 6, "stone_brick_wall");
            p.box(-3, y + 11, s * 5, 3, y + 11, s * 5, "deepslate_bricks");
        }
    }

    // ── Las torres de las orillas ─────────────────────────────────────────────

    private void gate(int s) {
        int z0 = s * (half + 7), high = 12;
        p.box(-TOWER, 0, z0 - 4, TOWER, high, z0 + 4, STONE);
        p.box(-TOWER, 0, z0 - 4, TOWER, 0, z0 + 4, ROAD);
        p.clear(-3, 1, z0 - 4, 3, 5, z0 + 4);
        for (int z = z0 - 4; z <= z0 + 4; z++) for (int e = -1; e <= 1; e += 2) p.set(e * 3, 5, z, eave("stone_brick_stairs", e > 0 ? "east" : "west"));
        // Rastrillo a medio bajar en la cara de fuera.
        p.box(-3, 5, z0 + s * 4, 3, 6, z0 + s * 4, "iron_bars");
        // Un cuerpo de guardia a cada lado: en uno está la escalera.
        for (int e = -1; e <= 1; e += 2) {
            p.clear(Math.min(e * 4, e * 5), 1, z0 - 3, Math.max(e * 4, e * 5), 4, z0 + 3);
            p.box(e * 3, 1, z0 - 3, e * 3, 4, z0 - 2, STONE);
            p.box(e * 3, 1, z0 + 2, e * 3, 4, z0 + 3, STONE);
            p.box(e * 6, 2, z0 - 1, e * 6, 3, z0 + 1, "iron_bars");
        }
        p.set(5, 1, z0 - 3, "barrel[facing=up]");
        p.set(5, 1, z0 + 3, "crafting_table");
        p.set(5, 2, z0 + 3, "lantern");
        p.box(-5, 1, z0 + 3, -5, high, z0 + 3, "ladder[facing=north]");
        // Sala de arriba, sobre el paso.
        p.clear(-5, 7, z0 - 3, 5, high - 1, z0 + 3);
        p.box(-5, 6, z0 - 3, 5, 6, z0 + 3, "spruce_planks");
        p.box(-5, 6, z0 + 3, -5, high, z0 + 3, "ladder[facing=north]");
        for (int x = -4; x <= 4; x += 4) for (int e = -4; e <= 4; e += 8) p.box(x, 8, z0 + e, x, 9, z0 + e, "iron_bars");
        p.box(3, 7, z0 - 3, 5, 7, z0 - 3, "barrel[facing=up]");
        p.set(5, 7, z0 + 3, "smithing_table");
        p.hang(0, high - 1, z0, 0, "lantern");
        // Almenas, y una torreta en cada esquina.
        for (int x = -TOWER - 1; x <= TOWER + 1; x++) for (int e = -5; e <= 5; e += 10) edge(x, high, z0 + e, e > 0 ? "north" : "south", x);
        for (int z = z0 - 5; z <= z0 + 5; z++) for (int e = -1; e <= 1; e += 2) edge(e * (TOWER + 1), high, z, e > 0 ? "west" : "east", z - z0);
        p.box(-TOWER, high, z0 - 4, TOWER, high, z0 + 4, "polished_andesite");
        p.set(-5, high, z0 + 3, "ladder[facing=north]");
        p.set(-5, high + 1, z0 + 3, "spruce_trapdoor[open=true,facing=north]");
        for (int x = -TOWER - 1; x <= TOWER + 1; x += 2 * TOWER + 2) for (int e = -5; e <= 5; e += 10) {
            p.box(x, high - 2, z0 + e, x, high + 3, z0 + e, "stone_bricks");
            p.set(x, high - 3, z0 + e, "stone_brick_wall");
            p.set(x, high + 4, z0 + e, "lantern");
        }
        p.box(-1, high + 1, z0, 1, high + 1, z0, top("spruce_slab"));
        for (int x = -5; x <= 5; x += 10) banner(x, 9, z0 + s * 5, s);
        for (int x = -5; x <= 5; x += 10) banner(x, 9, z0 - s * 5, -s);
    }

    private void edge(int x, int high, int z, String up, int i) {
        p.set(x, high, z, eave("stone_brick_stairs", up));
        p.set(x, high + 1, z, "stone_bricks");
        p.set(x, high + 2, z, Math.floorMod(i, 2) == 0 ? "stone_bricks" : "stone_brick_slab");
    }

    private void banner(int x, int y, int z, int s) { p.set(x, y, z, "gray_wall_banner[facing=" + (s > 0 ? "south" : "north") + "]"); }

    // ── La pasarela ───────────────────────────────────────────────────────────

    private void catwalk() {
        for (int z = -half; z <= half; z++) {
            if (Math.abs(z) <= 5) continue;
            p.clear(8, low + 1, z, 9, low + 3, z); // junto a la orilla, el terreno se la comería
            boolean broken = SitePen.chance(z, low, 3) < 0.08;
            p.set(8, low, z, broken ? top("spruce_slab") : "spruce_planks");
            p.set(9, low, z, SitePen.chance(z, low, 7) < 0.12 ? top("spruce_slab") : "spruce_planks");
            p.set(10, low + 1, z, "spruce_fence");
            if (Math.abs(z) % 7 != 0) continue;
            int deck = step(z) / 2;
            p.box(6, deck - 1, z, 7, deck - 1, z, "stripped_spruce_log[axis=x]");
            if (deck - 2 > low) p.post(7, z, low + 1, deck - 2, "chain");
            p.set(7, low, z, "stripped_spruce_log[axis=x]");
            if (deck - 3 > low) p.set(6, deck - 2, z, "lantern[hanging=true]");
        }
        // En cada orilla, unos escalones que bajan pegados a la torre.
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i <= -low; i++) {
            int z = s * (half + 1 + i), y = low + i;
            p.box(8, y, z, 9, y, z, i == 0 ? "stone_bricks" : stair("stone_brick_stairs", s > 0 ? "south" : "north"));
            p.box(8, bed, z, 9, y - 1, z, STONE);
            p.clear(8, y + 1, z, 9, Math.max(y + 3, 2), z);
            p.box(10, y, z, 10, 0, z, STONE);
            p.box(7, y, z, 7, 0, z, STONE);
            p.set(10, 1, z, "stone_brick_wall");
        }
    }

    // ── Quién está ────────────────────────────────────────────────────────────

    private void people() {
        for (int s = -1; s <= 1; s += 2) {
            String zone = s > 0 ? "sur" : "norte";
            int z = s * (half + 12), yaw = s > 0 ? 0 : 180;
            p.npc(-3, 1, z, "post", zone, yaw);
            p.npc(3, 1, z, "post", zone, yaw);
            p.npc(0, 13, s * (half + 10), "watch", zone, yaw);
            int w = s * (half * 2 / 3);
            p.npc(0, foot(w), w, "walk", "centro", yaw);
        }
        int y = rise + 1;
        p.npc(0, y, -8, "post", "centro", 180);
        p.npc(0, y, 8, "post", "centro", 0);
        p.npc(-5, y, 0, "fire", "centro", 270);
        p.npc(5, y, 1, "fire", "centro", 90);
        p.npc(0, y + 7, 2, "lead", "centro", 180);
    }
}
