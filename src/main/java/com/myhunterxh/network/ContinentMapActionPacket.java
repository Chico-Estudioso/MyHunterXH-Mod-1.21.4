package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.expedition.Expedition;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: un botón del mapa del Continente ("guide:x", "travel:x" o "read:x"). */
public record ContinentMapActionPacket(String action) implements CustomPacketPayload {

    public static final Type<ContinentMapActionPacket> TYPE = new Type<>(MyHunterXH.id("continent_map_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ContinentMapActionPacket> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeUtf(p.action, 64),
            buf -> new ContinentMapActionPacket(buf.readUtf(64)));

    public static void handleServer(ContinentMapActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) Expedition.act(sp, payload.action);
        });
    }

    @Override
    public Type<ContinentMapActionPacket> type() { return TYPE; }
}
