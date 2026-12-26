package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hatsu.clash.Clashes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: ha pulsado en un choque. {@code at} es el tick de su propio reloj, para que lo que tarda la red no cuente en contra. */
public record ClashBeatPacket(int at) implements CustomPacketPayload {

    public static final Type<ClashBeatPacket> TYPE = new Type<>(MyHunterXH.id("clash_beat"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClashBeatPacket> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeVarInt(p.at), buf -> new ClashBeatPacket(buf.readVarInt()));

    public static void handleServer(ClashBeatPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) Clashes.press(p, payload.at);
        });
    }

    @Override
    public Type<ClashBeatPacket> type() { return TYPE; }
}
