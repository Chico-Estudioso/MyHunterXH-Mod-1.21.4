package com.myhunterxh.dimension;

import com.myhunterxh.MyHunterXH;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * <b>Pórpora Dimensión</b>: el santuario etéreo de endgame, desbloqueado al derrotar a todos los
 * jefes de Greed Island. A diferencia de las arenas de combate, es un <i>hub</i> compartido y
 * persistente: una plataforma de purpur a la que se entra y de la que se sale conservando el punto
 * de origen. Aquí culminará el arco final (recompensas y reto definitivo en fases posteriores).
 */
public final class Porpora {

    private Porpora() {}

    /** Clave de la dimensión definida por datapack ({@code data/myhunterxh/dimension/porpora.json}). */
    public static final ResourceKey<Level> DIM =
            ResourceKey.create(Registries.DIMENSION, MyHunterXH.id("porpora"));

    /** Centro horizontal del hub; la altura se ajusta al terreno generado al construirlo. */
    private static final int HALF = 12;
    /** Suelo del hub, calculado sobre la superficie del terreno en la primera entrada. */
    private static BlockPos hubFloor = new BlockPos(0, 64, 0);

    /** Arenas de combate a máximo poder: flotan alto en el cielo de la Pórpora (abiertas, iluminadas). */
    private static final int ARENA_FLOOR_Y = 200;
    private static final int ARENA_HALF = 10;
    private static final int ARENA_WALL_HEIGHT = 9;
    private static final int ARENA_SPACING = 512;
    private static int nextArenaSlot = 0;

    private record Return(ResourceKey<Level> dim, Vec3 pos, float yRot, float xRot) {}

    private static final Map<UUID, Return> RETURNS = new HashMap<>();
    private static boolean built = false;

    public static boolean isInside(ServerPlayer player) {
        return player.level().dimension() == DIM;
    }

    /** Teletransporta al jugador al hub de la Pórpora. Devuelve false si la dimensión no existe. */
    public static boolean enter(ServerPlayer player) {
        MinecraftServer server = player.server;
        ServerLevel dim = server.getLevel(DIM);
        if (dim == null) {
            player.displayClientMessage(Component.translatable("porpora.myhunterxh.no_dim"), false);
            return false;
        }
        if (!built) {
            hubFloor = buildHub(dim);
            built = true;
        }
        RETURNS.put(player.getUUID(), new Return(player.level().dimension(),
                player.position(), player.getYRot(), player.getXRot()));
        BlockPos spawn = hubFloor.above();
        player.teleportTo(dim, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5,
                Set.<Relative>of(), 0.0F, 0.0F, true);
        player.displayClientMessage(Component.translatable("porpora.myhunterxh.welcome"), false);
        return true;
    }

    /** Devuelve al jugador a su punto de origen (o al spawn del overworld si no hay registro). */
    public static void leave(ServerPlayer player) {
        MinecraftServer server = player.server;
        Return r = RETURNS.remove(player.getUUID());
        if (r != null) {
            ServerLevel dest = server.getLevel(r.dim());
            if (dest != null) {
                player.teleportTo(dest, r.pos().x, r.pos().y, r.pos().z,
                        Set.<Relative>of(), r.yRot(), r.xRot(), true);
                return;
            }
        }
        ServerLevel overworld = server.overworld();
        BlockPos sp = overworld.getSharedSpawnPos();
        player.teleportTo(overworld, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5,
                Set.<Relative>of(), 0.0F, 0.0F, true);
    }

    /**
     * Construye el <b>Santuario de Pórpora</b> sobre la superficie del terreno generado: fuerza la
     * generación del chunk central, busca la altura del suelo y levanta ahí un santuario circular
     * (plataforma con borde, anillo de columnas con dosel y faroles, pebeteros y un medallón central),
     * despejando aire encima para que sea un claro usable aunque esté entre colinas. El punto de
     * aparición (centro, {@code cy+1}) se deja libre. Devuelve el suelo central.
     */
    private static BlockPos buildHub(ServerLevel level) {
        level.getChunk(0, 0); // fuerza la generación del terreno bajo el santuario
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
        int cx = 0, cy = surfaceY, cz = 0;

        BlockState floor = com.myhunterxh.common.registry.ModBlocks.PORPORA_GRASS_BLOCK.get().defaultBlockState();
        BlockState path = com.myhunterxh.common.registry.ModBlocks.PORPORA_ROCK.get().defaultBlockState();
        BlockState medallion = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        BlockState pillar = com.myhunterxh.common.registry.ModBlocks.PORPORA_LOG.get().defaultBlockState();
        BlockState canopy = com.myhunterxh.common.registry.ModBlocks.PORPORA_LEAVES.get().defaultBlockState();
        BlockState lamp = Blocks.SHROOMLIGHT.defaultBlockState();
        BlockState lantern = Blocks.LANTERN.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        // 1) Plataforma circular con borde de roca; despeja una cúpula de aire de 14 de alto encima.
        for (int dx = -HALF; dx <= HALF; dx++) {
            for (int dz = -HALF; dz <= HALF; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > HALF + 0.5) continue;
                boolean edge = dist > HALF - 1.2;
                m.set(cx + dx, cy, cz + dz);
                level.setBlock(m, edge ? path : floor, 2);
                for (int dy = 1; dy <= 14; dy++) {
                    m.set(cx + dx, cy + dy, cz + dz);
                    level.setBlock(m, air, 2);
                }
            }
        }

