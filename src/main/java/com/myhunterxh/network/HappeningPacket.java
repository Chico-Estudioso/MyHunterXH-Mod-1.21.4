package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: el suceso que tiene apuntado quien lo recibe.
 *
 * @param kind    cuál; vacío si no hay ninguno
 * @param seconds lo que le queda
 * @param settled ya ha acabado bien y se queda un rato (la caravana salvada)
 */
public record HappeningPacket(String kind, BlockPos at, int seconds, boolean settled) implements CustomPacketPayload {

    public static final HappeningPacket NONE = new HappeningPacket("", BlockPos.ZERO, 0, false);

    public static final Type<HappeningPacket> TYPE = new Type<>(MyHunterXH.id("happening"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HappeningPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUtf(p.kind);
                buf.writeBlockPos(p.at);
                buf.writeVarInt(p.seconds);
                buf.writeBoolean(p.settled);
            },
            buf -> new HappeningPacket(buf.readUtf(), buf.readBlockPos(), buf.readVarInt(), buf.readBoolean()));

    public static void handleClient(HappeningPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> com.myhunterxh.client.happening.ClientHappening.receive(payload));
    }

    @Override
    public Type<HappeningPacket> type() { return TYPE; }
}
