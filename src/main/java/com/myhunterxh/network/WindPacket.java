package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: un empujón de viento. Se suma en el cliente porque es quien mueve al jugador: mandar la velocidad
 * entera desde el servidor le cortaría la carrera en cada tick.
 */
public record WindPacket(float x, float z) implements CustomPacketPayload {

    public static final Type<WindPacket> TYPE = new Type<>(MyHunterXH.id("wind"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WindPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeFloat(p.x);
                buf.writeFloat(p.z);
            },
            buf -> new WindPacket(buf.readFloat(), buf.readFloat()));

    public static void handleClient(WindPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> context.player().addDeltaMovement(new Vec3(payload.x, 0, payload.z)));
    }

    @Override
    public Type<WindPacket> type() { return TYPE; }
}
