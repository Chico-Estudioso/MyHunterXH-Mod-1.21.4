package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre el Teléfono de Cazador con los contactos desbloqueados (CSV). */
public record OpenHunterPhonePacket(String unlockedContacts) implements CustomPacketPayload {

    public static final Type<OpenHunterPhonePacket> TYPE =
            new Type<>(MyHunterXH.id("open_hunter_phone"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenHunterPhonePacket> CODEC =
            StreamCodec.of((buf, p) -> buf.writeUtf(p.unlockedContacts),
                    buf -> new OpenHunterPhonePacket(buf.readUtf(256)));

    public static void handleClient(OpenHunterPhonePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.openPhone(payload.unlockedContacts));
    }

    @Override
    public Type<OpenHunterPhonePacket> type() { return TYPE; }
}
