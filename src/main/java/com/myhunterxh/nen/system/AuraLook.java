package com.myhunterxh.nen.system;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.network.AuraLookPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Cuenta a los demás cómo se ve cada jugador: su aura, su color y su título. Al ponerse a la vista y cada vez que cambia. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class AuraLook {

    private static final int EVERY = 4;
    private static final Map<UUID, AuraLookPacket> LAST = new HashMap<>();

    private AuraLook() {}

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % EVERY != 0) return;
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
            AuraLookPacket now = AuraLookPacket.of(p);
            if (!now.equals(LAST.put(p.getUUID(), now))) PacketDistributor.sendToPlayersTrackingEntity(p, now);
        }
    }

    @SubscribeEvent
    public static void onSeen(final PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer by) {
            PacketDistributor.sendToPlayer(by, AuraLookPacket.of(seen));
        }
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) { LAST.remove(event.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) { LAST.clear(); }
}
