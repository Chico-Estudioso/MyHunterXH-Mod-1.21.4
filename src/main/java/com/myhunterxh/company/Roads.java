package com.myhunterxh.company;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;

/**
 * Los caminos: de la puerta de cada edificio al estandarte, compartiendo tramo cuando pueden, con una farola de vez en cuando. Se pisan
 * solos, poco a poco, y solo cambian hierba y tierra: nada de lo que haya puesto alguien.
 */
final class Roads {
    private static final int R = Clan.RADIUS + 2, N = 2 * R + 1, LAMP_EVERY = 11;
    private static final Map<UUID, Deque<Tile>> TODO = new HashMap<>();

    /** Un trozo de camino, o una farola. */
    private record Tile(int x, int z, boolean lamp) {}

    private Roads() {}

    /** Ha cambiado algo: se vuelven a mirar. */
    static void redo(Clan clan) { TODO.remove(clan.owner); }

    static void forgetAll() { TODO.clear(); }

    /** Un segundo: un par de tramos. */
    static void second(ServerLevel level, Clan clan) {
        Deque<Tile> todo = TODO.get(clan.owner);
        if (todo == null) {
            if (clan.buildings.stream().noneMatch(b -> b.level > 0) || !level.hasChunksAt(clan.banner.offset(-R, 0, -R), clan.banner.offset(R, 0, R))) return;
            TODO.put(clan.owner, todo = plan(level, clan));
        }
        for (int laid = 0; laid < 3 && !todo.isEmpty(); ) if (lay(level, clan, todo.poll())) laid++;
    }

    /** Todos de golpe, para las pruebas y los comandos. */
    static void rush(ServerLevel level, Clan clan) {
        Deque<Tile> all = plan(level, clan);
        all.forEach(t -> lay(level, clan, t));
        TODO.put(clan.owner, new ArrayDeque<>());
    }

    /** Desde el estandarte hacia fuera, por donde menos cueste; luego cada puerta vuelve por sus pasos. */
    private static Deque<Tile> plan(ServerLevel level, Clan clan) {
        int x0 = clan.banner.getX() - R, z0 = clan.banner.getZ() - R;
        int[] high = new int[N * N], from = new int[N * N];
        double[] cost = new double[N * N];
        boolean[] shut = new boolean[N * N];
        Arrays.fill(cost, Double.MAX_VALUE);
        Arrays.fill(from, -1);
        for (int i = 0; i < N * N; i++) high[i] = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x0 + i % N, z0 + i / N);
        for (Building b : clan.buildings) {
            for (int x = 0; x < b.sizeX(); x++) for (int z = 0; z < b.sizeZ(); z++) {
                int i = index(b.origin.getX() + x - x0, b.origin.getZ() + z - z0);
                if (i >= 0) shut[i] = true;
            }
        }
        PriorityQueue<double[]> open = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        cost[R * N + R] = 0;
        open.add(new double[] {0, R * N + R});
        while (!open.isEmpty()) {
            double[] top = open.poll();
            int i = (int) top[1];
            if (top[0] > cost[i]) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int j = index(i % N + d.getStepX(), i / N + d.getStepZ());
                if (j < 0 || shut[j]) continue;
                int climb = Math.abs(high[j] - high[i]);
                boolean wet = !level.getFluidState(new BlockPos(x0 + j % N, high[j] - 1, z0 + j / N)).isEmpty();
                double now = cost[i] + 1 + (climb > 1 ? 14 : climb * 2) + (wet ? 25 : 0);
                if (now >= cost[j]) continue;
                cost[j] = now;
                from[j] = i;
                open.add(new double[] {now, j});
            }
        }
        List<Tile> road = new ArrayList<>(), lamps = new ArrayList<>();
        Set<Integer> done = new HashSet<>();
        for (Building b : clan.buildings) {
            if (b.level == 0) continue;
            BlockPos door = b.at(b.kind.width / 2, 0, -1);
            int at = index(door.getX() - x0, door.getZ() - z0), walked = 0;
            for (; at >= 0 && from[at] >= 0; at = from[at]) {
                if (!done.add(at)) break; // de aquí en adelante ya hay camino
                int step = from[at], dx = step % N - at % N, dz = step / N - at / N, side = index(at % N + Math.abs(dz), at / N + Math.abs(dx));
                road.add(new Tile(x0 + at % N, z0 + at / N, false));
                if (side >= 0 && !shut[side]) road.add(new Tile(x0 + side % N, z0 + side / N, false));
                int post = index(at % N - Math.abs(dz), at / N - Math.abs(dx));
                if (++walked % LAMP_EVERY == LAMP_EVERY / 2 && post >= 0 && !shut[post] && high[post] == high[at]) lamps.add(new Tile(x0 + post % N, z0 + post / N, true));
            }
        }
        lamps.removeIf(l -> road.contains(new Tile(l.x, l.z, false)));
        road.addAll(lamps);
        return new ArrayDeque<>(road);
    }

    private static int index(int x, int z) { return x < 0 || z < 0 || x >= N || z >= N ? -1 : z * N + x; }

    /** Pone ese trozo. False si ahí ya está o no se puede. */
    private static boolean lay(ServerLevel level, Clan clan, Tile t) {
        if (!level.isLoaded(new BlockPos(t.x, clan.banner.getY(), t.z))) return false;
        BlockPos up = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(t.x, 0, t.z)), ground = up.below();
        BlockState now = level.getBlockState(ground), over = level.getBlockState(up);
        if (!now.is(BlockTags.DIRT) || !over.isAir() && !over.canBeReplaced() && !over.is(BlockTags.FLOWERS) || !over.getFluidState().isEmpty()) return false;
        if (t.lamp) {
            // Que no caigan dos juntas al volver a trazar los caminos.
            for (long l : clan.lamps) if (BlockPos.of(l).closerThan(up, LAMP_EVERY - 3)) return false;
            level.setBlock(up, Blocks.DARK_OAK_FENCE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(up.above(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false), Block.UPDATE_ALL);
            clan.lamps.add(up.asLong());
        } else {
            if (!over.isAir()) level.setBlock(up, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            level.setBlock(ground, Blocks.DIRT_PATH.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.playSound(null, up, SoundEvents.SHOVEL_FLATTEN, SoundSource.BLOCKS, 0.4F, 1);
        return true;
    }

    /** ¿Es esto parte de una farola nuestra? */
    static boolean isLamp(Clan clan, BlockPos at) { return clan.lamps.contains(at.asLong()) || clan.lamps.contains(at.below().asLong()); }
}
