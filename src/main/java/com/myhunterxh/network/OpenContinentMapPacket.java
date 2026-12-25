package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre el mapa del Continente. {@code here} es el faro encendido junto al que está, o "": desde ahí se viaja. */
public record OpenContinentMapPacket(String here) implements CustomPacketPayload {

    public static final Type<OpenContinentMapPacket> TYPE = new Type<>(MyHunterXH.id("open_continent_map"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenContinentMapPacket> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeUtf(p.here, 48),
            buf -> new OpenContinentMapPacket(buf.readUtf(48)));

    public static void handleClient(OpenContinentMapPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.openContinentMap(payload));
    }

    @Override
    public Type<OpenContinentMapPacket> type() { return TYPE; }
}
