package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre la ofrenda al Primero. */
public record OpenOfferingPacket() implements CustomPacketPayload {

    public static final Type<OpenOfferingPacket> TYPE =
            new Type<>(MyHunterXH.id("open_offering"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenOfferingPacket> CODEC =
            StreamCodec.of((buf, p) -> {}, buf -> new OpenOfferingPacket());

    public static void handleClient(OpenOfferingPacket payload, IPayloadContext context) {
        context.enqueueWork(ClientScreenOpener::openOffering);
    }

    @Override
    public Type<OpenOfferingPacket> type() {
        return TYPE;
    }
}
