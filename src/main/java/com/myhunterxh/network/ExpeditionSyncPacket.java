package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: lo que lleva hecho de la expedición, con el mapa descubierto. Va aparte porque cambia poco. */
public record ExpeditionSyncPacket(CompoundTag data) implements CustomPacketPayload {

    public static final Type<ExpeditionSyncPacket> TYPE = new Type<>(MyHunterXH.id("expedition_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ExpeditionSyncPacket> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeNbt(p.data),
            buf -> {
                CompoundTag tag = buf.readNbt();
                return new ExpeditionSyncPacket(tag == null ? new CompoundTag() : tag);
            });

    public static void send(ServerPlayer p) {
        var state = NenCapabilityProvider.get(p).expedition();
        state.takeDirty();
        PacketDistributor.sendToPlayer(p, new ExpeditionSyncPacket(state.view()));
    }

    public static void handleClient(ExpeditionSyncPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientNenData.applyExpedition(payload.data));
    }

    @Override
    public Type<ExpeditionSyncPacket> type() { return TYPE; }
}
