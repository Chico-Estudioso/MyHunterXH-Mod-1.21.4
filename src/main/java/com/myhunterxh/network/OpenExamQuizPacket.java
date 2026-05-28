package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/**
 * Paquete servidor -> cliente: abre la pantalla del test de conocimiento con el
 * conjunto de preguntas (por indice del banco) que el servidor ha seleccionado.
 */
public record OpenExamQuizPacket(List<Integer> questionIds) implements CustomPacketPayload {

    public static final Type<OpenExamQuizPacket> TYPE =
            new Type<>(MyHunterXH.id("open_exam_quiz"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenExamQuizPacket> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT.apply(ByteBufCodecs.list()), OpenExamQuizPacket::questionIds,
                    OpenExamQuizPacket::new);

    public static void handleClient(OpenExamQuizPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.openQuiz(payload.questionIds()));
    }

    @Override
    public Type<OpenExamQuizPacket> type() {
        return TYPE;
    }
}
