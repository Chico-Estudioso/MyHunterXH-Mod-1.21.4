package com.myhunterxh.boss;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.entity.NenMentor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Engancha los combates de jefe al juego: el tick, los golpes, las caídas y las desconexiones. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class BossEvents {

    private BossEvents() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        BossArena.tick(event.getServer());
    }

    private static boolean isMinion(Entity e) {
        return e.getPersistentData().getBoolean(BossBrain.MINION);
    }

    /** El último de la cola: el golpe ya lleva posturas, defensas y nivel. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncomingDamage(final LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BossTerms terms = BossArena.termsOf(player);
            if (terms != null) event.setAmount(terms.taken(player, event.getAmount()));
            return;
        }
        if (!(event.getEntity() instanceof NenMentor mentor)) return;
        if (isMinion(mentor)) {
            event.setCanceled(true);
            BossBrain brain = BossArena.brainOf(mentor);
            if (brain != null) brain.decoyHit(mentor);
            else mentor.discard();
        } else if (mentor.isBoss()) {
            BossBrain brain = BossArena.brainOf(mentor);
            if (brain == null) return;
            BossTerms terms = event.getSource().getEntity() instanceof ServerPlayer player ? BossArena.termsOf(player) : null;
            event.setAmount(brain.filterDamage(terms == null ? event.getAmount() : terms.dealt((ServerPlayer) event.getSource().getEntity(), event.getAmount())));
        } else if (mentor.toughness() > 1) { // un rival de los pisos altos del Coliseo
            event.setAmount(event.getAmount() / mentor.toughness());
        }
    }

    @SubscribeEvent
    public static void onDamaged(final LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof NenMentor mentor) || !mentor.isBoss()) return;
        BossBrain brain = BossArena.brainOf(mentor);
        if (brain != null) brain.damaged(event.getNewDamage());
    }

    /** Un combate de jefe no mata, y lo que crea un jefe no cuenta como víctima de nadie. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(final LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            float left = BossArena.saves(player);
            if (left <= 0) return;
            event.setCanceled(true);
            player.setHealth(left);
        } else if (isMinion(event.getEntity())) {
            event.setCanceled(true);
            event.getEntity().discard();
        }
    }

    @SubscribeEvent
    public static void onHeal(final LivingHealEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BossTerms terms = BossArena.termsOf(player);
        if (terms != null && !terms.heals()) event.setCanceled(true);
    }

    /** Un jefe o una copia que viene del disco es resto de un combate cortado. */
    @SubscribeEvent
    public static void onEntityJoin(final EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.loadedFromDisk()
                && (isMinion(event.getEntity()) || event.getEntity().getPersistentData().getBoolean(BossArena.BOSS))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogin(final PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) BossReturn.restore(player);
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) BossArena.forget(player);
    }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) {
        BossArena.closeAll();
    }
}
