package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.QuickUse;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: enciende o apaga la Mau o el Shu al agacharse y hacer clic derecho. */
public record QuickUsePacket(QuickUse what, boolean off) implements CustomPacketPayload {

    public static final Type<QuickUsePacket> TYPE = new Type<>(MyHunterXH.id("quick_use"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QuickUsePacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.what);
                buf.writeBoolean(p.off);
            },
            buf -> new QuickUsePacket(buf.readEnum(QuickUse.class), buf.readBoolean()));

    public static void handleServer(QuickUsePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer p)) return;
            INenCapability cap = NenCapabilityProvider.get(p);
            payload.what.set(cap, payload.off);
            NenCapabilityProvider.sync(p);
            p.displayClientMessage(payload.what.told(payload.off), true);
        });
    }

    @Override
    public Type<QuickUsePacket> type() { return TYPE; }
}
