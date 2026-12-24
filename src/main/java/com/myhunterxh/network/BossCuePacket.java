package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.fight.CueArea;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: pinta en el suelo dónde va a caer un golpe y cuánto falta. Con {@code area} nula se borra todo.
 *
 * @param steady true si es una zona que se queda haciendo daño, en vez de un golpe que cae al llenarse
 */
public record BossCuePacket(CueArea area, int ticks, int color, boolean steady) implements CustomPacketPayload {

    public static final BossCuePacket CLEAR = new BossCuePacket(null, 0, 0, false);

    public static final Type<BossCuePacket> TYPE = new Type<>(MyHunterXH.id("boss_cue"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BossCuePacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBoolean(p.area != null);
                if (p.area == null) return;
                buf.writeEnum(p.area.shape());
                buf.writeDouble(p.area.x());
                buf.writeDouble(p.area.y());
                buf.writeDouble(p.area.z());
                buf.writeFloat(p.area.yaw());
                buf.writeFloat(p.area.a());
                buf.writeFloat(p.area.b());
                buf.writeVarInt(p.ticks);
                buf.writeInt(p.color);
                buf.writeBoolean(p.steady);
            },
            buf -> !buf.readBoolean() ? CLEAR : new BossCuePacket(new CueArea(buf.readEnum(CueArea.Shape.class),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(), buf.readFloat()),
                    buf.readVarInt(), buf.readInt(), buf.readBoolean()));

    public static void handleClient(BossCuePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> com.myhunterxh.client.render.BossCueRenderer.receive(payload));
    }

    @Override
    public Type<BossCuePacket> type() { return TYPE; }
}
