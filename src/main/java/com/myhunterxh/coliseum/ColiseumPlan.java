package com.myhunterxh.coliseum;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * El plano del Coliseo del Cielo: una torre redonda con el vestíbulo abajo y cuatro pistas encima, una por piso. Se dibuja bloque a
 * bloque desde el centro del suelo del vestíbulo, que es el (0, 0, 0). No sabe nada del mundo.
 */
public final class ColiseumPlan {

    /** Radio de la torre, de la explanada y de la parte de pista donde se pelea. */
    public static final int RADIUS = 17, APRON = 22, RING = 10;
    /** Lo que mide cada piso y cuántas pistas hay. */
    public static final int STOREY = 12, RINGS = 4;
    /** Hasta dónde bajan los cimientos y dónde acaba la aguja. */
    public static final int DEPTH = 8, TOP = 104;
    private static final int BODY = STOREY * (RINGS + 1);

    /** Donde se llega, mirando al mostrador, y donde atiende la recepción. */
    public static final Vec3 ENTRY = new Vec3(0.5, 1, 7.5), DESK = new Vec3(0.5, 1, -7.5);

    private ColiseumPlan() {}

    /** El suelo de una pista (de 0 a 3), por donde se pisa. */
    public static int ringY(int ring) { return STOREY * (ring + 1) + 1; }

    /** Qué va ahí, o null si da igual lo que haya. Bajo el suelo solo se rellena lo que esté vacío. */
    public static BlockState at(int x, int y, int z) {
        double d = Math.sqrt(x * x + z * z);
        if (d > APRON + 0.4) return null;
        if (y < 0) return Blocks.STONE_BRICKS.defaultBlockState();
        if (y > BODY) return crown(x, y, z, d);
        boolean pillar = pillar(x, z, d, 12);
        if (d > RADIUS + (pillar ? 1.3 : 0.4)) return y == 0 ? apron(x, z, d) : y <= 24 ? air() : null;
        int storey = y / STOREY, h = y % STOREY;
        if (d > RADIUS - 1.6) return wall(x, z, d, storey, h, pillar);
        if (y == BODY) return Blocks.SMOOTH_QUARTZ.defaultBlockState();
        return storey == 0 ? hall(x, y, z, d) : ring(x, z, d, h);
    }

    private static BlockState air() { return Blocks.AIR.defaultBlockState(); }

    /** Los pilares, repartidos en {@code count} por la vuelta. */
    private static boolean pillar(int x, int z, double d, int count) {
        double step = Math.PI * 2 / count, off = Math.abs(Math.IEEEremainder(Math.atan2(z, x) - step / 2, step));
        return d * Math.sin(Math.min(off, Math.PI / 2)) < 0.9;
    }

    private static BlockState apron(int x, int z, double d) {
        if (d > APRON - 0.8) return Blocks.POLISHED_ANDESITE.defaultBlockState();
        if (Math.min(Math.abs(x), Math.abs(z)) <= 1) return Blocks.RED_TERRACOTTA.defaultBlockState();
        return Math.floorMod(x * 7 + z * 3, 9) == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState();
    }

    /** ¿Es uno de los tres portones? El cuarto lado lo ocupa el mostrador. */
    private static boolean door(int x, int z, int half) { return (Math.abs(x) <= half && z > 0) || Math.abs(z) <= half; }

    private static BlockState wall(int x, int z, double d, int storey, int h, boolean pillar) {
        if (storey == 0 && h > 0 && door(x, z, 1) && h <= 4) return air();
        if (storey == 0 && h > 0 && door(x, z, 2) && h <= 5) return Blocks.GOLD_BLOCK.defaultBlockState();
        if (h == 0) return Blocks.RED_TERRACOTTA.defaultBlockState();
        if (pillar) return h == 10 ? Blocks.SHROOMLIGHT.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState();
        if (h == 11) return Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
        if (h >= 4 && h <= 8) return d > RADIUS - 0.7 ? Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState() : air();
        return Blocks.SMOOTH_QUARTZ.defaultBlockState();
    }

