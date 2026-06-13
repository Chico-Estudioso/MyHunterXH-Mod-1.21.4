package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.story.IntroSequence;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: elección al final de la creación de personaje (Fase 10.1).
 * {@code follow=true} → reproduce la cinemática de introducción; {@code false} → empieza libre.
 * En ambos casos la experiencia de juego es la misma (la historia es opcional).
 */
public record StoryChoicePacket(boolean follow) implements CustomPacketPayload {

    public static final Type<StoryChoicePacket> TYPE =
            new Type<>(MyHunterXH.id("story_choice"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StoryChoicePacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeBoolean(p.follow),
                    buf -> new StoryChoicePacket(buf.readBoolean()));

    public static void handleServer(StoryChoicePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp && payload.follow()) {
                IntroSequence.begin(sp);
            }
        });
    }

    @Override
    public Type<StoryChoicePacket> type() {
        return TYPE;
    }
}
