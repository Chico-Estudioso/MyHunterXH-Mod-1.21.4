package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre la GUI del Gacha de Nen (el cliente lee sus fichas del inventario). */
public record OpenGachaPacket() implements CustomPacketPayload {

    public static final Type<OpenGachaPacket> TYPE = new Type<>(MyHunterXH.id("open_gacha"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenGachaPacket> CODEC =
            StreamCodec.unit(new OpenGachaPacket());

    public static void handleClient(OpenGachaPacket payload, IPayloadContext context) {
        context.enqueueWork(com.myhunterxh.client.ClientScreenOpener::openGacha);
    }

    @Override
    public Type<OpenGachaPacket> type() { return TYPE; }
}
