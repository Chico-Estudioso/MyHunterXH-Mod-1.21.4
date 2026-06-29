package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre la interfaz del Libro de cartas. */
public record OpenCardBookPacket() implements CustomPacketPayload {

    public static final Type<OpenCardBookPacket> TYPE =
            new Type<>(MyHunterXH.id("open_card_book"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenCardBookPacket> CODEC =
            StreamCodec.of((buf, p) -> {}, buf -> new OpenCardBookPacket());

    public static void handleClient(OpenCardBookPacket payload, IPayloadContext context) {
        context.enqueueWork(ClientScreenOpener::openCardBook);
    }

    @Override
    public Type<OpenCardBookPacket> type() {
        return TYPE;
    }
}
