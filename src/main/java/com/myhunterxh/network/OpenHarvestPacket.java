package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import com.myhunterxh.hunt.Wound;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: abre el despiece de una presa.
 *
 * @param wounds  vida que se le quitó de cada forma, en el orden de {@link Wound}
 * @param results cómo ha salido ya cada parte (ver {@code CarcassEntity})
 * @param steady  lo que ayuda el cuchillo
 * @param games   false si los minijuegos están apagados
 * @param spoil   lo que quita de nota una herida mala
 */
public record OpenHarvestPacket(int entityId, String prey, int level, float[] wounds, boolean unseen, int[] results, long seed,
                                double steady, ItemStack tool, int seconds, boolean games, double spoil) implements CustomPacketPayload {

    public static final Type<OpenHarvestPacket> TYPE = new Type<>(MyHunterXH.id("open_harvest"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenHarvestPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeUtf(p.prey);
                buf.writeVarInt(p.level);
                for (int i = 0; i < Wound.COUNT; i++) buf.writeFloat(p.wounds[i]);
                buf.writeBoolean(p.unseen);
                buf.writeVarIntArray(p.results);
                buf.writeLong(p.seed);
                buf.writeDouble(p.steady);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, p.tool);
                buf.writeVarInt(p.seconds);
                buf.writeBoolean(p.games);
                buf.writeDouble(p.spoil);
            },
            buf -> {
                int id = buf.readVarInt();
                String prey = buf.readUtf();
                int level = buf.readVarInt();
                float[] wounds = new float[Wound.COUNT];
                for (int i = 0; i < wounds.length; i++) wounds[i] = buf.readFloat();
                return new OpenHarvestPacket(id, prey, level, wounds, buf.readBoolean(), buf.readVarIntArray(32), buf.readLong(),
                        buf.readDouble(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readBoolean(), buf.readDouble());
            });

    public static void handleClient(OpenHarvestPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.openHarvest(payload));
    }

    @Override
    public Type<OpenHarvestPacket> type() { return TYPE; }
}
