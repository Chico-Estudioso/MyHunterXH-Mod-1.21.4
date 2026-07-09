package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: resultado de una tirada del Gacha (id del Mau conseguido, o "" si nada). */
public record GachaResultPacket(String mauId) implements CustomPacketPayload {

    public static final Type<GachaResultPacket> TYPE = new Type<>(MyHunterXH.id("gacha_result"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GachaResultPacket> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeUtf(p.mauId, 64),
            buf -> new GachaResultPacket(buf.readUtf(64)));

    public static void handleClient(GachaResultPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> com.myhunterxh.client.screen.GachaScreen.setLastResult(payload.mauId));
    }

    @Override
    public Type<GachaResultPacket> type() { return TYPE; }
}
