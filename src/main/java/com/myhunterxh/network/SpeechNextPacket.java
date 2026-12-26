package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.story.Speech;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: ya la he leído, que venga la siguiente. */
public record SpeechNextPacket() implements CustomPacketPayload {

    public static final Type<SpeechNextPacket> TYPE = new Type<>(MyHunterXH.id("speech_next"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpeechNextPacket> CODEC = StreamCodec.unit(new SpeechNextPacket());

    public static void handleServer(SpeechNextPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> { if (context.player() instanceof ServerPlayer p) Speech.hurry(p); });
    }

    @Override
    public Type<SpeechNextPacket> type() { return TYPE; }
}
