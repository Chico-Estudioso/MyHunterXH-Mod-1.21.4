package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.shop.ShopCatalog;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: vender una unidad de un artículo de la tienda a cambio de Jenny. */
public record SellItemPacket(String vendorId, int slot) implements CustomPacketPayload {

    public static final Type<SellItemPacket> TYPE = new Type<>(MyHunterXH.id("sell_item"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SellItemPacket> CODEC =
        StreamCodec.of(
            (buf, p) -> { buf.writeUtf(p.vendorId); buf.writeInt(p.slot); },
            buf -> new SellItemPacket(buf.readUtf(64), buf.readInt()));

    public static void handleServer(SellItemPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) {
                ShopCatalog.handleSell(sp, payload.vendorId(), payload.slot());
            }
        });
    }

    @Override
    public Type<SellItemPacket> type() { return TYPE; }
}
