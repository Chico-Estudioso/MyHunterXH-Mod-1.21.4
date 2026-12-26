package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: la marca de caza de una presa. Solo se le manda a quien la pone.
 *
 * @param ticks lo que le falta para quedar marcada o, si ya lo está, lo que le dura; 0 la quita
 * @param done  ya está marcada; si no, se está mirando
 */
public record PreyMarkPacket(int entityId, int ticks, boolean done) implements CustomPacketPayload {

    public static final Type<PreyMarkPacket> TYPE = new Type<>(MyHunterXH.id("prey_mark"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PreyMarkPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeVarInt(p.ticks);
                buf.writeBoolean(p.done);
            },
            buf -> new PreyMarkPacket(buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));

    public static void handleClient(PreyMarkPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> com.myhunterxh.client.render.HuntMarks.receive(payload));
    }

    @Override
    public Type<PreyMarkPacket> type() { return TYPE; }
}
