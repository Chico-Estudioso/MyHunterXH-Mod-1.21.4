package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre la pantalla del Ordenador de Cazador (contratos). */
public record OpenHunterComputerPacket() implements CustomPacketPayload {

    public static final Type<OpenHunterComputerPacket> TYPE =
            new Type<>(MyHunterXH.id("open_hunter_computer"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenHunterComputerPacket> CODEC =
            StreamCodec.of((buf, p) -> {}, buf -> new OpenHunterComputerPacket());

    public static void handleClient(OpenHunterComputerPacket payload, IPayloadContext context) {
        context.enqueueWork(ClientScreenOpener::openHunterComputer);
    }

    @Override
    public Type<OpenHunterComputerPacket> type() { return TYPE; }
}
