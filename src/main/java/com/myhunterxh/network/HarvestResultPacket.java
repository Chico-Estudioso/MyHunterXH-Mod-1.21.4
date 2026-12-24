package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: cómo ha salido una parte.
 *
 * @param result  la letra, o {@code CarcassEntity.LOST}
 * @param jenny   lo que había en la bolsa, si era una
 * @param better  es lo mejor que ha sacado de esa parte
 * @param studied con esto completa el estudio de la especie
 */
public record HarvestResultPacket(int part, int score, int result, int jenny, boolean better, boolean studied) implements CustomPacketPayload {

    public static final Type<HarvestResultPacket> TYPE = new Type<>(MyHunterXH.id("harvest_result"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HarvestResultPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.part);
                buf.writeVarInt(p.score);
                buf.writeInt(p.result);
                buf.writeVarInt(p.jenny);
                buf.writeBoolean(p.better);
                buf.writeBoolean(p.studied);
            },
            buf -> new HarvestResultPacket(buf.readVarInt(), buf.readVarInt(), buf.readInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean()));

    public static void handleClient(HarvestResultPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.harvestResult(payload));
    }

    @Override
    public Type<HarvestResultPacket> type() { return TYPE; }
}
