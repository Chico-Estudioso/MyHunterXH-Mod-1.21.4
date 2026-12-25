package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre el mostrador del Coliseo. */
public record OpenColiseumPacket() implements CustomPacketPayload {

    public static final Type<OpenColiseumPacket> TYPE = new Type<>(MyHunterXH.id("open_coliseum"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenColiseumPacket> CODEC = StreamCodec.of((buf, p) -> {}, buf -> new OpenColiseumPacket());

    public static void handleClient(OpenColiseumPacket payload, IPayloadContext context) { context.enqueueWork(ClientScreenOpener::openColiseum); }

    @Override
    public Type<OpenColiseumPacket> type() { return TYPE; }
}
