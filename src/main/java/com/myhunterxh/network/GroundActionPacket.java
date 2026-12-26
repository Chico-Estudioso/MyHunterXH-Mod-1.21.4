package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.squad.SquadEvents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: lo que le contestas a quien guarda un sitio grande. */
public record GroundActionPacket(int npc, String action) implements CustomPacketPayload {

    public static final Type<GroundActionPacket> TYPE = new Type<>(MyHunterXH.id("ground_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GroundActionPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.npc);
                buf.writeUtf(p.action);
            },
            buf -> new GroundActionPacket(buf.readVarInt(), buf.readUtf(32)));

    public static void handleServer(GroundActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> { if (context.player() instanceof ServerPlayer p) SquadEvents.answer(p, payload.npc(), payload.action()); });
    }

    @Override
    public Type<GroundActionPacket> type() { return TYPE; }
}
