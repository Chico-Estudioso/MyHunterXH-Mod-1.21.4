package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: resultado de una tirada del Gacha (etiqueta ya formateada del premio, o ""). */
public record GachaResultPacket(String label) implements CustomPacketPayload {

    public static final Type<GachaResultPacket> TYPE = new Type<>(MyHunterXH.id("gacha_result"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GachaResultPacket> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeUtf(p.label, 128),
            buf -> new GachaResultPacket(buf.readUtf(128)));

    public static void handleClient(GachaResultPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> com.myhunterxh.client.screen.GachaScreen.setLastResult(payload.label));
    }

    @Override
    public Type<GachaResultPacket> type() { return TYPE; }
}
