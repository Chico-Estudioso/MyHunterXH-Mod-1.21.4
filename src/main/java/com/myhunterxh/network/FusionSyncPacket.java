package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: con qué bestia se funde, su armonía y, si está fundido, cómo va la barra.
 *
 * @param live vacío si no está fundido
 */
public record FusionSyncPacket(CompoundTag state, CompoundTag live) implements CustomPacketPayload {

    public static final Type<FusionSyncPacket> TYPE = new Type<>(MyHunterXH.id("fusion_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FusionSyncPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeNbt(p.state);
                buf.writeNbt(p.live);
            },
            buf -> new FusionSyncPacket(tag(buf), tag(buf)));

    private static CompoundTag tag(RegistryFriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return tag == null ? new CompoundTag() : tag;
    }

    public static void handleClient(FusionSyncPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> com.myhunterxh.client.fusion.ClientFusion.apply(payload.state, payload.live));
    }

    @Override
    public Type<FusionSyncPacket> type() { return TYPE; }
}
