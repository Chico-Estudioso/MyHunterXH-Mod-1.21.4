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
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * <b>Greed Island</b>: dimensión-arena para combates 1v1 contra los bosses canónicos. Es un vacío
 * en el que se construye una pequeña arena cerrada (suelo + muros irrompibles) por cada combate, en
 * una "ranura" propia para que dos jugadores no se solapen. El jugador es teletransportado dentro y,
 * al terminar (o salir), devuelto a su punto de origen.
 *
 * <p>Fase A1: solo la fontanería de la dimensión (entrar/salir, construir arena, protección de
 * bloques). El framework de combate con boss + carta + recompensa llega en A2.</p>
 */
public final class GreedIsland {

    private GreedIsland() {}

    /** Clave de la dimensión definida por datapack ({@code data/myhunterxh/dimension/greed_island.json}). */
    public static final ResourceKey<Level> DIM =
            ResourceKey.create(Registries.DIMENSION, MyHunterXH.id("greed_island"));

    /** Semilateral de la arena (arena de 2*HALF+1 de lado) y altura de los muros. */
    private static final int ARENA_HALF = 10;
    private static final int WALL_HEIGHT = 9;
    /** Altura del suelo de cada arena. */
    private static final int FLOOR_Y = 64;
    /** Separación entre ranuras de arena para que no se solapen. */
    private static final int SLOT_SPACING = 512;

    /** Punto de retorno guardado al entrar, para devolver al jugador donde estaba. */
    private record Return(ResourceKey<Level> dim, Vec3 pos, float yRot, float xRot) {}

    private static final Map<UUID, Return> RETURNS = new HashMap<>();
    private static int nextSlot = 0;

    public static boolean isInside(ServerPlayer player) {
        return player.level().dimension() == DIM;
    }

    /** Centro (suelo) de la ranura {@code slot} de arena. */
    private static BlockPos slotCenter(int slot) {
        return new BlockPos(slot * SLOT_SPACING, FLOOR_Y, 0);
    }

    /**
     * Teletransporta al jugador a una arena nueva de Greed Island. Devuelve el centro del suelo de la
     * arena construida, o {@code null} si la dimensión no está disponible.
     */
    public static BlockPos enter(ServerPlayer player) {
        MinecraftServer server = player.server;
        ServerLevel dim = server.getLevel(DIM);
        if (dim == null) {
            player.displayClientMessage(Component.translatable("greedisland.myhunterxh.no_dim"), false);
            return null;
        }
        // Recuerda de dónde viene para poder devolverlo.
        RETURNS.put(player.getUUID(), new Return(player.level().dimension(),
                player.position(), player.getYRot(), player.getXRot()));

        BlockPos center = allocateArena(dim);
        BlockPos spawn = center.above();
        player.teleportTo(dim, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5,
                Set.<Relative>of(), 0.0F, 0.0F, true);
        return center;
    }

    /** Reserva y construye una arena nueva (en su propia ranura) y devuelve el centro de su suelo. */
    public static BlockPos allocateArena(ServerLevel dim) {
        BlockPos center = slotCenter(nextSlot++);
        buildArena(dim, center);
        return center;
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
        // Red de seguridad: spawn del overworld.
        ServerLevel overworld = server.overworld();
        BlockPos sp = overworld.getSharedSpawnPos();
        player.teleportTo(overworld, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5,
                Set.<Relative>of(), 0.0F, 0.0F, true);
    }

    /** Construye una arena cerrada: suelo macizo + muros irrompibles (barrera) alrededor. */
    private static void buildArena(ServerLevel level, BlockPos center) {
        BlockState floor = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        BlockState edge = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState wall = Blocks.BARRIER.defaultBlockState();
        int cx = center.getX(), cy = center.getY(), cz = center.getZ();

        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -ARENA_HALF; dx <= ARENA_HALF; dx++) {
            for (int dz = -ARENA_HALF; dz <= ARENA_HALF; dz++) {
                boolean border = Math.abs(dx) == ARENA_HALF || Math.abs(dz) == ARENA_HALF;
                m.set(cx + dx, cy, cz + dz);
                level.setBlock(m, border ? edge : floor, 2);
                if (border) {
                    for (int dy = 1; dy <= WALL_HEIGHT; dy++) {
                        m.set(cx + dx, cy + dy, cz + dz);
                        level.setBlock(m, wall, 2);
                    }
                }
            }
        }
    }
}
