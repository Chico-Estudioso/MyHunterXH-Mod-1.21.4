package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Aplicaciones de Shu para el pico basadas en la rotura de bloques. De momento: <b>Minar 3×3</b>
 * (rompe también los 8 bloques del plano perpendicular a tu mirada). Con guardia de reentrada para
 * no encadenar roturas infinitamente.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ShuMining {

    private static boolean breaking = false;

    private ShuMining() {}

    @SubscribeEvent
    public static void onBreak(final BlockEvent.BreakEvent event) {
        if (breaking) return;
        if (event.getLevel().isClientSide()) return;
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;

        ItemStack held = player.getMainHandItem();
        ShuApp app = ShuEffects.active(player, held);
        if (app != ShuApp.MINE_3X3) return;

        BlockPos origin = event.getPos();
        Vec3 look = player.getLookAngle();
        Direction facing = Direction.getApproximateNearest(look.x, look.y, look.z);
        Direction.Axis axis = facing.getAxis();

        breaking = true;
        try {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    if (a == 0 && b == 0) continue;
                    BlockPos pos = offsetInPlane(origin, axis, a, b);
                    breakExtra(player, held, pos);
                }
            }
        } finally {
            breaking = false;
        }
    }

    /** Desplaza {@code origin} dentro del plano perpendicular al eje {@code axis}. */
    private static BlockPos offsetInPlane(BlockPos origin, Direction.Axis axis, int a, int b) {
        return switch (axis) {
            case Y -> origin.offset(a, 0, b);   // mirando arriba/abajo -> plano XZ
            case X -> origin.offset(0, a, b);   // mirando este/oeste -> plano YZ
            case Z -> origin.offset(a, b, 0);   // mirando norte/sur -> plano XY
        };
    }

    private static void breakExtra(ServerPlayer player, ItemStack tool, BlockPos pos) {
        BlockState st = player.level().getBlockState(pos);
        if (st.isAir()) return;
        float hardness = st.getDestroySpeed(player.level(), pos);
        if (hardness < 0) return;                       // indestructible (bedrock, etc.)
        if (!tool.isCorrectToolForDrops(st)) return;    // solo lo que el pico sabe romper
        player.gameMode.destroyBlock(pos);              // rompe como el jugador (drops + desgaste)
    }
}
