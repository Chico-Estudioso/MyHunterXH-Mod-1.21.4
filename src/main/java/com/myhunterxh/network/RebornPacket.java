package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: el jugador acaba de renacer. Lleva lo que tenía, para verlo irse. Con {@code hexagon} vacío va
 * directo a elegir la habilidad nata (quien lo dejó para más tarde). {@code rebirths}: cuántas veces van, con esta.
 */
public record RebornPacket(int[] hexagon, int level, int hatsus, int jenny, String kept, int rebirths) implements CustomPacketPayload {

    public static final RebornPacket CHOOSE = new RebornPacket(new int[0], 0, 0, 0, "", 0);

    public static final Type<RebornPacket> TYPE = new Type<>(MyHunterXH.id("reborn"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RebornPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarIntArray(p.hexagon);
                buf.writeVarInt(p.level);
                buf.writeVarInt(p.hatsus);
                buf.writeVarInt(p.jenny);
                buf.writeUtf(p.kept);
                buf.writeVarInt(p.rebirths);
            },
            buf -> new RebornPacket(buf.readVarIntArray(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(),
                    buf.readVarInt()));

    public static void handleClient(RebornPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.openReborn(payload));
    }

    @Override
    public Type<RebornPacket> type() { return TYPE; }
}
