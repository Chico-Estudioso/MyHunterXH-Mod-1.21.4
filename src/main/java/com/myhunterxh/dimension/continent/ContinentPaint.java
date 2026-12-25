package com.myhunterxh.dimension.continent;

import static com.myhunterxh.dimension.ShapeNoise.chance;
import static com.myhunterxh.dimension.ShapeNoise.noise;

/**
 * Lo que el generador de Minecraft no sabe hacer solo, columna a columna y bosque a bosque: la lava, las islas que flotan
 * y lo que crece en cada distrito. Coordenadas del mundo y sin clases de Minecraft.
 */
public final class ContinentPaint {

    private ContinentPaint() {}

    /** Hasta dónde llega una planta desde su pie. Tiene que caber en el chunk de al lado. */
    public static final int FLORA_REACH = 15;

    // ── Terreno ───────────────────────────────────────────────────────────────

    /** Una columna. {@code top}: último bloque sólido del terreno. */
    public static void column(int x, int z, int top, Brush.Out out) {
        Realm realm = ContinentShape.realmAt(x, z);
        ContinentShape.Slab slab = ContinentShape.sky(x, z);
        if (slab.exists()) floating(realm, x, z, slab, out);
        double lava = ContinentShape.lava(realm, x, z, top + 1);
        int level = (int) Math.ceil(lava);
        if (lava != ContinentShape.NONE && level >= top) {
            out.set(x, Math.min(top, level - 1) - 1, z, "magma_block");
            for (int y = Math.min(top, level - 1); y < level; y++) out.set(x, y, z, "lava");
            return;
        }
        // Sobre lo construido no crece nada, y el Ojo no se tapa de nieve.
        if (realm == Realm.BLANCO ? ContinentSite.near(x, z, 0) == null : !ContinentSite.occupied(x, z, 0)) cover(realm, x, top + 1, z, slab.exists(), out);
    }

    private static void floating(Realm realm, int x, int z, ContinentShape.Slab slab, Brush.Out out) {
        int low = (int) Math.ceil(slab.bottom()), high = (int) Math.ceil(slab.top()) - 1;
        boolean rift = realm == Realm.GRIETA;
        for (int y = low; y <= high; y++) {
            out.set(x, y, z, rift ? y == high ? Blocks.RIFT_DUST : Blocks.RIFT_STONE : y == high ? "grass_block" : y > high - 3 ? "dirt"
                    : noise(x / 9.0, z / 9.0 + y / 7.0, 601) > 0.3 ? "mossy_cobblestone" : noise(x / 7.0, z / 7.0 - y / 6.0, 602) > 0.45 ? "prismarine" : "stone");
        }
        double roll = chance(x, z, 603);
        if (rift) return;
        if (roll < 0.16) out.set(x, high + 1, z, "short_grass");
        else if (roll < 0.19) out.set(x, high + 1, z, "azure_bluet");
        else if (roll < 0.20) out.set(x, high + 1, z, "allium");
        else if (roll < 0.205) out.set(x, high + 1, z, "flowering_azalea");
        // Raíces que cuelgan por debajo.
        if (chance(x, z, 604) < 0.03) {
            int long_ = 3 + (int) (14 * chance(x, z, 605));
            for (int y = low - long_; y < low; y++) out.set(x, y, z, y == low - long_ ? "cave_vines[berries=true]" : "cave_vines_plant[berries=" + (chance(x + y, z, 606) < 0.2) + "]");
        }
    }

