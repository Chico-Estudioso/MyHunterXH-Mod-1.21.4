package com.myhunterxh.dimension.nameless;

import com.myhunterxh.dimension.continent.Brush;
import com.myhunterxh.dimension.continent.Realm;

import static com.myhunterxh.dimension.ShapeNoise.angleDist;
import static com.myhunterxh.dimension.ShapeNoise.chance;

/**
 * Lo único construido del Sin Nombre, columna a columna: el corro de piedras donde se llega, con una por cada suelo del
 * Continente, y las grietas. Nadie lo ha levantado: por eso todo está roto y ninguna piedra es igual que otra.
 */
public final class NamelessPaint {

    private static final String MOD = "myhunterxh:";
    /** El bloque que se toca para abrir la prueba de una grieta. */
    public static final String RIFT = MOD + "echo_rift";
    private static final Realm[] STONES = {Realm.UMBRAL, Realm.TIERRA_ROJA, Realm.DUNAS, Realm.SELVA, Realm.GRIETA, Realm.BLANCO,
            Realm.FRAGUAS, Realm.MAR_COLGANTE, Realm.TIERRA_VIVA};

    private NamelessPaint() {}

    /** La piedra con la que se construye en cada región. */
    private static String stone(Realm realm) {
        return switch (realm) {
            case UMBRAL -> MOD + "umbra_stone";
            case TIERRA_ROJA -> MOD + "red_rock";
            case DUNAS -> MOD + "titan_bone";
            case SELVA -> MOD + "mute_log";
            case GRIETA -> MOD + "rift_stone";
            case BLANCO -> MOD + "salt_crust";
            case FRAGUAS -> MOD + "cinder_rock";
            case MAR_COLGANTE -> "prismarine_bricks";
            default -> MOD + "living_flesh";
        };
    }

    /** Lo que brilla en la punta de una piedra. */
    private static String light(Realm realm) {
        return switch (realm) {
            case SELVA -> MOD + "mute_lamp";
            case GRIETA -> MOD + "rift_crystal";
            case MAR_COLGANTE -> "sea_lantern";
            case TIERRA_VIVA -> MOD + "vein_flesh";
            default -> "crying_obsidian";
        };
    }

    /** Una columna. {@code top}: último bloque sólido del terreno. */
    public static void column(NamelessShape land, int x, int z, int top, Brush.Out out) {
        double hub = Math.hypot(x, z);
        if (hub <= 24) {
            arrival(x, z, hub, top, out);
            return;
        }
        NamelessShape.Rift rift = land.riftNear(x, z, NamelessShape.RIFT + 1);
        if (rift != null) rift(rift, x - rift.x(), z - rift.z(), out);
    }

    private static void arrival(int x, int z, double far, int top, Brush.Out out) {
        double a = Math.toDegrees(Math.atan2(z, x));
        if (far <= 21) {
            double roll = chance(x, z, 811);
            boolean line = Math.abs(far - 12) < 0.6 || Math.abs(far - 20) < 0.6 || far > 3 && far < 12 && angleDist(a, Math.round(a / 40) * 40) * Math.PI / 180 * far < 0.55;
            if (roll > 0.12 || line) out.set(x, top, z, line ? "polished_blackstone" : roll < 0.4 ? "cracked_deepslate_tiles" : roll < 0.7 ? "deepslate_tiles" : "polished_deepslate");
        }
        // Nueve piedras, una por suelo.
        for (int i = 0; i < 9; i++) {
            double at = Math.toRadians(20 + i * 40);
            int dx = x - (int) Math.round(Math.cos(at) * 17), dz = z - (int) Math.round(Math.sin(at) * 17);
            if (dx < 0 || dz < 0 || dx > 1 || dz > 1) continue;
            int tall = 5 + (int) (5 * chance(i, 3, 812)) - (dx + dz) % 2 * 2;
            for (int y = 1; y <= tall; y++) out.set(x, top + y, z, y == tall && dx == 0 && dz == 0 ? light(STONES[i]) : stone(STONES[i]));
        }
        // La aguja del medio no señala a ninguna parte.
        if (Math.abs(x) + Math.abs(z) <= 1) {
            int tall = x == 0 && z == 0 ? 9 : 3 + (x + 2 * z + 3) % 3;
            for (int y = 1; y <= tall; y++) out.set(x, top + y, z, x == 0 && z == 0 && y > 6 ? y == 9 ? "end_rod[facing=up]" : "crying_obsidian" : "obsidian");
        }
    }

    private static void rift(NamelessShape.Rift r, int dx, int dz, Brush.Out out) {
        double far = Math.hypot(dx, dz);
        int x = r.x() + dx, z = r.z() + dz, top = r.floor() - 1;
        String stone = stone(r.realm());
        double roll = chance(x, z, 821);
        if (far <= 2.3) {
            out.set(x, top, z, "crying_obsidian");
            if (dx == 0 && dz == 0) out.set(x, top + 1, z, RIFT);
            return;
        }
        // El suelo se parte hacia dentro.
        double a = Math.toDegrees(Math.atan2(dz, dx)), crack = angleDist(a, Math.round(a / 72) * 72 + 14 * Math.sin(far / 2.0)) * Math.PI / 180 * far;
        if (far <= 11 && crack < 0.6) out.set(x, top, z, far < 7 ? "crying_obsidian" : "obsidian");
        else if (far <= 12.4 && roll < 0.75) out.set(x, top, z, stone);
        // Siete lajas alrededor, como dientes.
        int turn = (int) (360 * chance(r.cellX(), r.cellZ(), 822));
        for (int i = 0; i < 7; i++) {
            double at = Math.toRadians(turn + i * 360.0 / 7);
            int px = (int) Math.round(Math.cos(at) * 11.4), pz = (int) Math.round(Math.sin(at) * 11.4);
            int off = Math.abs(dx - px) + Math.abs(dz - pz);
            if (off > 1) continue;
            int tall = off == 0 ? 5 + (int) (4 * chance(i, r.cellX() + r.cellZ(), 823)) : 1 + (int) (3 * chance(dx, dz, 824));
            for (int y = 1; y <= tall; y++) out.set(x, top + y, z, off == 0 && y == tall ? light(r.realm()) : stone);
        }
    }
}