        // 2) Anillo de 8 columnas (log, altura 6) con farol arriba y un dosel de hojas que las une.
        int cols = 8;
        double ringR = HALF - 1;
        int[][] tops = new int[cols][2];
        for (int k = 0; k < cols; k++) {
            double a = k * (Math.PI * 2.0 / cols);
            int px = cx + (int) Math.round(Math.cos(a) * ringR);
            int pz = cz + (int) Math.round(Math.sin(a) * ringR);
            tops[k] = new int[]{px, pz};
            for (int dy = 1; dy <= 6; dy++) {
                m.set(px, cy + dy, pz);
                level.setBlock(m, pillar, 2);
            }
            m.set(px, cy + 7, pz);
            level.setBlock(m, lamp, 2);
        }
        // Dosel de hojas entre columnas consecutivas (línea a la altura de la copa).
        for (int k = 0; k < cols; k++) {
            int[] p1 = tops[k], p2 = tops[(k + 1) % cols];
            int steps = Math.max(Math.abs(p2[0] - p1[0]), Math.abs(p2[1] - p1[1]));
            for (int i = 0; i <= steps; i++) {
                int lx = p1[0] + (p2[0] - p1[0]) * i / Math.max(1, steps);
                int lz = p1[1] + (p2[1] - p1[1]) * i / Math.max(1, steps);
                m.set(lx, cy + 6, lz);
                if (level.getBlockState(m).isAir()) level.setBlock(m, canopy, 2);
            }
        }

        // 3) Pebeteros (postes con farol) en 4 puntos intermedios, a media distancia del centro.
        for (int[] c : new int[][]{{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) {
            m.set(cx + c[0], cy + 1, cz + c[1]);
            level.setBlock(m, pillar, 2);
            m.set(cx + c[0], cy + 2, cz + c[1]);
            level.setBlock(m, lantern, 2);
        }

        // 4) Medallón central (roseta de roca/ladrillo cincelado); el centro (spawn) queda libre arriba.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue; // esquinas fuera → roseta
                m.set(cx + dx, cy, cz + dz);
                level.setBlock(m, (dx == 0 && dz == 0) ? lamp : medallion, 2);
            }
        }
        // El centro luce por debajo (lamp en cy) pero el spawn (cy+1) queda despejado.
        return new BlockPos(cx, cy, cz);
    }

    /** Reserva y construye una arena de combate (en su ranura, lejos del hub) y devuelve su centro. */
    public static BlockPos allocateArena(ServerLevel dim) {
        BlockPos center = new BlockPos(1000 + nextArenaSlot * ARENA_SPACING, ARENA_FLOOR_Y, 0);
        nextArenaSlot++;
        buildArena(dim, center);
        return center;
    }

    /** Arena cerrada de purpur con muros irrompibles de barrera. */
    private static void buildArena(ServerLevel level, BlockPos center) {
        BlockState floor = Blocks.PURPUR_BLOCK.defaultBlockState();
        BlockState edge = Blocks.PURPUR_PILLAR.defaultBlockState();
        BlockState wall = Blocks.BARRIER.defaultBlockState();
        int cx = center.getX(), cy = center.getY(), cz = center.getZ();

        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -ARENA_HALF; dx <= ARENA_HALF; dx++) {
            for (int dz = -ARENA_HALF; dz <= ARENA_HALF; dz++) {
                boolean border = Math.abs(dx) == ARENA_HALF || Math.abs(dz) == ARENA_HALF;
                m.set(cx + dx, cy, cz + dz);
                level.setBlock(m, border ? edge : floor, 2);
                if (border) {
                    for (int dy = 1; dy <= ARENA_WALL_HEIGHT; dy++) {
                        m.set(cx + dx, cy + dy, cz + dz);
                        level.setBlock(m, wall, 2);
                    }
                }
            }
        }
    }
}
