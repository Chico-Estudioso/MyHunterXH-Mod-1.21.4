package com.myhunterxh.story;

import com.myhunterxh.MyHunterXH;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Engancha la cinemática de introducción (Fase 10.1) al bus de juego: avanza los diálogos
 * cada tick de servidor y cancela la rotura de bloques mientras el jugador está en la sala
 * de introducción (no debe poder destrozarla).
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class StoryEvents {

    private StoryEvents() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        IntroSequence.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onBlockBreak(final BlockEvent.BreakEvent event) {
        if (event.getPlayer() != null && IntroSequence.isActive(event.getPlayer().getUUID())) {
            event.setCanceled(true);
        }
    }
}
