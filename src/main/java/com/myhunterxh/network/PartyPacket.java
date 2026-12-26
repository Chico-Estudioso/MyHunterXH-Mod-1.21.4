package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/**
 * Servidor -> cliente: cómo está tu grupo.
 *
 * @param invitedBy quién te ha invitado al suyo; vacío si nadie
 * @param canShare  tienes un encargo que alguien cerca podría recibir
 */
public record PartyPacket(String invitedBy, boolean canShare, List<Member> members) implements CustomPacketPayload {

    /**
     * @param distance bloques hasta quien lo recibe; -1 si no está en el mismo mundo
     * @param place    mundo en el que está
     */
    public record Member(String name, boolean online, boolean leads, float health, float maxHealth, float aura, float maxAura, int color, int distance, String place) {}

    public static final Type<PartyPacket> TYPE = new Type<>(MyHunterXH.id("party"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PartyPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUtf(p.invitedBy);
                buf.writeBoolean(p.canShare);
                buf.writeCollection(p.members, (b, m) -> {
                    b.writeUtf(m.name);
                    b.writeBoolean(m.online);
                    b.writeBoolean(m.leads);
                    b.writeFloat(m.health);
                    b.writeFloat(m.maxHealth);
                    b.writeFloat(m.aura);
                    b.writeFloat(m.maxAura);
                    b.writeInt(m.color);
                    b.writeVarInt(m.distance);
                    b.writeUtf(m.place);
                });
            },
            buf -> new PartyPacket(buf.readUtf(), buf.readBoolean(), buf.readList(b -> new Member(b.readUtf(), b.readBoolean(), b.readBoolean(), b.readFloat(), b.readFloat(),
                    b.readFloat(), b.readFloat(), b.readInt(), b.readVarInt(), b.readUtf()))));

    public static void handleClient(PartyPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> com.myhunterxh.client.party.ClientParty.receive(payload));
    }

    @Override
    public Type<PartyPacket> type() { return TYPE; }
}
