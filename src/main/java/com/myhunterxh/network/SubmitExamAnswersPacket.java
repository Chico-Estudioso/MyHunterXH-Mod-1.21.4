package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.exam.HunterExam;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/**
 * Paquete cliente -> servidor: envia las respuestas del test (en el mismo orden que
 * los ids enviados por el servidor). El servidor valida contra el banco de preguntas;
 * el cliente nunca decide si se aprueba.
 */
public record SubmitExamAnswersPacket(List<Integer> answers) implements CustomPacketPayload {

    public static final Type<SubmitExamAnswersPacket> TYPE =
            new Type<>(MyHunterXH.id("submit_exam_answers"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SubmitExamAnswersPacket> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT.apply(ByteBufCodecs.list()), SubmitExamAnswersPacket::answers,
                    SubmitExamAnswersPacket::new);

    public static void handleServer(SubmitExamAnswersPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                HunterExam.get().receiveAnswers(player, payload.answers());
            }
        });
    }

    @Override
    public Type<SubmitExamAnswersPacket> type() {
        return TYPE;
    }
}
