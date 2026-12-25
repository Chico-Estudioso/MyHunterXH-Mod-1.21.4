package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre la pantalla de un instructor. Todo lo demás lo sabe ya el cliente. */
public record OpenTrainingPacket(int mentorId) implements CustomPacketPayload {

    public static final Type<OpenTrainingPacket> TYPE = new Type<>(MyHunterXH.id("open_training"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenTrainingPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeVarInt(p.mentorId);
                    },
                    buf -> new OpenTrainingPacket(buf.readVarInt()));

    public static void handleClient(OpenTrainingPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.openTraining(payload.mentorId));
    }

    @Override
    public Type<OpenTrainingPacket> type() {
        return TYPE;
    }
}
