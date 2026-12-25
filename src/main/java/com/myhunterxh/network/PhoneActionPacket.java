package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.phone.PhoneLogic;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: acción del Teléfono de Cazador. {@code action}:
 * "call:gon", "visit:killua", "gps:village|home|post|mafia|special", "coliseum:gps|go|back|fight".
 */
public record PhoneActionPacket(String action) implements CustomPacketPayload {

    public static final Type<PhoneActionPacket> TYPE =
            new Type<>(MyHunterXH.id("phone_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PhoneActionPacket> CODEC =
            StreamCodec.of((buf, p) -> buf.writeUtf(p.action), buf -> new PhoneActionPacket(buf.readUtf(64)));

    public static void handleServer(PhoneActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) {
                PhoneLogic.handle(sp, payload.action);
            }
        });
    }

    @Override
    public Type<PhoneActionPacket> type() { return TYPE; }
}
