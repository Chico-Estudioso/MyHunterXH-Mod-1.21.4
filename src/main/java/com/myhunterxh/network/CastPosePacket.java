package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.pose.CastPoses;
import com.myhunterxh.hatsu.CastFocus;
import com.myhunterxh.nen.NenType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> clientes que ven a {@code entityId}: qué está haciendo con el aura, para animar su cuerpo.
 *
 * @param ticks lo que tarda en llegar al máximo (carga y conjuro); en las demás fases no se usa
 */
public record CastPosePacket(int entityId, Phase phase, CastFocus focus, NenType nenType, int color, int ticks)
        implements CustomPacketPayload {

    public enum Phase {
        /** Junta energía hasta el máximo. */
        CHARGE,
        /** Mantiene un chorro sostenido. */
        CHANNEL,
        /** Suelta la técnica. */
        RELEASE,
        /** Se queda en nada. */
        STOP,
        /** Ko preparado: el puño lleva la energía encima hasta que pega. */
        ARM,
        DISARM
    }

    public static final Type<CastPosePacket> TYPE = new Type<>(MyHunterXH.id("cast_pose"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CastPosePacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeByte(p.phase.ordinal());
                buf.writeByte(p.focus.ordinal());
                buf.writeByte(p.nenType.ordinal());
                buf.writeInt(p.color);
                buf.writeVarInt(p.ticks);
            },
            buf -> new CastPosePacket(buf.readVarInt(),
                    Phase.values()[Math.floorMod(buf.readByte(), Phase.values().length)],
                    CastFocus.byOrdinal(buf.readByte()),
                    NenType.values()[Math.floorMod(buf.readByte(), NenType.values().length)],
                    buf.readInt(), buf.readVarInt()));

    public static void handleClient(CastPosePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> CastPoses.receive(payload));
    }

    @Override
    public Type<CastPosePacket> type() { return TYPE; }
}
