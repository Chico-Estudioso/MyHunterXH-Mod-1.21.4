package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: una técnica de dos toques ha quedado preparada ({@code ticks} para el segundo toque)
 * o se ha soltado ({@code ticks} = 0). Solo alimenta el aviso del HUD; el servidor es quien decide.
 */
public record HatsuArmedPacket(String techniqueId, int ticks) implements CustomPacketPayload {

    public static final Type<HatsuArmedPacket> TYPE = new Type<>(MyHunterXH.id("hatsu_armed"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HatsuArmedPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUtf(p.techniqueId, 64);
                buf.writeVarInt(p.ticks);
            },
            buf -> new HatsuArmedPacket(buf.readUtf(64), buf.readVarInt()));

    public static void handleClient(HatsuArmedPacket payload, IPayloadContext context) {
        context.enqueueWork(() ->
                com.myhunterxh.client.NenCombatBar.setArmed(payload.techniqueId, payload.ticks));
    }

    @Override
    public Type<HatsuArmedPacket> type() { return TYPE; }
}
