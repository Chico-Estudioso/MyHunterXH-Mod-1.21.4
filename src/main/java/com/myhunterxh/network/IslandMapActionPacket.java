package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.island.IslandMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: un botón del mapa de la isla ("guide:x", "travel:x", "train:x" o "home"). */
public record IslandMapActionPacket(String action) implements CustomPacketPayload {

    public static final Type<IslandMapActionPacket> TYPE = new Type<>(MyHunterXH.id("island_map_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, IslandMapActionPacket> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeUtf(p.action, 48),
            buf -> new IslandMapActionPacket(buf.readUtf(48)));

    public static void handleServer(IslandMapActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) IslandMap.act(sp, payload.action);
        });
    }

    @Override
    public Type<IslandMapActionPacket> type() { return TYPE; }
}
