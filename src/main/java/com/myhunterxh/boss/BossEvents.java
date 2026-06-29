package com.myhunterxh.boss;

import com.myhunterxh.MyHunterXH;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Engancha el bucle de combates de jefe al tick de servidor. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class BossEvents {

    private BossEvents() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        BossArena.tick(event.getServer());
    }

    /** Hace los combates de jefe no-letales: el golpe mortal se anula y el jugador se rinde. */
    @SubscribeEvent
    public static void onIncomingDamage(final LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && BossArena.isInFight(player.getUUID())
                && event.getAmount() >= player.getHealth()) {
            event.setCanceled(true);
            BossArena.forfeit(player);
        }
    }
}
