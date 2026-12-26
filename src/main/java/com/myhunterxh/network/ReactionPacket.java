package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.render.HeraldText;
import com.myhunterxh.hatsu.element.Reaction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> quien lo ve: sobre esa criatura acaban de combinarse dos elementos. */
public record ReactionPacket(int entityId, Reaction reaction) implements CustomPacketPayload {

    public static final Type<ReactionPacket> TYPE = new Type<>(MyHunterXH.id("reaction"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ReactionPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeEnum(p.reaction);
            },
            buf -> new ReactionPacket(buf.readVarInt(), buf.readEnum(Reaction.class)));

    public static void handleClient(ReactionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> HeraldText.receive(payload));
    }

    @Override
    public Type<ReactionPacket> type() { return TYPE; }
}
