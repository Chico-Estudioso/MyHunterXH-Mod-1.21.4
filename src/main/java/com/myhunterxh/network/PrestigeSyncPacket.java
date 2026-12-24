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

/** Servidor -> cliente: el Equipo del Cazador, con lo que hay en el zurrón. Va aparte porque cambia poco. */
public record PrestigeSyncPacket(CompoundTag data) implements CustomPacketPayload {

    public static final Type<PrestigeSyncPacket> TYPE = new Type<>(MyHunterXH.id("prestige_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PrestigeSyncPacket> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeNbt(p.data),
            buf -> {
                CompoundTag tag = buf.readNbt();
                return new PrestigeSyncPacket(tag == null ? new CompoundTag() : tag);
            });

    public static void send(ServerPlayer p) {
        var state = NenCapabilityProvider.get(p).prestige();
        state.takeDirty();
        PacketDistributor.sendToPlayer(p, new PrestigeSyncPacket(state.view(p.registryAccess())));
    }

    public static void handleClient(PrestigeSyncPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientNenData.applyPrestige(payload.data));
    }

    @Override
    public Type<PrestigeSyncPacket> type() { return TYPE; }
}
