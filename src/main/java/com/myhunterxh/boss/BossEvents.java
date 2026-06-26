package com.myhunterxh.boss;

import com.myhunterxh.MyHunterXH;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Engancha el bucle de combates de jefe al tick de servidor. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class BossEvents {

    private BossEvents() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        BossArena.tick(event.getServer());
    }
}
