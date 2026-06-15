package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: abre el Teléfono de Cazador con los contactos desbloqueados (CSV de ids),
 * los contactos de jugador (CSV de nombres), los contactos de mentor (CSV de ids de mentor) y las
 * fichas de bestiario descubiertas (CSV de ids de entidad).
 */
public record OpenHunterPhonePacket(String unlockedContacts, String playerContacts,
                                    String mentorContacts, String bestiary)
        implements CustomPacketPayload {

    public static final Type<OpenHunterPhonePacket> TYPE =
            new Type<>(MyHunterXH.id("open_hunter_phone"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenHunterPhonePacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUtf(p.unlockedContacts, 256);
                buf.writeUtf(p.playerContacts, 2048);
                buf.writeUtf(p.mentorContacts, 512);
                buf.writeUtf(p.bestiary, 1024);
            },
            buf -> new OpenHunterPhonePacket(buf.readUtf(256), buf.readUtf(2048),
                    buf.readUtf(512), buf.readUtf(1024)));

    public static void handleClient(OpenHunterPhonePacket payload, IPayloadContext context) {
        context.enqueueWork(() ->
                ClientScreenOpener.openPhone(payload.unlockedContacts, payload.playerContacts,
                        payload.mentorContacts, payload.bestiary));
    }

    @Override
    public Type<OpenHunterPhonePacket> type() { return TYPE; }
}
