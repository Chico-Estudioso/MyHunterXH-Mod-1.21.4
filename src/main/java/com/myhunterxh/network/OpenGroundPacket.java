package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import com.myhunterxh.squad.Faction;
import com.myhunterxh.squad.Place;
import com.myhunterxh.squad.Stance;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: lo que te dice quien guarda un sitio grande.
 *
 * @param npc    con quién hablas
 * @param toll   lo que piden por pasar
 * @param jenny  lo que llevas encima
 * @param known  tu reputación con ellos
 * @param gifted si ya te han invitado
 */
public record OpenGroundPacket(int npc, Place place, Faction holder, Stance stance, int toll, int jenny, int known, boolean gifted) implements CustomPacketPayload {

    public static final Type<OpenGroundPacket> TYPE = new Type<>(MyHunterXH.id("open_ground"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenGroundPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.npc);
                buf.writeEnum(p.place);
                buf.writeEnum(p.holder);
                buf.writeEnum(p.stance);
                buf.writeVarInt(p.toll);
                buf.writeVarInt(p.jenny);
                buf.writeVarInt(p.known);
                buf.writeBoolean(p.gifted);
            },
            buf -> new OpenGroundPacket(buf.readVarInt(), buf.readEnum(Place.class), buf.readEnum(Faction.class), buf.readEnum(Stance.class), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));

    public static void handleClient(OpenGroundPacket payload, IPayloadContext context) { context.enqueueWork(() -> ClientScreenOpener.openGround(payload)); }

    @Override
    public Type<OpenGroundPacket> type() { return TYPE; }
}
