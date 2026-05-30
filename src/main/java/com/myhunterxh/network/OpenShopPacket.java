package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre la pantalla de tienda con el catálogo indicado. */
public record OpenShopPacket(String vendorId) implements CustomPacketPayload {

    public static final Type<OpenShopPacket> TYPE = new Type<>(MyHunterXH.id("open_shop"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenShopPacket> CODEC =
        StreamCodec.of(
            (buf, p) -> buf.writeUtf(p.vendorId),
            buf -> new OpenShopPacket(buf.readUtf(64)));

    public static void handleClient(OpenShopPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.openShop(payload.vendorId()));
    }

    @Override
    public Type<OpenShopPacket> type() { return TYPE; }
}
