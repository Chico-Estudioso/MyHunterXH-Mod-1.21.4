package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Servidor -> cliente: algo que solo se ve. El mundo en gris, la pantalla que ondula, el aire que se dobla o las siluetas de dónde va a
 * estar cada uno.
 *
 * @param from   quien lo hace
 * @param spots  a quién afecta y dónde se dibuja su silueta, si la hay
 */
public record FusionFxPacket(Kind kind, int from, int ticks, List<Spot> spots) implements CustomPacketPayload {

    public enum Kind { STILL, WAVE, LENS, GHOSTS, CLEAR }

    public record Spot(int entity, Vec3 at, float yaw) {}

    /** Siluetas como mucho. */
    private static final int MOST = 64;

    public static final Type<FusionFxPacket> TYPE = new Type<>(MyHunterXH.id("fusion_fx"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FusionFxPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.kind);
                buf.writeVarInt(p.from);
                buf.writeVarInt(p.ticks);
                int n = Math.min(MOST, p.spots.size());
                buf.writeVarInt(n);
                for (Spot s : p.spots.subList(0, n)) {
                    buf.writeVarInt(s.entity);
                    buf.writeVec3(s.at);
                    buf.writeFloat(s.yaw);
                }
            },
            buf -> {
                Kind kind = buf.readEnum(Kind.class);
                int from = buf.readVarInt(), ticks = buf.readVarInt(), n = Math.min(MOST, buf.readVarInt());
                List<Spot> spots = new ArrayList<>();
                for (int i = 0; i < n; i++) spots.add(new Spot(buf.readVarInt(), buf.readVec3(), buf.readFloat()));
                return new FusionFxPacket(kind, from, ticks, spots);
            });

    public static FusionFxPacket plain(Kind kind, Entity from, int ticks) { return new FusionFxPacket(kind, from.getId(), ticks, List.of()); }

    public static void handleClient(FusionFxPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> com.myhunterxh.client.fusion.ClientFusion.show(payload));
    }

    @Override
    public Type<FusionFxPacket> type() { return TYPE; }
}
