package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.fusion.Fusions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: fundido, ha pulsado o soltado algo ({@link Fusions}). A quién da y cuánto lo decide el servidor. */
public record FusionActionPacket(int what, boolean down) implements CustomPacketPayload {

    public static final Type<FusionActionPacket> TYPE = new Type<>(MyHunterXH.id("fusion_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FusionActionPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeByte(p.what);
                buf.writeBoolean(p.down);
            },
            buf -> new FusionActionPacket(buf.readByte(), buf.readBoolean()));

    public static void handleServer(FusionActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) Fusions.handle(p, payload.what, payload.down);
        });
    }

    @Override
    public Type<FusionActionPacket> type() { return TYPE; }
}
