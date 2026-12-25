package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Aplicaciones de Shu para el pico basadas en la rotura de bloques:
 * <ul>
 *   <li><b>Minar 3×3</b> — rompe también los 8 bloques del plano perpendicular a tu mirada.</li>
 *   <li><b>Picar en direcciones</b> — perfora en línea hacia donde miras (taladro de profundidad 3).</li>
 *   <li><b>Veta</b> — rompe en cadena los bloques conectados del mismo tipo (minado de vetas).</li>
 * </ul>
 * Con guardia de reentrada para no encadenar roturas infinitamente.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ShuMining {

    /** Tope de bloques que rompe una veta de un solo golpe (anti-lag). */
    private static final int VEIN_LIMIT = 64;
    /** Tope de troncos que tala un árbol de un solo golpe. */
    private static final int TREE_LIMIT = 128;

    private static boolean breaking = false;

    private ShuMining() {}

    @SubscribeEvent
    public static void onBreak(final BlockEvent.BreakEvent event) {
        if (breaking) return;
        if (event.getLevel().isClientSide()) return;
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;

        ItemStack held = player.getMainHandItem();
        List<ShuApp> apps = ShuEffects.all(player, held);
        if (apps.isEmpty()) return;
        com.myhunterxh.shu.ShuMastery.record(player, apps.get(0).category());

        BlockPos origin = event.getPos();

        breaking = true;
        try {
            for (ShuApp app : apps) {
                switch (app) {
                    case MINE_3X3, DIG_3X3 -> mine3x3(player, held, origin);
                    case DIG_DIRECTIONS, DIG_TUNNEL -> digForward(player, held, origin);
                    case VEIN -> mineVein(player, held, origin);
                    case FELL_TREE -> fellTree(player, held, origin);
                    default -> { }
                }
            }
        } finally {
            breaking = false;
        }
    }

    // ── Minar 3×3 ─────────────────────────────────────────────────────────
    private static void mine3x3(ServerPlayer player, ItemStack held, BlockPos origin) {
        Vec3 look = player.getLookAngle();
        Direction.Axis axis = Direction.getApproximateNearest(look.x, look.y, look.z).getAxis();
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) continue;
                breakExtra(player, held, offsetInPlane(origin, axis, a, b));
            }
        }
    }

    // ── Picar en direcciones (taladro hacia tu mirada) ────────────────────
    private static void digForward(ServerPlayer player, ItemStack held, BlockPos origin) {
        Vec3 look = player.getLookAngle();
        Direction facing = Direction.getApproximateNearest(look.x, look.y, look.z);
        BlockPos pos = origin;
        for (int i = 0; i < 2; i++) {           // 2 bloques más de profundidad
            pos = pos.relative(facing);
            breakExtra(player, held, pos);
        }
    }

    // ── Veta (minado en cadena del mismo bloque) ──────────────────────────
    private static void mineVein(ServerPlayer player, ItemStack held, BlockPos origin) {
        Block target = originBlock(player, origin);
        if (target == null) return;
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        visited.add(origin.immutable());
        queue.add(origin.immutable());
        int broken = 0;
        while (!queue.isEmpty() && broken < VEIN_LIMIT) {
            BlockPos cur = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos n = cur.offset(dx, dy, dz);
                        if (!visited.add(n.immutable())) continue;
                        if (player.level().getBlockState(n).is(target)) {
                            if (breakExtra(player, held, n)) {
                                broken++;
                                queue.add(n.immutable());
                                if (broken >= VEIN_LIMIT) return;
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Tala en cadena (hacha) ────────────────────────────────────────────
    private static void fellTree(ServerPlayer player, ItemStack held, BlockPos origin) {
        if (!player.level().getBlockState(origin).is(BlockTags.LOGS)) return;
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        visited.add(origin.immutable());
        queue.add(origin.immutable());
        int broken = 0;
        while (!queue.isEmpty() && broken < TREE_LIMIT) {
            BlockPos cur = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos n = cur.offset(dx, dy, dz);
                        if (!visited.add(n.immutable())) continue;
                        if (player.level().getBlockState(n).is(BlockTags.LOGS)) {
                            if (breakExtra(player, held, n)) {
                                broken++;
                                queue.add(n.immutable());
                                if (broken >= TREE_LIMIT) return;
                            }
                        }
                    }
                }
            }
        }
    }

    /** Bloque original que se está rompiendo (en BreakEvent aún sigue colocado). */
    private static Block originBlock(ServerPlayer player, BlockPos origin) {
        BlockState st = player.level().getBlockState(origin);
        return st.isAir() ? null : st.getBlock();
    }

    /** Desplaza {@code origin} dentro del plano perpendicular al eje {@code axis}. */
    private static BlockPos offsetInPlane(BlockPos origin, Direction.Axis axis, int a, int b) {
        return switch (axis) {
            case Y -> origin.offset(a, 0, b);   // mirando arriba/abajo -> plano XZ
            case X -> origin.offset(0, a, b);   // mirando este/oeste -> plano YZ
            case Z -> origin.offset(a, b, 0);   // mirando norte/sur -> plano XY
        };
    }

    /** Rompe un bloque extra como el jugador (drops + desgaste). Devuelve true si lo rompió. */
    private static boolean breakExtra(ServerPlayer player, ItemStack tool, BlockPos pos) {
        BlockState st = player.level().getBlockState(pos);
        if (st.isAir()) return false;
        float hardness = st.getDestroySpeed(player.level(), pos);
        if (hardness < 0) return false;                     // indestructible (bedrock, etc.)
        if (!tool.isCorrectToolForDrops(st)) return false;  // solo lo que el pico sabe romper
        return player.gameMode.destroyBlock(pos);           // rompe como el jugador
    }
}
