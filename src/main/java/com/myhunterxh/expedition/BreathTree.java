package com.myhunterxh.expedition;

import com.myhunterxh.common.registry.ContinentBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** El árbol del aliento: tronco torcido, copa ancha y frutos colgando. Siempre igual, para que se reconozca. */
public final class BreathTree {

    /** Hueco que hace falta sobre el brote. */
    private static final int TRUNK = 7;
    /** Frutos: dónde cuelgan, contado desde el brote. */
    private static final int[][] FRUITS = {{3, 6, 1}, {-3, 5, -1}, {1, 6, -3}, {-1, 5, 3}, {4, 6, -2}, {-4, 6, 2}, {0, 6, 4}};

    private BreathTree() {}

    /** ¿Cabe el tronco? Las hojas se acomodan a lo que haya. */
    public static boolean fits(ServerLevel level, BlockPos at) {
        for (int y = 1; y <= TRUNK + 1; y++) if (!free(level, at.offset(lean(y), y, 0))) return false;
        return true;
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced() || state.getBlock() instanceof LeavesBlock || state.is(ContinentBlocks.BREATH_SAPLING.get());
    }

    /** Cuánto se ha torcido el tronco a esa altura. */
    private static int lean(int y) { return y < 3 ? 0 : y < 6 ? 1 : 0; }

    public static void grow(ServerLevel level, BlockPos at) {
        BlockState log = ContinentBlocks.BREATH_LOG.get().defaultBlockState();
        BlockState leaves = ContinentBlocks.BREATH_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int y = 0; y <= TRUNK; y++) set(level, at.offset(lean(y), y, 0), log);
        // Dos raíces a la vista y cuatro ramas.
        for (int[] d : new int[][]{{-1, 0, 0}, {0, 0, 1}, {2, 5, 0}, {-1, 6, 0}, {0, 6, 1}, {0, 5, -1}, {-2, 6, 0}, {0, 7, 2}, {3, 6, 0}, {1, 6, -2}}) set(level, at.offset(d[0], d[1], d[2]), log);
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                for (int y = -1; y <= 3; y++) {
                    double d = x * x + z * z + (y > 0 ? y * y * 4.2 : 0);
                    boolean skirt = y == -1;
                    if (skirt ? d > 34 || d < 14 || (x * 7 + z * 13 & 3) != 0 : d > 32 - (x * 5 + z * 3 & 7)) continue;
                    set(level, at.offset(x, TRUNK + y, z), leaves);
                }
            }
        }
        BlockState fruit = ContinentBlocks.HANGING_FRUIT.get().defaultBlockState().setValue(HangingFruitBlock.RIPE, true);
        for (int[] f : FRUITS) {
            BlockPos pos = at.offset(f[0], f[1], f[2]);
            // Que siempre tenga una hoja de la que colgar.
            set(level, pos.above(), leaves);
            if (level.getBlockState(pos.above()).is(leaves.getBlock())) {
                if (level.getBlockState(pos).is(leaves.getBlock())) level.removeBlock(pos, false);
                set(level, pos, fruit);
            }
        }
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        if (free(level, pos)) level.setBlockAndUpdate(pos, state);
    }
}
