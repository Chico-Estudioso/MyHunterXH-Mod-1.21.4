package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hunt.Harvest;
import com.myhunterxh.hunt.game.Recording;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: ha jugado el minijuego de una parte. Manda la partida, no la nota: la nota la pone el servidor. */
public record HarvestPartPacket(int entityId, int part, int[] samples) implements CustomPacketPayload {

    public static final Type<HarvestPartPacket> TYPE = new Type<>(MyHunterXH.id("harvest_part"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HarvestPartPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeVarInt(p.part);
                buf.writeVarInt(p.samples.length);
                for (int s : p.samples) buf.writeMedium(s);
            },
            buf -> {
                int id = buf.readVarInt(), part = buf.readVarInt(), size = buf.readVarInt();
                if (size < 0 || size > Recording.MAX) throw new DecoderException("Partida demasiado larga: " + size);
                int[] samples = new int[size];
                for (int i = 0; i < size; i++) samples[i] = buf.readUnsignedMedium();
                return new HarvestPartPacket(id, part, samples);
            });

    public static void handleServer(HarvestPartPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) Harvest.take(p, payload.entityId, payload.part, payload.samples);
        });
    }

    @Override
    public Type<HarvestPartPacket> type() { return TYPE; }
}
