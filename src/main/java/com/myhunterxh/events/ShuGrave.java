package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.shu.GraveManager;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * <b>Sepulturero</b> (app de Shu de la pala): clic derecho crea una <b>tumba 2×2</b> temporal. Los
 * mobs que entran se ralentizan y, si matas a un mob dentro de tu tumba, sueltas su botín <b>como con
 * Botín III</b>. Solo hay una tumba por jugador (caduca con el Shu, ~10 s).
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ShuGrave {

    private static final int DURATION = 200; // 10 s

    private ShuGrave() {}

    // ── Colocar la tumba ──────────────────────────────────────────────────
    @SubscribeEvent
    public static void onPlace(final PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (ShuEffects.active(player, event.getItemStack()) != ShuApp.GRAVE_DIGGER) return;

        BlockPos center = event.getPos();
        long expiry = player.level().getGameTime() + DURATION;
        GraveManager.place(player.getUUID(), center, expiry);
        ((ServerLevel) player.level()).sendParticles(ParticleTypes.SOUL, center.getX() + 1.0, center.getY() + 1.0,
                center.getZ() + 1.0, 30, 1.0, 0.5, 1.0, 0.02);
        player.displayClientMessage(Component.translatable("shu.myhunterxh.grave_placed"), true);
        com.myhunterxh.shu.ShuMastery.record(player, com.myhunterxh.shu.ShuCategory.SHOVEL);
        event.setCanceled(true);
    }

    // ── Ralentizar mobs dentro y caducar la tumba ─────────────────────────
    @SubscribeEvent
    public static void onTick(final PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        GraveManager.Grave g = GraveManager.get(player.getUUID());
        if (g == null) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (g.expiry() < now) { GraveManager.remove(player.getUUID()); return; }

        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, GraveManager.box(g),
                e -> e.isAlive() && !(e instanceof Player))) {
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
        }
        if (now % 10 == 0) {
            BlockPos c = g.center();
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.getX() + 1.0, c.getY() + 0.2,
                    c.getZ() + 1.0, 4, 0.6, 0.05, 0.6, 0.0);
        }
    }

    // ── Botín mejorado (emula Botín III) al matar dentro de tu tumba ──────
    @SubscribeEvent
    public static void onDrops(final LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        GraveManager.Grave g = GraveManager.get(player.getUUID());
        if (g == null) return;

        LivingEntity dead = event.getEntity();
        long now = dead.level().getGameTime();
        if (g.expiry() < now || !GraveManager.inZone(g, dead.blockPosition())) return;

        RandomSource rng = dead.level().getRandom();
        ServerLevel level = (ServerLevel) dead.level();
        List<ItemEntity> extra = new ArrayList<>();
        for (ItemEntity ie : event.getDrops()) {
            ItemStack st = ie.getItem();
            if (st.getMaxStackSize() > 1) {           // solo apilables (botín típico, no equipo)
                int add = rng.nextInt(4);             // 0..3 extra, como Botín III
                if (add > 0) {
                    ItemStack copy = st.copy();
                    copy.setCount(add);
                    extra.add(new ItemEntity(level, dead.getX(), dead.getY(), dead.getZ(), copy));
                }
            }
        }
        event.getDrops().addAll(extra);
    }
}
