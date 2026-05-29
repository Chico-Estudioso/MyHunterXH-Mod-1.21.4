package com.myhunterxh.exam;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Generacion de la arena temporal de examen (Fase 2). Levanta un recinto cuadrado de
 * paredes alrededor de un centro y guarda el estado original de cada bloque modificado
 * para poder restaurar el terreno al terminar el examen (sin dejar la arena en el mundo).
 */
public final class ExamArena {

    public static final int ARENA_SIZE = 30;
    public static final int WALL_HEIGHT = 6;

    private ExamArena() {}

    /** Estado previo de un bloque que la arena sobreescribio, para su restauracion. */
    public record BlockSnapshot(BlockPos pos, BlockState state) {}

    /**
     * Construye un recinto amurallado de {@link #ARENA_SIZE} bloques centrado en
     * {@code center} y devuelve el listado de bloques originales modificados para que
     * el llamador pueda restaurarlos despues con {@link #restore(ServerLevel, List)}.
     */
    public static List<BlockSnapshot> build(ServerLevel level, BlockPos center) {
        List<BlockSnapshot> snapshot = new ArrayList<>();
        int half = ARENA_SIZE / 2;
        BlockState wall = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();

        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                BlockPos floorPos = center.offset(x, -1, z);
                snapshot.add(new BlockSnapshot(floorPos.immutable(), level.getBlockState(floorPos)));
                level.setBlockAndUpdate(floorPos, floor);

                boolean edge = x == -half || x == half || z == -half || z == half;
                if (edge) {
                    for (int y = 0; y < WALL_HEIGHT; y++) {
                        BlockPos wallPos = center.offset(x, y, z);
                        snapshot.add(new BlockSnapshot(wallPos.immutable(), level.getBlockState(wallPos)));
                        level.setBlockAndUpdate(wallPos, wall);
                    }
                }
            }
        }
        return snapshot;
    }

    /** Restaura los bloques originales guardados en el snapshot (orden inverso). */
    public static void restore(ServerLevel level, List<BlockSnapshot> snapshot) {
        if (snapshot == null) return;
        for (int i = snapshot.size() - 1; i >= 0; i--) {
            BlockSnapshot s = snapshot.get(i);
            level.setBlockAndUpdate(s.pos(), s.state());
        }
        snapshot.clear();
    }

    public static boolean isInside(BlockPos center, BlockPos pos) {
        int half = ARENA_SIZE / 2;
        return Math.abs(pos.getX() - center.getX()) <= half
                && Math.abs(pos.getZ() - center.getZ()) <= half;
    }
}
