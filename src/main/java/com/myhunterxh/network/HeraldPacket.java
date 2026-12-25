package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.render.HeraldText;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> quien lo ve: ese jugador acaba de lanzar un Hatsu propio, y se llama así. */
public record HeraldPacket(int entityId, String name, int color) implements CustomPacketPayload {

    public static final Type<HeraldPacket> TYPE = new Type<>(MyHunterXH.id("herald"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HeraldPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeUtf(p.name, 128);
                buf.writeInt(p.color);
            },
            buf -> new HeraldPacket(buf.readVarInt(), buf.readUtf(128), buf.readInt()));

    public static void handleClient(HeraldPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> HeraldText.receive(payload));
    }

    @Override
    public Type<HeraldPacket> type() { return TYPE; }
}
