package com.myhunterxh.dimension;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

/**
 * Reglas de la dimensión Greed Island: los bloques no se pueden romper ni colocar (la arena es
 * indestructible) y, como red de seguridad, cualquier jugador que caiga al vacío es devuelto a su
 * punto de origen en vez de morir.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class GreedIslandEvents {

    private GreedIslandEvents() {}

    @SubscribeEvent
    public static void onBlockBreak(final BlockEvent.BreakEvent event) {
        if (event.getPlayer() != null && event.getPlayer().level().dimension() == GreedIsland.DIM) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(final BlockEvent.EntityPlaceEvent event) {
        Entity placer = event.getEntity();
        if (placer != null && placer.level().dimension() == GreedIsland.DIM) {
            event.setCanceled(true);
        }
    }

    /** Anti-vacío: saca de la arena a quien se haya caído por debajo del suelo. */
    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) return;
        ServerLevel dim = event.getServer().getLevel(GreedIsland.DIM);
        if (dim == null) return;
        for (ServerPlayer player : List.copyOf(dim.players())) {
            if (player.getY() >= 45) continue;
            if (BossArena.isInFight(player.getUUID())) BossArena.forfeit(player);
            else GreedIsland.leave(player);
        }
    }
}
