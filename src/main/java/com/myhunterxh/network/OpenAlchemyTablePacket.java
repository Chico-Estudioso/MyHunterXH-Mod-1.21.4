package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre la pantalla de la Mesa de Alquimia (Ciencia Quimera). */
public record OpenAlchemyTablePacket() implements CustomPacketPayload {

    public static final Type<OpenAlchemyTablePacket> TYPE =
            new Type<>(MyHunterXH.id("open_alchemy_table"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenAlchemyTablePacket> CODEC =
            StreamCodec.of((buf, p) -> {}, buf -> new OpenAlchemyTablePacket());

    public static void handleClient(OpenAlchemyTablePacket payload, IPayloadContext context) {
        context.enqueueWork(ClientScreenOpener::openAlchemyTable);
    }

    @Override
    public Type<OpenAlchemyTablePacket> type() {
        return TYPE;
    }
}
