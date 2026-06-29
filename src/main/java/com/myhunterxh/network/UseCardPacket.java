package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.card.CardUse;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: usar una carta de la colección (desde el Libro). */
public record UseCardPacket(String cardId) implements CustomPacketPayload {

    public static final Type<UseCardPacket> TYPE =
            new Type<>(MyHunterXH.id("use_card"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UseCardPacket> CODEC =
            StreamCodec.of((buf, p) -> buf.writeUtf(p.cardId), buf -> new UseCardPacket(buf.readUtf()));

    public static void handleServer(UseCardPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                CardUse.use(player, payload.cardId());
            }
        });
    }

    @Override
    public Type<UseCardPacket> type() {
        return TYPE;
    }
}
