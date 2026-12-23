package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: abre el mapa de la isla. Las máscaras llevan un bit por zona, en el orden de {@code IslandZone}.
 *
 * @param open       zonas abiertas
 * @param doneToday  zonas cuyo entrenamiento ya se ha cobrado hoy
 * @param grades     mejor resultado de cada zona, dos bits por zona
 * @param here       lugar en el que está el jugador, o ""
 * @param travelCost Jenny por viajar
 */
public record OpenIslandMapPacket(int open, int doneToday, int grades, String here, int travelCost)
        implements CustomPacketPayload {

    public static final Type<OpenIslandMapPacket> TYPE = new Type<>(MyHunterXH.id("open_island_map"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenIslandMapPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.open);
                buf.writeVarInt(p.doneToday);
                buf.writeVarInt(p.grades);
                buf.writeUtf(p.here, 32);
                buf.writeVarInt(p.travelCost);
            },
            buf -> new OpenIslandMapPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(32),
                    buf.readVarInt()));

    public static void handleClient(OpenIslandMapPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.openIslandMap(payload));
    }

    @Override
    public Type<OpenIslandMapPacket> type() { return TYPE; }
}
