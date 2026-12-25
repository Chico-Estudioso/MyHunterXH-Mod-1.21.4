package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente, dos veces por segundo mientras se está en un distrito.
 *
 * @param realm    el distrito, por su orden en {@code Realm}
 * @param pressure presión acumulada, de 0 a 1
 * @param seal     lo que lleva encendido del sello que tiene al lado, de 0 a 1, o -1 si no hay ninguno
 * @param held     tiene puesta la técnica que aguanta
 * @param calm     aquí no hay presión: un faro, el campamento o un distrito liberado
 */
public record PressurePacket(int realm, float pressure, float seal, boolean held, boolean calm) implements CustomPacketPayload {

    public static final Type<PressurePacket> TYPE = new Type<>(MyHunterXH.id("pressure"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PressurePacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.realm);
                buf.writeFloat(p.pressure);
                buf.writeFloat(p.seal);
                buf.writeBoolean(p.held);
                buf.writeBoolean(p.calm);
            },
            buf -> new PressurePacket(buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readBoolean(), buf.readBoolean()));

    public static void handleClient(PressurePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientNenData.applyPressure(payload));
    }

    @Override
    public Type<PressurePacket> type() { return TYPE; }
}
