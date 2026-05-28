package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.exam.HunterExam;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Eventos del examen de Cazador: avanza las fases temporizadas (arena, ingenio) en
 * cada tick de servidor y gestiona el fallo por muerte o desconexion.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ExamEvents {

    private ExamEvents() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        HunterExam.get().tick(event.getServer());
    }

    @SubscribeEvent
    public static void onDeath(final LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HunterExam.get().onDeath(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HunterExam.get().onLogout(player.getUUID());
        }
    }
}
