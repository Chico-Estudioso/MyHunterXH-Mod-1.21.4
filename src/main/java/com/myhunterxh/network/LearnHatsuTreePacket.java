package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hatsu.HatsuTree;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: auto-entrenar una técnica desde el Árbol de Hatsu (sin mentor). */
public record LearnHatsuTreePacket(String techniqueId) implements CustomPacketPayload {

    public static final Type<LearnHatsuTreePacket> TYPE = new Type<>(MyHunterXH.id("learn_hatsu_tree"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LearnHatsuTreePacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeUtf(p.techniqueId),
                    buf -> new LearnHatsuTreePacket(buf.readUtf(128)));

    public static void handleServer(LearnHatsuTreePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) {
                HatsuTree.learn(sp, payload.techniqueId());
            }
        });
    }

    @Override
    public Type<LearnHatsuTreePacket> type() {
        return TYPE;
    }
}
