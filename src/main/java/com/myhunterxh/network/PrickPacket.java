package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.InSight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: alguien te está escondiendo algo, y viene de ahí. */
public record PrickPacket(double x, double z) implements CustomPacketPayload {

    public static final Type<PrickPacket> TYPE = new Type<>(MyHunterXH.id("prick"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PrickPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeDouble(p.x);
                buf.writeDouble(p.z);
            },
            buf -> new PrickPacket(buf.readDouble(), buf.readDouble()));

    public static void handleClient(PrickPacket payload, IPayloadContext context) { context.enqueueWork(() -> InSight.prick(payload.x, payload.z)); }

    @Override
    public Type<PrickPacket> type() { return TYPE; }
}
