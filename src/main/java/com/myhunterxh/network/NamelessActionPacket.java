package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nameless.NamelessTrip;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: lo que se pulsa en la Brújula sin Norte: «enter», «leave», «anchor:<id>», «row:<modo>», «favor:<id>», «buy:<id>»… */
public record NamelessActionPacket(String action) implements CustomPacketPayload {

    public static final Type<NamelessActionPacket> TYPE = new Type<>(MyHunterXH.id("nameless_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NamelessActionPacket> CODEC =
            StreamCodec.of((buf, p) -> buf.writeUtf(p.action), buf -> new NamelessActionPacket(buf.readUtf(64)));

    public static void handleServer(NamelessActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) NamelessTrip.handle(p, payload.action);
        });
    }

    @Override
    public Type<NamelessActionPacket> type() { return TYPE; }
}
