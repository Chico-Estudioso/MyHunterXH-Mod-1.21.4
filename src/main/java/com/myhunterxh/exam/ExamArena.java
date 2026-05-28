package com.myhunterxh.exam;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Generacion de la arena temporal de examen (Fase 2). Framework de fase 1: levanta un
 * recinto cuadrado de paredes alrededor de un centro. Las oleadas de Candidatos y la
 * limpieza posterior se conectan sobre estas utilidades.
 */
public final class ExamArena {

    public static final int ARENA_SIZE = 30;
    public static final int WALL_HEIGHT = 6;

    private ExamArena() {}

    /** Construye un recinto amurallado de {@link #ARENA_SIZE} bloques centrado en {@code center}. */
    public static void build(ServerLevel level, BlockPos center) {
        int half = ARENA_SIZE / 2;
        BlockState wall = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();

        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                BlockPos floorPos = center.offset(x, -1, z);
                level.setBlockAndUpdate(floorPos, floor);

                boolean edge = x == -half || x == half || z == -half || z == half;
                if (edge) {
                    for (int y = 0; y < WALL_HEIGHT; y++) {
                        level.setBlockAndUpdate(center.offset(x, y, z), wall);
                    }
                }
            }
        }
    }

    public static boolean isInside(BlockPos center, BlockPos pos) {
        int half = ARENA_SIZE / 2;
        return Math.abs(pos.getX() - center.getX()) <= half
                && Math.abs(pos.getZ() - center.getZ()) <= half;
    }
}
