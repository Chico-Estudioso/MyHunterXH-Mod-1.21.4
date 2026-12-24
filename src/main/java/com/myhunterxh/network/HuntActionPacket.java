package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hunt.Harvest;
import com.myhunterxh.hunt.HuntForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: ponerse o quitarse un instinto, o forjar una pieza de equipo o templarla (el hueco). El servidor comprueba que se pueda. */
public record HuntActionPacket(Kind kind, String id) implements CustomPacketPayload {

    public enum Kind { INSTINCT, FORGE, TEMPER }

    public static final Type<HuntActionPacket> TYPE = new Type<>(MyHunterXH.id("hunt_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HuntActionPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.kind);
                buf.writeUtf(p.id, 64);
            },
            buf -> new HuntActionPacket(buf.readEnum(Kind.class), buf.readUtf(64)));

    public static void handleServer(HuntActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer p)) return;
            switch (payload.kind) {
                case INSTINCT -> Harvest.toggleInstinct(p, payload.id);
                case FORGE -> HuntForge.make(p, payload.id);
                case TEMPER -> {
                    try {
                        HuntForge.temper(p, Integer.parseInt(payload.id));
                    } catch (NumberFormatException e) {
                        // un hueco que no es un número: no hay nada que templar
                    }
                }
            }
        });
    }

    @Override
    public Type<HuntActionPacket> type() { return TYPE; }
}
