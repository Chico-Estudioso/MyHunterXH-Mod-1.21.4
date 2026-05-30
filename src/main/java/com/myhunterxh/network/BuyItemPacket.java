package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.shop.ShopCatalog;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: comprar un item de la tienda. */
public record BuyItemPacket(String vendorId, int slot) implements CustomPacketPayload {

    public static final Type<BuyItemPacket> TYPE = new Type<>(MyHunterXH.id("buy_item"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BuyItemPacket> CODEC =
        StreamCodec.of(
            (buf, p) -> { buf.writeUtf(p.vendorId); buf.writeInt(p.slot); },
            buf -> new BuyItemPacket(buf.readUtf(64), buf.readInt()));

    public static void handleServer(BuyItemPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) {
                ShopCatalog.handleBuy(sp, payload.vendorId(), payload.slot());
            }
        });
    }

    @Override
    public Type<BuyItemPacket> type() { return TYPE; }
}
