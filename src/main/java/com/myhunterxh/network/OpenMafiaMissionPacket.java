package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre la pantalla de trabajos del Jefe Mafioso. */
public record OpenMafiaMissionPacket() implements CustomPacketPayload {

    public static final Type<OpenMafiaMissionPacket> TYPE =
            new Type<>(MyHunterXH.id("open_mafia_mission"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenMafiaMissionPacket> CODEC =
            StreamCodec.of((buf, p) -> {}, buf -> new OpenMafiaMissionPacket());

    public static void handleClient(OpenMafiaMissionPacket payload, IPayloadContext context) {
        context.enqueueWork(ClientScreenOpener::openMafiaMission);
    }

    @Override
    public Type<OpenMafiaMissionPacket> type() {
        return TYPE;
    }
}
