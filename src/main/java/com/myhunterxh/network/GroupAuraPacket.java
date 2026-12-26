package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.RivalSheet.Verdict;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/** Servidor -> cliente: los grupos que siente quien mira con Gyo, y lo peligroso que es cada uno para él. */
public record GroupAuraPacket(List<Group> groups) implements CustomPacketPayload {

    /**
     * @param x      el centro, a la altura de los pies
     * @param radius hasta dónde llegan los suyos
     * @param level  el nivel de quien más tiene, o 0 si nadie usa Nen
     */
    public record Group(float x, float y, float z, float radius, int count, int level, Verdict verdict) {}

    public static final Type<GroupAuraPacket> TYPE = new Type<>(MyHunterXH.id("group_aura"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GroupAuraPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.groups.size());
                for (Group g : p.groups) {
                    buf.writeFloat(g.x);
                    buf.writeFloat(g.y);
                    buf.writeFloat(g.z);
                    buf.writeFloat(g.radius);
                    buf.writeVarInt(g.count);
                    buf.writeVarInt(g.level);
                    buf.writeEnum(g.verdict);
                }
            },
            buf -> {
                List<Group> out = new ArrayList<>();
                for (int i = buf.readVarInt(); i > 0; i--) out.add(new Group(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readEnum(Verdict.class)));
                return new GroupAuraPacket(out);
            });

    public static void handleClient(GroupAuraPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> com.myhunterxh.client.render.GroupAuraRenderer.receive(payload));
    }

    @Override
    public Type<GroupAuraPacket> type() { return TYPE; }
}
