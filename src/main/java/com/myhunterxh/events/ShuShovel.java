package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Aplicación de Shu (周) de la <b>pala</b>: <b>Auto-camino</b>. Clic derecho sobre tierra/hierba con la
 * pala impregnada convierte en camino de tierra (path) un área de 3×3 en la capa superior.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ShuShovel {

    private ShuShovel() {}

    @SubscribeEvent
    public static void onRightClick(final PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        ItemStack held = event.getItemStack();
        if (ShuEffects.active(player, held) != ShuApp.AUTO_PATH) return;

        ServerLevel level = player.serverLevel();
        BlockPos clicked = event.getPos();
        boolean any = false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos pos = clicked.offset(dx, 0, dz);
                if (flattenable(level.getBlockState(pos)) && level.getBlockState(pos.above()).isAir()) {
                    level.setBlock(pos, Blocks.DIRT_PATH.defaultBlockState(), 3);
                    any = true;
                }
            }
        }
        if (any) {
            level.playSound(null, clicked, net.minecraft.sounds.SoundEvents.SHOVEL_FLATTEN,
                    SoundSource.BLOCKS, 1.0F, 1.0F);
            com.myhunterxh.shu.ShuMastery.record(player, com.myhunterxh.shu.ShuCategory.SHOVEL);
            event.setCanceled(true); // evita el aplanado vanilla de 1 bloque encima
        }
    }

    /** Bloques que la pala vanilla convierte en camino. */
    private static boolean flattenable(BlockState st) {
        return st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.DIRT) || st.is(Blocks.PODZOL)
                || st.is(Blocks.COARSE_DIRT) || st.is(Blocks.MYCELIUM) || st.is(Blocks.ROOTED_DIRT);
    }
}
