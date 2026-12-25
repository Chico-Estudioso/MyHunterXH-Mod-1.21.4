package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: lo que lleva hecho en el Sin Nombre, la grieta más cercana y cómo va la Fila.
 *
 * @param open la pantalla que hay que abrir («compass» o «favor»), o vacío
 */
public record NamelessSyncPacket(CompoundTag data, String open) implements CustomPacketPayload {

    public static final Type<NamelessSyncPacket> TYPE = new Type<>(MyHunterXH.id("nameless_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NamelessSyncPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeNbt(p.data);
                buf.writeUtf(p.open);
            },
            buf -> {
                CompoundTag tag = buf.readNbt();
                return new NamelessSyncPacket(tag == null ? new CompoundTag() : tag, buf.readUtf(16));
            });

    public static void handleClient(NamelessSyncPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ClientNenData.applyNameless(payload.data);
            com.myhunterxh.client.ClientScreenOpener.openNameless(payload.open);
        });
    }

    @Override
    public Type<NamelessSyncPacket> type() { return TYPE; }
}
