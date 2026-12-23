package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.story.StoryChoices;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: opción elegida en una pregunta de la historia ({@link StoryChoices#CLOSED} = cerrada). */
public record StoryAnswerPacket(int ticket, int index) implements CustomPacketPayload {

    public static final Type<StoryAnswerPacket> TYPE = new Type<>(MyHunterXH.id("story_answer"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StoryAnswerPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.ticket);
                buf.writeInt(p.index);
            },
            buf -> new StoryAnswerPacket(buf.readVarInt(), buf.readInt()));

    public static void handleServer(StoryAnswerPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) StoryChoices.answer(sp, payload.ticket, payload.index);
        });
    }

    @Override
    public Type<StoryAnswerPacket> type() { return TYPE; }
}
