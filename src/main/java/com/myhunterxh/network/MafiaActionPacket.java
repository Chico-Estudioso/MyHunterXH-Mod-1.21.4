package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.mission.MafiaMissions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: acción del jugador en la pantalla de trabajos de la mafia. */
public record MafiaActionPacket(String action) implements CustomPacketPayload {

    public static final Type<MafiaActionPacket> TYPE =
            new Type<>(MyHunterXH.id("mafia_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MafiaActionPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeUtf(p.action),
                    buf -> new MafiaActionPacket(buf.readUtf(32)));

    public static void handleServer(MafiaActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) {
                MafiaMissions.handleAction(sp, payload.action());
            }
        });
    }

    @Override
    public Type<MafiaActionPacket> type() {
        return TYPE;
    }
}
