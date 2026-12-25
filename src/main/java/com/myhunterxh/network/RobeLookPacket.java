package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.robe.RobeLooks;
import com.myhunterxh.company.Clans;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> quien lo ve, y él mismo: la túnica de un jugador y lo que lleva escondido. {@code open}: abrirle el taller. */
public record RobeLookPacket(int entityId, CompoundTag look, boolean open) implements CustomPacketPayload {

    public static final Type<RobeLookPacket> TYPE = new Type<>(MyHunterXH.id("robe_look"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RobeLookPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeNbt(p.look);
                buf.writeBoolean(p.open);
            },
            buf -> {
                int id = buf.readVarInt();
                CompoundTag tag = buf.readNbt();
                return new RobeLookPacket(id, tag == null ? new CompoundTag() : tag, buf.readBoolean());
            });

    /** Lo que ven los demás. */
    public static RobeLookPacket seen(Player p) { return new RobeLookPacket(p.getId(), NenCapabilityProvider.get(p).robe().look(), false); }

    /** Todo lo suyo, con las pegatinas ganadas y si hay un clan al que vestir. */
    public static RobeLookPacket own(ServerPlayer p, boolean open) {
        CompoundTag tag = NenCapabilityProvider.get(p).robe().save();
        tag.putBoolean("clan", Clans.of(p.server).owned(p) != null);
        return new RobeLookPacket(p.getId(), tag, open);
    }

    public static void handleClient(RobeLookPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> RobeLooks.receive(payload));
    }

    @Override
    public Type<RobeLookPacket> type() { return TYPE; }
}
