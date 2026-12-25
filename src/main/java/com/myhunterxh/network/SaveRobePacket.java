package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.robe.RobeDesign;
import com.myhunterxh.robe.RobeExtra;
import com.myhunterxh.robe.Robes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

/** Cliente -> servidor: al cerrar el taller, la túnica tal como ha quedado, si se lleva puesta, si la lleva también el clan y lo que se esconde. */
public record SaveRobePacket(CompoundTag design, boolean worn, boolean shared, int hidden) implements CustomPacketPayload {

    public static final Type<SaveRobePacket> TYPE = new Type<>(MyHunterXH.id("save_robe"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaveRobePacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeNbt(p.design);
                buf.writeBoolean(p.worn);
                buf.writeBoolean(p.shared);
                buf.writeVarInt(p.hidden);
            },
            buf -> {
                CompoundTag tag = buf.readNbt();
                return new SaveRobePacket(tag == null ? new CompoundTag() : tag, buf.readBoolean(), buf.readBoolean(), buf.readVarInt());
            });

    public static SaveRobePacket of(RobeDesign design, boolean worn, boolean shared, Collection<RobeExtra> hidden) {
        int bits = 0;
        for (RobeExtra e : hidden) bits |= 1 << e.ordinal();
        return new SaveRobePacket(design.save(), worn, shared, bits);
    }

    public Set<RobeExtra> hiddenExtras() {
        EnumSet<RobeExtra> out = EnumSet.noneOf(RobeExtra.class);
        for (RobeExtra e : RobeExtra.values()) if ((hidden >> e.ordinal() & 1) != 0) out.add(e);
        return out;
    }

    public static void handleServer(SaveRobePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) Robes.save(p, payload);
        });
    }

    @Override
    public Type<SaveRobePacket> type() { return TYPE; }
}
