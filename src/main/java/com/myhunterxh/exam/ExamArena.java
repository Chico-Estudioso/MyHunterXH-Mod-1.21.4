package com.myhunterxh.exam;

import com.myhunterxh.story.BlockKeeper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Arena temporal del examen: un recinto cuadrado, despejado y con luz, alrededor de un centro. Al terminar se devuelve el
 * terreno tal y como estaba.
 */
public final class ExamArena {

    public static final int ARENA_SIZE = 30;
    public static final int WALL_HEIGHT = 6;
    /** Una luz en el suelo cada tantos bloques: a oscuras aparecían zombis en mitad del examen. */
    private static final int LIGHT_EVERY = 5;

    private ExamArena() {}

    /** Levanta la arena. Lo que devuelve sabe deshacerla. */
    public static BlockKeeper build(ServerLevel level, BlockPos center) {
        BlockKeeper keeper = new BlockKeeper(level);
        int half = ARENA_SIZE / 2;
        BlockState wall = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState light = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        // De arriba abajo: así no cae arena ni grava sobre lo ya despejado.
        for (int y = WALL_HEIGHT - 1; y >= -1; y--) {
            for (int x = -half; x <= half; x++) {
                for (int z = -half; z <= half; z++) {
                    boolean edge = Math.abs(x) == half || Math.abs(z) == half;
                    BlockState state = y == -1 ? (x % LIGHT_EVERY == 0 && z % LIGHT_EVERY == 0 ? light : floor)
                            : edge ? wall : air;
                    keeper.set(center.offset(x, y, z), state);
                }
            }
        }
        return keeper;
    }

    public static boolean isInside(BlockPos center, BlockPos pos) {
        int half = ARENA_SIZE / 2;
        return Math.abs(pos.getX() - center.getX()) <= half
                && Math.abs(pos.getZ() - center.getZ()) <= half;
    }
}
