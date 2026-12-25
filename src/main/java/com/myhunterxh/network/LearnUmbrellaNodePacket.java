package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: aprende una rama de un paraguas. Lo que hace falta lo dice {@code mentor/Learning}. */
public record LearnUmbrellaNodePacket(String umbrellaId, String techniqueId) implements CustomPacketPayload {

    public static final Type<LearnUmbrellaNodePacket> TYPE = new Type<>(MyHunterXH.id("learn_umbrella_node"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LearnUmbrellaNodePacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeUtf(p.umbrellaId);
                        buf.writeUtf(p.techniqueId);
                    },
                    buf -> new LearnUmbrellaNodePacket(buf.readUtf(128), buf.readUtf(128)));

    public static void handleServer(LearnUmbrellaNodePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) com.myhunterxh.mentor.Learning.learn(p, payload.umbrellaId, payload.techniqueId);
        });
    }

    @Override
    public Type<LearnUmbrellaNodePacket> type() {
        return TYPE;
    }
}
