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

/** Servidor -> cliente: el cuaderno de caza entero. Va aparte del resto de datos porque solo cambia al sacar una pieza. */
public record HuntSyncPacket(CompoundTag data) implements CustomPacketPayload {

    public static final Type<HuntSyncPacket> TYPE = new Type<>(MyHunterXH.id("hunt_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HuntSyncPacket> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeNbt(p.data),
            buf -> {
                CompoundTag tag = buf.readNbt();
                return new HuntSyncPacket(tag == null ? new CompoundTag() : tag);
            });

    public static void send(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new HuntSyncPacket(NenCapabilityProvider.get(p).hunt().save()));
    }

    public static void handleClient(HuntSyncPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientNenData.applyHunt(payload.data));
    }

    @Override
    public Type<HuntSyncPacket> type() { return TYPE; }
}