    /** Lo que hay encima del suelo. {@code y}: primera altura libre. */
    private static void cover(Realm realm, int x, int y, int z, boolean covered, Brush.Out out) {
        double roll = chance(x, z, 607), patch = noise(x / 26.0, z / 26.0, 608);
        int sea = ContinentShape.SEA;
        if (y < sea - 1) {
            if (realm == Realm.CONFIN || realm == Realm.MURALLA || realm == Realm.BORDE) return;
            if (patch > 0.15 && roll < 0.10) {
                int tall = Math.min(sea - 2 - y, 4 + (int) (16 * chance(x, z, 609)));
                for (int i = 0; i < tall; i++) out.set(x, y + i, z, i == tall - 1 ? "kelp[age=25]" : "kelp_plant");
            } else if (roll < 0.22) out.set(x, y, z, "seagrass");
            else if (roll > 0.997) out.set(x, y, z, "sea_pickle[pickles=4,waterlogged=true]");
            return;
        }
        if (y < sea + 1 || covered && realm != Realm.GRIETA) return;
        switch (realm) {
            case UMBRAL -> pick(out, x, y, z, roll, 0.05 + 0.10 * Math.max(0, patch), "fern", 0.02, "moss_carpet", 0.008, "dead_bush", 0.004, "brown_mushroom");
            case TIERRA_ROJA -> {
                if (Math.abs(patch) < 0.018) out.set(x, y - 1, z, "magma_block");
                else pick(out, x, y, z, roll, 0.05 + 0.10 * Math.max(0, patch), "crimson_roots", 0.012, "dead_bush", 0.002, Blocks.RED_ROCK);
            }
            case DUNAS -> pick(out, x, y, z, roll, 0.004, "dead_bush", 0.0012, Blocks.BONE);
            case SELVA -> {
                pick(out, x, y, z, roll, 0.12 + 0.12 * Math.max(0, patch), "warped_roots", 0.09, "fern", 0.015, "moss_carpet", 0.004, "warped_fungus");
                if (roll > 0.985) {
                    out.set(x, y, z, "large_fern[half=lower]");
                    out.set(x, y + 1, z, "large_fern[half=upper]");
                }
            }
            case GRIETA -> pick(out, x, y, z, roll, 0.006, "small_amethyst_bud", 0.004, "large_amethyst_bud", 0.003, "amethyst_cluster");
            case BLANCO -> { if (patch > 0.2 && roll < 0.5) out.set(x, y, z, "snow[layers=" + (1 + (int) (4 * chance(x, z, 610))) + "]"); }
            case FRAGUAS -> { if (roll < 0.006) out.set(x, y - 1, z, Blocks.CINDER); else if (roll < 0.0075) out.set(x, y, z, "basalt"); }
            case TIERRA_VIVA -> pick(out, x, y, z, roll, 0.02 + 0.08 * Math.max(0, patch), "crimson_roots", 0.004, "crimson_fungus");
            default -> { }
        }
    }

    /** El primero cuyo turno toque. {@code pairs}: proporción, bloque, proporción, bloque… */
    private static void pick(Brush.Out out, int x, int y, int z, double roll, Object... pairs) {
        for (int i = 0; i < pairs.length; i += 2) {
            double part = ((Number) pairs[i]).doubleValue();
            if (roll < part) {
                out.set(x, y, z, (String) pairs[i + 1]);
                return;
            }
            roll -= part;
        }
    }

    // ── Bosques ───────────────────────────────────────────────────────────────

    /** Cuántas plantas grandes le tocan de media a un chunk. */
    private static double density(Realm realm) {
        return switch (realm) {
            case SELVA -> 5.5;
            case UMBRAL -> 1.5;
            case MAR_COLGANTE -> 1.4;
            case TIERRA_VIVA -> 0.9;
            case TIERRA_ROJA, GRIETA, FRAGUAS -> 0.55;
            case DUNAS, BLANCO -> 0.28;
            default -> 0;
        };
    }

    /** Las plantas cuyo pie está en el chunk. El pincel va en coordenadas del mundo y sabe dónde está el suelo. */
    public static void flora(int chunkX, int chunkZ, Brush b) {
        double wanted = density(ContinentShape.realmAt(chunkX * 16 + 8, chunkZ * 16 + 8));
        int count = (int) wanted + (chance(chunkX, chunkZ, 620) < wanted % 1 ? 1 : 0);
        for (int i = 0; i < count; i++) {
            int x = chunkX * 16 + (int) (16 * chance(chunkX + i * 91, chunkZ, 621)), z = chunkZ * 16 + (int) (16 * chance(chunkX, chunkZ + i * 91, 622));
            Realm realm = ContinentShape.realmAt(x, z);
            if (ContinentSite.occupied(x, z, 8) || Landmark.occupied(x, z)) continue;
            int y = b.ground(x, z) + 1;
            if (y <= ContinentShape.SEA + 1 || ContinentShape.lava(realm, x, z, y) != ContinentShape.NONE) continue;
            plant(realm, b, x, y, z, chance(x, z, 623), chance(x, z, 624));
        }
    }

