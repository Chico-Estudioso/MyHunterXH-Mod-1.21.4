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
     * Construye la plataforma de purpur del hub sobre la superficie del terreno generado: fuerza la
     * generación del chunk central, busca la altura del suelo, asienta la plataforma ahí y despeja un
     * hueco de aire encima para que sea un claro usable aunque esté entre colinas. Devuelve el suelo.
     */
    private static BlockPos buildHub(ServerLevel level) {
        level.getChunk(0, 0); // fuerza la generación del terreno bajo el hub
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
        int cx = 0, cy = surfaceY, cz = 0;

        BlockState floor = com.myhunterxh.common.registry.ModBlocks.PORPORA_GRASS_BLOCK.get().defaultBlockState();
        BlockState pillar = com.myhunterxh.common.registry.ModBlocks.PORPORA_LOG.get().defaultBlockState();
        BlockState core = Blocks.SHROOMLIGHT.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -HALF; dx <= HALF; dx++) {
            for (int dz = -HALF; dz <= HALF; dz++) {
                boolean border = Math.abs(dx) == HALF || Math.abs(dz) == HALF;
                m.set(cx + dx, cy, cz + dz);
                level.setBlock(m, border ? pillar : floor, 2);
                // Despeja un hueco de aire sobre la plataforma (por si está encajada en una colina).
                for (int dy = 1; dy <= 8; dy++) {
                    m.set(cx + dx, cy + dy, cz + dz);
                    level.setBlock(m, air, 2);
                }
                if (border) {
                    m.set(cx + dx, cy + 1, cz + dz);
                    level.setBlock(m, pillar, 2);
                }
            }
        }
        // Faro central iluminado.
        m.set(cx, cy + 1, cz);
        level.setBlock(m, core, 2);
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
