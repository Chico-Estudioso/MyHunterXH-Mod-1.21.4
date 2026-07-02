package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.items.BloodVialItem;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Aplicaciones de Shu (周) de la <b>azada</b>, por clic derecho:
 * <ul>
 *   <li><b>Fertilizar</b> — acelera el crecimiento de las plantas cercanas (como hueso) en 3×3,
 *       gastando un poco de aura por uso.</li>
 *   <li><b>Cosechar 3×3 + replantar</b> — recoge los cultivos maduros en 3×3 y los deja replantados.</li>
 * </ul>
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ShuFarming {

    /** Aura consumida por cada uso de Fertilizar. */
    private static final float FERTILIZE_COST = 3.0F;

    private ShuFarming() {}

    @SubscribeEvent
    public static void onRightClick(final PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        ItemStack held = event.getItemStack();
        ShuApp app = ShuEffects.active(player, held);
        if (app == ShuApp.FERTILIZE) {
            if (fertilize(player, event.getPos())) event.setCanceled(true);
        } else if (app == ShuApp.HARVEST_REPLANT) {
            if (harvest(player, held, event.getPos())) event.setCanceled(true);
        }
    }

    // ── Sangre mortal: matar con la azada suelta 2 viales de sangre del mob ─
    @SubscribeEvent
    public static void onKill(final LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (ShuEffects.active(player, player.getMainHandItem()) != ShuApp.BLOOD_DEATH) return;

        LivingEntity dead = event.getEntity();
        if (dead instanceof Player) return; // nada de sangre de jugadores

        ServerLevel level = player.serverLevel();
        ItemStack vials = BloodVialItem.create(dead.getType(), 2);
        level.addFreshEntity(new ItemEntity(level, dead.getX(), dead.getY() + 0.3, dead.getZ(), vials));
    }

    // ── Fertilizar ────────────────────────────────────────────────────────
    private static boolean fertilize(ServerPlayer player, BlockPos center) {
        ServerLevel level = player.serverLevel();
        INenCapability cap = NenCapabilityProvider.get(player);
        RandomSource rng = level.getRandom();
        boolean any = false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos pos = center.offset(dx, 0, dz);
                BlockState st = level.getBlockState(pos);
                if (st.getBlock() instanceof BonemealableBlock bm
                        && bm.isValidBonemealTarget(level, pos, st)) {
                    if (!cap.consumeAura(FERTILIZE_COST, false)) {
                        return any; // sin aura suficiente: para aquí
                    }
                    bm.performBonemeal(level, rng, pos, st);
                    level.levelEvent(1505, pos, 0); // partículas de hueso
                    any = true;
                }
            }
        }
        if (any) NenCapabilityProvider.sync(player);
        return any;
    }

    // ── Cosechar 3×3 + replantar ──────────────────────────────────────────
    private static boolean harvest(ServerPlayer player, ItemStack held, BlockPos center) {
        ServerLevel level = player.serverLevel();
        boolean any = false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos pos = center.offset(dx, 0, dz);
                BlockState st = level.getBlockState(pos);
                if (st.getBlock() instanceof CropBlock crop && crop.isMaxAge(st)) {
                    Block.dropResources(st, level, pos, null, player, held);
                    level.setBlock(pos, crop.getStateForAge(0), 3);
                    any = true;
                }
            }
        }
        if (any) {
            level.playSound(null, center, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return any;
    }
}
