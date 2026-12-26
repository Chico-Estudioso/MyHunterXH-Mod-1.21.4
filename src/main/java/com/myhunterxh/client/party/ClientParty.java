package com.myhunterxh.client.party;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.network.PartyPacket;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import javax.annotation.Nullable;
import java.util.List;

/** Lo último que ha dicho el servidor de tu grupo. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class ClientParty {

    private static final PartyPacket NOBODY = new PartyPacket("", false, List.of());
    private static PartyPacket now = NOBODY;

    private ClientParty() {}

    public static void receive(PartyPacket packet) { now = packet; }

    @SubscribeEvent
    public static void onLeave(final ClientPlayerNetworkEvent.LoggingOut event) { now = NOBODY; }

    public static boolean isIn() { return !now.members().isEmpty(); }
    public static String invitedBy() { return now.invitedBy(); }
    public static boolean canShare() { return now.canShare(); }

    private static String me() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? "" : mc.player.getGameProfile().getName();
    }

    /** Los demás. */
    public static List<PartyPacket.Member> others() { return now.members().stream().filter(m -> !m.name().equals(me())).toList(); }

    public static boolean iLead() { return now.members().stream().anyMatch(m -> m.leads() && m.name().equals(me())); }

    public static @Nullable PartyPacket.Member member(String name) {
        for (PartyPacket.Member m : now.members()) if (m.name().equalsIgnoreCase(name)) return m;
        return null;
    }
}