    private static void plant(Realm realm, Brush b, int x, int y, int z, double size, double kind) {
        double turn = 2 * Math.PI * kind, c = Math.cos(turn), s = Math.sin(turn);
        switch (realm) {
            case SELVA -> {
                double tall = 11 + 13 * size, wide = 4.2 + 3 * size;
                b.path((q, w, e) -> Blocks.MUTE_LOG, x, y - 3, z, 1.4, x + c, y + tall * 0.6, z + s, 0.9, x + c * 2, y + tall, z + s * 2, 0.8);
                Brush.Paint leaves = (q, w, e) -> Brush.chance(q, w, e, 625) < 0.02 ? Blocks.MUTE_LAMP : Brush.chance(q, w, e, 626) < 0.12 ? null : Blocks.MUTE_LEAVES + "[persistent=true]";
                b.ball(x + c * 2, y + tall, z + s * 2, wide, 2.8, wide, 1.6, leaves);
                if (size > 0.4) b.ball(x - c * 2, y + tall * 0.68, z - s * 2, wide * 0.7, 2, wide * 0.7, 1.4, leaves);
            }
            case UMBRAL -> {
                double tall = 7 + 11 * size;
                Brush.Paint bark = (q, w, e) -> Blocks.MUTE_LOG;
                b.path(bark, x, y - 2, z, 1, x + c, y + tall * 0.6, z + s, 0.8, x + c * 3, y + tall, z + s * 3, 0.6);
                b.path(bark, x + c * 0.5, y + tall * 0.45, z + s * 0.5, 0.7, x - s * 4, y + tall * 0.75, z + c * 4, 0.5);
                b.path(bark, x + c, y + tall * 0.6, z + s, 0.7, x + s * 4, y + tall * 0.95, z - c * 4, 0.5);
                if (kind < 0.4) b.ball(x + c * 3, y + tall, z + s * 3, 3.4, 1.7, 3.4, 0, (q, w, e) -> Brush.chance(q, w, e, 627) < 0.35 ? null : Blocks.MUTE_LEAVES + "[persistent=true]");
            }
            case MAR_COLGANTE -> {
                double tall = 5 + 5 * size;
                b.path((q, w, e) -> "oak_log", x, y - 1, z, 0.6, x + c, y + tall, z + s, 0.6);
                b.ball(x + c, y + tall + 0.6, z + s, 3.6, 2.1, 3.6, 0, (q, w, e) -> Brush.chance(q, w, e, 628) < 0.12 ? null : kind < 0.5 ? "flowering_azalea_leaves[persistent=true]" : "azalea_leaves[persistent=true]");
            }
            case TIERRA_VIVA -> {
                if (kind < 0.5) b.path((q, w, e) -> "black_wool", x, y - 2, z, 0.6, x + 1, y + 6 + 9 * size, z, 0.6, x + 4, y + 10 + 13 * size, z + 2, 0.5);
                else b.ball(x, y - 1, z, 2 + 2.4 * size, 1.8 + 2 * size, 2 + 2.4 * size, 0, (q, w, e) -> w > y + size * 2 ? "shroomlight" : Blocks.VEIN);
            }
            case TIERRA_ROJA -> {
                Brush.Paint thorn = (q, w, e) -> "mangrove_wood";
                double tall = 5 + 8 * size;
                b.path(thorn, x, y - 2, z, 1, x + c * 3, y + tall * 0.7, z + s * 3, 0.8, x + c * 7, y + tall * 0.6, z + s * 7, 0.5);
                b.path(thorn, x, y - 2, z, 0.9, x - c * 2, y + tall, z - s * 2, 0.5);
            }
            case GRIETA -> LairPlan.crystal(b, x, y - 2, z, c * 4, 5 + 9 * size, s * 4, 1.1 + size);
            case FRAGUAS -> b.disc(x, z, 0, 1.3 + size, y - 3, y + 2 + (int) (9 * size), (q, w, e) -> "basalt");
            case DUNAS -> b.path((q, w, e) -> Blocks.BONE, x, y - 3, z, 1.2, x + c * 2, y + 5 + 5 * size, z + s * 2, 1, x + c * 6, y + 8 + 7 * size, z + s * 6, 0.6);
            case BLANCO -> b.tube(x, y - 2, z, 1.5, x + c, y + 4 + 9 * size, z + s, 0.5, (q, w, e) -> Blocks.SALT);
            default -> { }
        }
    }
}
