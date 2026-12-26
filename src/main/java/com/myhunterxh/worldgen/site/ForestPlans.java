package com.myhunterxh.worldgen.site;

import com.myhunterxh.dimension.continent.Brush.Paint;
import com.myhunterxh.worldgen.site.SitePen.Loot;

import static com.myhunterxh.worldgen.site.SitePen.of;

/**
 * El bosque de bestias. No es un edificio: es una madriguera bajo un árbol enorme y, alrededor, más árboles, troncos caídos y huesos,
 * cada uno en su propia pieza para que se asiente en el suelo que le toque.
 */
final class ForestPlans {

    private static final Paint BARK = of("dark_oak_wood", "dark_oak_wood", "dark_oak_wood", "dark_oak_wood", "stripped_dark_oak_wood", "dark_oak_wood");
    private static final Paint EARTH = of("rooted_dirt", "coarse_dirt", "podzol", "dirt", "mossy_cobblestone", "moss_block");
    private static final Paint LITTER = (x, y, z) -> {
        double c = SitePen.chance(x, y, z);
        return c < 0.35 ? "podzol" : c < 0.55 ? "coarse_dirt" : c < 0.72 ? "moss_block" : c < 0.8 ? "rooted_dirt" : null;
    };

    private ForestPlans() {}

    // ── El árbol grande ───────────────────────────────────────────────────────

    /** Raíces, un tronco que se tuerce, ramas y una copa por rama. */
    private static void giant(SitePen p, int y0, int high, double thick, int seed, int limbs) {
        double lx = SitePen.chance(seed, 1, 0) * 4 - 2, lz = SitePen.chance(seed, 2, 0) * 4 - 2;
        p.round.tube(0, y0 - 2, 0, thick + 0.8, lx * 0.4, y0 + high * 0.4, lz * 0.4, thick * 0.75, BARK);
        p.round.tube(lx * 0.4, y0 + high * 0.4, lz * 0.4, thick * 0.75, lx, y0 + high, lz, thick * 0.4, BARK);
        crown(p, lx, y0 + high + 1, lz, 6, 4, seed);
        for (int i = 0; i < limbs; i++) {
            double a = i * Math.PI * 2 / limbs + SitePen.chance(seed, 3, i), from = 0.5 + 0.38 * i / limbs, far = 6 + 3 * SitePen.chance(seed, 4, i);
            double x = Math.cos(a), z = Math.sin(a), y = y0 + high * from;
            p.round.tube(lx * from, y, lz * from, thick * 0.4, x * far, y + 3.5, z * far, 0.6, BARK);
            crown(p, x * far, y + 4.5, z * far, 4.4 + SitePen.chance(seed, 5, i), 2.8, seed + i);
        }
    }

    private static void crown(SitePen p, double x, double y, double z, double r, double high, int seed) {
        p.round.ball(x, y, z, r, high, r, 0, (a, b, c) -> {
            double edge = (sq((a - x) / r) + sq((b - y) / high) + sq((c - z) / r)), luck = SitePen.chance(a + seed, b, c);
            if (edge > 0.62 && luck < 0.34) return null;
            return luck > 0.9 ? "azalea_leaves[persistent=true]" : "dark_oak_leaves[persistent=true]";
        });
        // Lianas de hojas que cuelgan del borde.
        for (int i = 0; i < 6; i++) {
            double a = i * 1.05 + seed;
            int dx = (int) Math.round(x + Math.cos(a) * (r - 1.2)), dz = (int) Math.round(z + Math.sin(a) * (r - 1.2)), down = 1 + (int) (SitePen.chance(dx, seed, dz) * 4);
            p.box(dx, (int) Math.round(y - high * 0.5) - down, dz, dx, (int) Math.round(y - high * 0.5), dz, "dark_oak_leaves[persistent=true]");
        }
    }

