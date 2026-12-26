package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.InSight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/** Servidor -> cliente: a quiénes de alrededor no se les puede esconder nada, mientras el In está preparado. Vacío, a nadie. */
public record WatchersPacket(List<Integer> ids) implements CustomPacketPayload {

    private static final int MOST = 64;

    public static final Type<WatchersPacket> TYPE = new Type<>(MyHunterXH.id("watchers"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WatchersPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                int n = Math.min(MOST, p.ids.size());
                buf.writeVarInt(n);
                for (int id : p.ids.subList(0, n)) buf.writeVarInt(id);
            },
            buf -> {
                int n = Math.min(MOST, buf.readVarInt());
                List<Integer> ids = new ArrayList<>(n);
                for (int i = 0; i < n; i++) ids.add(buf.readVarInt());
                return new WatchersPacket(ids);
            });

    public static void handleClient(WatchersPacket payload, IPayloadContext context) { context.enqueueWork(() -> InSight.watchers(payload.ids)); }

    @Override
    public Type<WatchersPacket> type() { return TYPE; }
}
