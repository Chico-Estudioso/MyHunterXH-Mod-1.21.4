package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: lo que ve el Ojo rastreador. {@code near} es la presa sin estudiar más cercana y {@code foe} la que se está
 * cazando, con la letra que daría hoy cada parte ({@code grades}, -1 si se perdería). Vacío: no hay.
 */
public record TrackerPacket(String near, double x, double y, double z, String foe, int[] grades) implements CustomPacketPayload {

    public static final TrackerPacket NOTHING = new TrackerPacket("", 0, 0, 0, "", new int[0]);

    public static final Type<TrackerPacket> TYPE = new Type<>(MyHunterXH.id("tracker"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TrackerPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUtf(p.near);
                buf.writeDouble(p.x);
                buf.writeDouble(p.y);
                buf.writeDouble(p.z);
                buf.writeUtf(p.foe);
                buf.writeVarIntArray(p.grades);
            },
            buf -> new TrackerPacket(buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readUtf(), buf.readVarIntArray()));

    public static void handleClient(TrackerPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientNenData.track(payload));
    }

    @Override
    public Type<TrackerPacket> type() { return TYPE; }
}
