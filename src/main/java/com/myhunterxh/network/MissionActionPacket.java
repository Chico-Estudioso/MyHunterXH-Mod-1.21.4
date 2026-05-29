package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.mission.Missions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: acción del jugador en el tablón de misiones. */
public record MissionActionPacket(String action) implements CustomPacketPayload {

    public static final Type<MissionActionPacket> TYPE =
            new Type<>(MyHunterXH.id("mission_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MissionActionPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeUtf(p.action),
                    buf -> new MissionActionPacket(buf.readUtf(32)));

    public static void handleServer(MissionActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) {
                Missions.handleAction(sp, payload.action());
            }
        });
    }

    @Override
    public Type<MissionActionPacket> type() {
        return TYPE;
    }
}
