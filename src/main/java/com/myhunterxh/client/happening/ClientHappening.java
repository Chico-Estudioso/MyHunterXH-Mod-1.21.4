package com.myhunterxh.client.happening;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.happening.HappeningKind;
import com.myhunterxh.network.HappeningPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import org.jetbrains.annotations.Nullable;

/** Lo último que ha dicho el servidor del suceso que tienes apuntado. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class ClientHappening {

    private static HappeningPacket now = HappeningPacket.NONE;
    /** Momento del mundo en el que se acaba. */
    private static long ends;

    private ClientHappening() {}

    public static void receive(HappeningPacket packet) {
        BlockPos before = kind() == null ? null : now.at(), goal = ClientNenData.gpsTarget();
        now = packet;
        ends = time() + packet.seconds() * 20L;
        if (goal == null || !goal.equals(before)) return;
        // La brújula iba hacia él: se corrige si se ha movido un poco, y se quita si ya no hay nada.
        if (kind() == null) ClientNenData.clearGpsTarget();
        else if (!packet.at().equals(before)) ClientNenData.setGpsTarget(packet.at(), kind().title().getString());
    }

    private static long time() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime();
    }

    public static @Nullable HappeningKind kind() { return HappeningKind.byId(now.kind()); }
    public static BlockPos at() { return now.at(); }
    public static boolean isSettled() { return now.settled(); }
    public static int seconds() { return (int) Math.max(0, (ends - time()) / 20); }

    @SubscribeEvent
    public static void onLeave(final ClientPlayerNetworkEvent.LoggingOut event) { now = HappeningPacket.NONE; }
}
