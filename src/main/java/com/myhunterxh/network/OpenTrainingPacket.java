package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre el menu de entrenamiento del mentor indicado, indicando si su
 *  Hatsu-paraguas ya esta desbloqueado (para elegir el flujo de la GUI). */
public record OpenTrainingPacket(int mentorId, boolean umbrellaUnlocked) implements CustomPacketPayload {

    public static final Type<OpenTrainingPacket> TYPE = new Type<>(MyHunterXH.id("open_training"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenTrainingPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeVarInt(p.mentorId);
                        buf.writeBoolean(p.umbrellaUnlocked);
                    },
                    buf -> new OpenTrainingPacket(buf.readVarInt(), buf.readBoolean()));

    public static void handleClient(OpenTrainingPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.openTraining(payload.mentorId, payload.umbrellaUnlocked));
    }

    @Override
    public Type<OpenTrainingPacket> type() {
        return TYPE;
    }
}