    private static void roots(SitePen p, int y0, double thick, int count, double far, int seed) {
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count + SitePen.chance(seed, 7, i) * 0.7, x = Math.cos(a), z = Math.sin(a);
            p.round.tube(x * thick * 0.6, y0 + 3.5, z * thick * 0.6, 1.3, x * (thick + 1.6), y0 + 0.9, z * (thick + 1.6), 1.1, BARK);
            p.round.tube(x * (thick + 1.6), y0 + 0.9, z * (thick + 1.6), 1.1, x * far, y0 - 1.4, z * far, 0.7, BARK);
        }
    }

    private static double sq(double v) { return v * v; }

    private static void litter(SitePen p, double r) {
        p.round.disc(0, 0, 0, r, 0, 0, (x, y, z) -> Math.hypot(x, z) > r - 2 && SitePen.chance(z, y, x) < 0.5 ? null : LITTER.at(x, y, z));
    }

    static void tall(SitePen p) {
        litter(p, 7);
        giant(p, 1, 25, 2.6, 11, 5);
        roots(p, 1, 2.6, 6, 7, 11);
        for (int[] at : new int[][] {{5, 3}, {-4, 5}, {-6, -2}, {3, -6}}) p.set(at[0], 1, at[1], SitePen.chance(at[0], 1, at[1]) < 0.5 ? "moss_carpet" : "fern");
        p.npc(5, 1, -5, "beast", 0);
    }

    /** Con el tronco hueco: cabe una persona. */
    static void hollow(SitePen p) {
        litter(p, 8);
        giant(p, 1, 21, 3.6, 29, 6);
        roots(p, 1, 3.6, 7, 8, 29);
        p.box(-1, 0, -1, 1, 0, 1, "podzol");
        p.clear(-1, 1, -1, 1, 3, 1);
        p.clear(0, 1, -7, 0, 2, -2);
        p.set(0, 4, 0, "shroomlight");
        p.set(1, 1, 1, "brown_mushroom");
        p.box(-1, 1, 1, 0, 1, 1, "moss_carpet");
        p.npc(-9, 1, 6, "beast", 0);
    }

    /** Un tronco caído, con hongos y musgo, que se puede cruzar por dentro. */
    static void fallen(SitePen p) {
        p.round.tube(-9, 1.7, -1, 2.6, 8, 1.5, 2, 2.1, 0, BARK);
        p.round.tube(-10, 1.9, -1.1, 1.7, 9, 1.7, 2.1, 1.35, 0, of(SitePen.AIR));
        p.round.tube(-9, 0.3, -1, 0.8, 8, 0.3, 2, 0.8, 0, of("dark_oak_wood", "moss_block", "dark_oak_wood"));
        for (int x = -8; x <= 7; x++) for (int z = -5; z <= 6; z++) if (SitePen.chance(x, 9, z) < 0.35 && Math.abs(z - (x + 9) * 3 / 17.0 + 1) < 1.2) p.set(x, 4, z, "moss_carpet");
        // El tocón, partido, y sus raíces al aire.
        p.round.disc(-13, -2, 0, 2.6, 0, 1, BARK);
        for (int i = 0; i < 9; i++) p.post(-13 + (int) Math.round(Math.cos(i * 0.7) * 2), -2 + (int) Math.round(Math.sin(i * 0.7) * 2), 2, 2 + (int) (SitePen.chance(i, 2, 2) * 3), "dark_oak_wood");
        p.set(4, 1, -3, "red_mushroom");
        p.set(-3, 1, 4, "brown_mushroom");
        p.npc(0, 1, -5, "beast", 0);
        p.npc(3, 1, 6, "beast", 0);
    }

    /** Lo que queda de algo muy grande: el espinazo, las costillas y el cráneo. */
    static void bones(SitePen p) {
        litter(p, 9);
        for (int z = -6; z <= 6; z++) p.set(0, z % 3 == 0 ? 2 : 1, z, "bone_block[axis=z]");
        for (int z = -5; z <= 4; z += 3) {
            int at = z, wide = z == -2 || z == 1 ? 4 : 3, tall = wide + 1;
            p.both(() -> {
                p.set(1, 2, at, "bone_block[axis=x]");
                for (int i = 1; i <= 7; i++) {
                    double a = Math.PI * i / 8;
                    p.set((int) Math.round(Math.sin(a) * wide) + 1, (int) Math.round(tall * (1 - Math.cos(a)) / 2) + 1, at, "bone_block[axis=y]");
                }
            });
        }
        // El cráneo, medio enterrado.
        p.round.ball(0, 1.5, -9, 2.4, 2.2, 2.8, 0, of("bone_block"));
        p.round.ball(0, 1.2, -9.6, 1.4, 1.2, 2.2, 0, of(SitePen.AIR));
        p.set(-2, 2, -11, SitePen.AIR);
        p.set(2, 2, -11, SitePen.AIR);
        p.both(() -> p.box(1, 0, -12, 1, 0, -12, "bone_block"));
        for (int i = 0; i < 5; i++) p.set((int) (SitePen.chance(i, 4, 4) * 12) - 6, 1, (int) (SitePen.chance(i, 5, 4) * 12) - 6, "cobweb");
        p.npc(6, 1, 0, "beast", 270);
    }

    // ── La madriguera ─────────────────────────────────────────────────────────

    /** Un montículo bajo el árbol más viejo. Se entra entre las raíces y el suelo baja hacia el fondo. */
    static void den(SitePen p) {
        litter(p, 17);
        p.round.ball(0, 0, 0, 13.4, 9.4, 13.4, 0, (x, y, z) -> y < -7 ? null : y >= 0 && Math.hypot(x, z) > 12 && SitePen.chance(x, y, z) < 0.4 ? null : y > 0 && skin(x, y, z) ? "grass_block" : EARTH.at(x, y, z));
        giant(p, 9, 24, 3.4, 47, 7);
        // Raíces gordas que abrazan el montículo; dos hacen de puerta.
        for (int i = 0; i < 9; i++) {
            double a = -Math.PI / 2 + (i == 0 ? 0.36 : i == 8 ? -0.36 : 0.36 + (i * (Math.PI * 2 - 0.72) / 8)), x = Math.cos(a), z = Math.sin(a);
            p.round.path(BARK, x * 1.5, 12, z * 1.5, 1.6, x * 6, 9, z * 6, 1.5, x * 11.5, 5, z * 11.5, 1.3, x * 15.5, -1, z * 15.5, 1.0);
        }
        // El hueco.
        p.round.ball(0, 1, 1, 10, 5.6, 9.6, 0, of(SitePen.AIR));
        p.box(-2, 1, -16, 2, 4, -6, SitePen.AIR);
        p.box(-1, 5, -14, 1, 5, -6, SitePen.AIR);
        p.round.disc(0, 1, 0, 9.4, -3, -3, (x, y, z) -> SitePen.chance(x, y, z) < 0.3 ? "moss_block" : SitePen.chance(z, y, x) < 0.3 ? "gravel" : "coarse_dirt");
        for (int i = 0; i < 4; i++) { // la rampa de entrada
            p.box(-2, -4, -10 + i, 2, -i, -10 + i, "coarse_dirt");
            p.box(-2, 1 - i, -10 + i, 2, 3, -10 + i, SitePen.AIR);
        }
        // Dentro: raíces que cuelgan con bayas que dan luz, huesos y telarañas.
        for (int i = 0; i < 9; i++) {
            double a = i * 0.7 + 0.3;
            int x = (int) Math.round(Math.cos(a) * 5.5), z = 1 + (int) Math.round(Math.sin(a) * 5.5), top = roof(x, z);
            p.set(x, top, z, "rooted_dirt");
            p.box(x, top - 2, z, x, top - 1, z, (u, y, w) -> y == top - 2 ? "cave_vines[berries=true]" : "cave_vines_plant[berries=true]");
        }
        for (int[] at : new int[][] {{-7, -1}, {7, 0}, {-6, 5}, {6, 6}}) {
            p.set(at[0], -2, at[1], "cobweb");
            p.set(at[0] - Integer.signum(at[0]), -2, at[1] + 1, "bone_block[axis=x]");
        }
        // El nido, y detrás lo que ha ido arrastrando hasta aquí.
        p.round.disc(0, 5, 2.2, 3.4, -2, -2, of("hay_block", "dark_oak_wood", "moss_block"));
        p.round.disc(0, 5, 0, 2.1, -2, -2, of("moss_carpet"));
        p.chest(-4, -2, 6, "north", Loot.CAMP);
        p.chest(4, -2, 7, "north", Loot.VEILED);
        p.npc(0, -2, 0, "alpha", 180);
        p.npc(-9, 1, -14, "beast", 0);
        p.npc(9, 1, -14, "beast", 0);
        p.npc(-16, 1, 7, "beast", 90);
        p.npc(15, 1, 5, "beast", 270);
    }

    private static boolean skin(int x, int y, int z) { return sq(x / 13.4) + sq((y + 1) / 9.4) + sq(z / 13.4) > 1; }

    /** El primer bloque macizo sobre el hueco. */
    private static int roof(int x, int z) { return 1 + (int) Math.floor(5.6 * Math.sqrt(Math.max(0, 1 - sq(x / 10.0) - sq((z - 1) / 9.6)))) + 1; }
}
