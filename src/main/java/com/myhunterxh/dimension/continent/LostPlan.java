package com.myhunterxh.dimension.continent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.myhunterxh.dimension.ShapeNoise.chance;

/** Lo que hay tras la Segunda Muralla de los que se quedaron: las hogueras de Beyra, sus recuerdos y las corrientes que suben a las islas. */
public final class LostPlan {

    /** Los de la primera expedición que no volvieron. Beyra enciende una vela por cada uno. */
    public static final int LOST = 146;
    /** Altura del recuerdo sobre el suelo, y ancho por dentro del anillo de una corriente. */
    public static final int MARK_Y = 1;
    public static final double CURRENT_RADIUS = 2.6;

    private LostPlan() {}

    private static final List<int[]> CANDLES = candles();

    /** Las casillas alrededor del fuego, sin orden, dejando un paso a cada lado. */
    private static List<int[]> candles() {
        List<int[]> all = new ArrayList<>();
        for (int x = -11; x <= 11; x++) {
            for (int z = -11; z <= 11; z++) {
                double d = Math.hypot(x, z);
                if (d >= 5.6 && d <= 11.2 && Math.abs(x) > 1) all.add(new int[]{x, z});
            }
        }
        all.sort(Comparator.comparingDouble(c -> chance(c[0], c[1], 501)));
        return List.copyOf(all.subList(0, LOST));
    }

    static void bonfire(Brush b, Realm realm) {
        String rock = CampPlan.rockOf(realm);
        b.disc(0, 0, 0, 12, -2, -1, Brush.of(Blocks.BRICK, "deepslate_tiles", "cobbled_deepslate"));
        b.disc(0, 0, 3, 4.4, 0, 0, Brush.of("cobbled_deepslate", rock));
        b.disc(0, 0, 0, 2.9, 0, 0, (x, y, z) -> x == 0 && z == 0 ? "polished_deepslate" : "campfire[lit=true]");
        b.set(0, CampPlan.BEACON_Y, 0, Blocks.BEACON);
        // Los troncos, de pie y apoyados unos en otros.
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + 30), c = Math.cos(a), s = Math.sin(a);
            b.tube(c * 3.4, 0, s * 3.4, 0.6, c * 0.9, 9 + i % 2, s * 0.9, 0.5, (x, y, z) -> y > 6 ? Blocks.CINDER : "stripped_dark_oak_log");
        }
        for (int[] c : CANDLES) b.set(c[0], 0, c[1], "white_candle[lit=true]");
        // Donde se sienta a contar, y donde lo apunta.
        b.box(-1, 0, 8, 1, 0, 8, "stripped_dark_oak_log[axis=x]");
        b.set(0, 0, -7, "lectern[facing=north]");
    }

    static void memory(Brush b, Realm realm, int index) {
        switch (realm) {
            case FRAGUAS -> plate(b, index);
            case MAR_COLGANTE -> pool(b, index);
            default -> fold(b, index);
        }
    }

    /** Un yunque roto medio tapado de ceniza, con una chapa encima. */
    private static void plate(Brush b, int index) {
        double turn = index * 0.9;
        for (int i = 0; i < 5; i++) {
            double a = turn + i * 1.26, r = 3.6 + 1.6 * chance(i, index, 503);
            b.ball(Math.cos(a) * r, -0.4, Math.sin(a) * r, 2.6, 1.2 + 1.1 * chance(i, index, 504), 2.6, 0, (x, y, z) -> Brush.chance(x, y, z, 505) < 0.06 ? Blocks.CINDER : Blocks.ASH);
        }
        b.disc(0, 0, 0, 2.6, -1, -1, Brush.of("polished_basalt", Blocks.CINDER));
        b.box(-1, 0, -1, 1, MARK_Y + 1, 1, Blocks.AIR);
        b.set(0, 0, 0, "polished_basalt");
        b.set(0, MARK_Y, 0, Blocks.MEMORY);
        // El mango de un martillo clavado al lado: aquí se paró alguien.
        double c = Math.cos(turn + 2.2), s = Math.sin(turn + 2.2);
        b.tube(c * 2.4, -1, s * 2.4, 0.6, c * 3.6, 6, s * 3.6, 0.6, (x, y, z) -> "stripped_dark_oak_log");
        b.ball(c * 3.7, 6.6, s * 3.7, 1.7, 1.1, 1.7, 0, (x, y, z) -> "netherite_block");
    }

    /** Un charco redondo bajo un arco de piedra. */
    private static void pool(Brush b, int index) {
        b.disc(0, 0, 0, 5.4, -3, -1, (x, y, z) -> Math.hypot(x, z) > 4.4 ? "prismarine_bricks" : y == -3 ? "sea_lantern" : y == -2 ? "light_blue_stained_glass" : Blocks.WATER);
        b.set(0, -1, 0, "prismarine_bricks");
        b.set(0, 0, 0, "dark_prismarine");
        b.set(0, MARK_Y, 0, Blocks.MEMORY);
        double turn = index * 0.7, c = Math.cos(turn), s = Math.sin(turn), tall = 8 + index % 3 * 2;
        // El arco está partido por arriba, menos en los que quedan enteros.
        b.path(Brush.of("prismarine", "prismarine", "prismarine_bricks"), c * 6.4, -2, s * 6.4, 1.3, c * 6, tall * 0.7, s * 6, 1.1, c * 2.4, tall, s * 2.4, 0.9);
        b.path(Brush.of("prismarine", "prismarine", "prismarine_bricks"), -c * 6.4, -2, -s * 6.4, 1.3, -c * 6, tall * 0.7, -s * 6, 1.1,
                index % 3 == 0 ? -c * 2.4 : -c * 5, tall, index % 3 == 0 ? -s * 2.4 : -s * 5, 0.9);
    }

    /** Un pliegue del suelo, como una oreja, con lo que oyó dentro. */
    private static void fold(Brush b, int index) {
        double turn = index * 0.8, c = Math.cos(turn), s = Math.sin(turn);
        Brush.Paint skin = (x, y, z) -> Brush.chance(x, y, z, 507) < 0.16 ? Blocks.VEIN : Blocks.FLESH;
        b.disc(0, 0, 0, 5, -2, -1, skin);
        b.ball(0, 1, 0, 6, 8 + index % 3, 6, 1.8, (x, y, z) -> y < 0 || x * c + z * s > 1.5 ? null : skin.at(x, y, z));
        b.ball(-c * 1.5, 3, -s * 1.5, 3, 4.5, 3, 1.2, (x, y, z) -> y < 1 || x * c + z * s > -1.5 ? null : "nether_wart_block");
        b.set(0, 0, 0, Blocks.BONE);
        b.set(0, MARK_Y, 0, Blocks.MEMORY);
    }

    /** El anillo de piedra del que sale una corriente, a ras de agua. */
    static void current(Brush b, ContinentSite site) {
        int y = ContinentShape.SEA - site.floor - 1, cx = site.currentX() - site.x, cz = site.currentZ() - site.z;
        b.disc(cx, cz, CURRENT_RADIUS, 4, y - 1, y, (x, q, z) -> Math.abs(x - cx) == Math.abs(z - cz) ? "sea_lantern" : "prismarine_bricks");
    }
}