    private static BlockState hall(int x, int y, int z, double d) {
        boolean carpet = (Math.abs(x) <= 1 && z > -6) || (Math.abs(z) <= 1 && Math.abs(x) > 1);
        boolean column = Math.abs(d - 11) < 1.1 && pillar(x, z, d, 8);
        if (y == 0) {
            if (d < 3.5) return Blocks.GOLD_BLOCK.defaultBlockState();
            return ((x + z) & 1) == 0 ? Blocks.POLISHED_DIORITE.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
        }
        if (column) return y == 6 ? Blocks.SHROOMLIGHT.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState();
        // El mostrador y, detrás, el estandarte de la casa.
        if (z == -6 && Math.abs(x) <= 4 && y == 1) return Math.abs(x) == 4 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
        if (z == -10 && Math.abs(x) <= 5 && y <= 8) {
            if (Math.abs(x) == 5 || y == 8) return Blocks.GOLD_BLOCK.defaultBlockState();
            return Math.abs(x) + Math.abs(y - 5) <= 1 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.RED_WOOL.defaultBlockState();
        }
        if (y == 1 && carpet) return Blocks.RED_CARPET.defaultBlockState();
        return air();
    }

    /** Una pista: el suelo de combate, un muro que solo se ve de rodillas para abajo y, detrás, tres filas de grada. */
    private static BlockState ring(int x, int z, double d, int h) {
        boolean lamp = Math.abs(d - 7) < 0.8 && pillar(x, z, d, 8);
        if (h == 0) {
            if (lamp) return Blocks.SEA_LANTERN.defaultBlockState();
            if (d > RING + 0.5) return Blocks.POLISHED_BLACKSTONE.defaultBlockState();
            if (d < 1.5 || Math.abs(d - RING) < 0.8 || Math.abs(d - 4) < 0.5) return Blocks.RED_TERRACOTTA.defaultBlockState();
            return ((x + z) & 1) == 0 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.POLISHED_DIORITE.defaultBlockState();
        }
        if (d <= RING + 0.5) return h == 11 && lamp ? Blocks.SEA_LANTERN.defaultBlockState() : air();
        if (d <= RING + 1.6) {
            if (h <= 2) return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            if (h == 3) return pillar(x, z, d, 12) ? Blocks.SHROOMLIGHT.defaultBlockState() : Blocks.GILDED_BLACKSTONE.defaultBlockState();
            return Blocks.BARRIER.defaultBlockState();
        }
        int seat = seat(d);
        return h < seat ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : h == seat ? Blocks.RED_WOOL.defaultBlockState() : air();
    }

    /** Hasta dónde sube la grada a esa distancia del centro. */
    static int seat(double d) { return d <= 13.1 ? 3 : d <= 14.4 ? 4 : 5; }

    /** Lo que hay encima de la última pista: dos cuerpos cada vez más estrechos y la aguja. */
    private static BlockState crown(int x, int y, int z, double d) {
        int from = y <= 78 ? BODY : 78, r = y <= 78 ? 13 : 9;
        if (y > 92) {
            double spire = 4.6 - (y - 92) * 0.4;
            return d <= Math.max(spire, y < TOP - 1 ? 0.5 : 0) ? (y >= TOP - 3 ? Blocks.SEA_LANTERN : Blocks.GOLD_BLOCK).defaultBlockState() : null;
        }
        if (y == BODY + 1) return Math.abs(d - RADIUS + 0.4) < 0.8 ? Blocks.QUARTZ_SLAB.defaultBlockState() : d <= r + 0.4 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : null;
        if (y == 78 || y == 92) return d <= r + 1.4 ? Blocks.RED_TERRACOTTA.defaultBlockState() : null;
        if (d > r + 0.4) return null;
        if (d <= r - 1.2) return air();
        int h = (y - from) % 6;
        if (pillar(x, z, d, r == 13 ? 12 : 8)) return h == 5 ? Blocks.SHROOMLIGHT.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState();
        return h >= 2 && h <= 4 ? Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
    }

    /** ¿Cae dentro de lo construido? */
    static boolean covers(int x, int y, int z) { return y >= -3 && y <= TOP && x * x + z * z <= (APRON + 0.4) * (APRON + 0.4); }

    /** En qué pista está ese punto, o -1. */
    static int ringAt(double x, double y, double z) {
        if (x * x + z * z > RADIUS * RADIUS || y < STOREY + 0.5 || y >= BODY) return -1;
        return (int) ((y - 0.5) / STOREY) - 1;
    }

    /** Cómo se pone: sin avisar a los vecinos, que ya vienen dibujados. */
    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    public static BlockPos offset(int i) {
        int side = APRON * 2 + 1;
        return new BlockPos(i / side % side - APRON, i / (side * side) - DEPTH, i % side - APRON);
    }

    public static int cells() { return (APRON * 2 + 1) * (APRON * 2 + 1) * (TOP + DEPTH + 1); }
}
