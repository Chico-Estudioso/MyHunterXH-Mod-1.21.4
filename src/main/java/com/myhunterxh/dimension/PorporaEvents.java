package com.myhunterxh.dimension;

import com.myhunterxh.MyHunterXH;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

/**
 * Reglas de la Pórpora Dimensión: los bloques del santuario no se rompen ni se colocan, y quien
 * caiga al vacío es devuelto a su punto de origen.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class PorporaEvents {

    private PorporaEvents() {}

    @SubscribeEvent
    public static void onBlockBreak(final BlockEvent.BreakEvent event) {
        if (event.getPlayer() != null && event.getPlayer().level().dimension() == Porpora.DIM) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(final BlockEvent.EntityPlaceEvent event) {
        Entity placer = event.getEntity();
        if (placer != null && placer.level().dimension() == Porpora.DIM) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) return;
        ServerLevel dim = event.getServer().getLevel(Porpora.DIM);
        if (dim == null) return;
        for (ServerPlayer player : List.copyOf(dim.players())) {
            // Mundo con terreno hasta y=-64: solo rescatamos si alguien cae por debajo del mundo.
            if (player.getY() < -60) {
                Porpora.leave(player);
            }
        }
    }
}
