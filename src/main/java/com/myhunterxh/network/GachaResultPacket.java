package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.gacha.GachaPrize;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: lo que ha salido en una tirada del Gacha. */
public record GachaResultPacket(GachaPrize.Won won) implements CustomPacketPayload {

    public static final Type<GachaResultPacket> TYPE = new Type<>(MyHunterXH.id("gacha_result"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GachaResultPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, p.won.label());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, p.won.icon());
                buf.writeInt(p.won.color());
            },
            buf -> new GachaResultPacket(new GachaPrize.Won(ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readInt())));

    public static void handleClient(GachaResultPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> com.myhunterxh.client.screen.GachaScreen.reveal(payload.won));
    }

    @Override
    public Type<GachaResultPacket> type() { return TYPE; }
}
