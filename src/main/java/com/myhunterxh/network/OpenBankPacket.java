package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre la GUI del Banco de Jenny (cajero). */
public record OpenBankPacket() implements CustomPacketPayload {

    public static final Type<OpenBankPacket> TYPE = new Type<>(MyHunterXH.id("open_bank"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenBankPacket> CODEC =
            StreamCodec.of((buf, p) -> {}, buf -> new OpenBankPacket());

    public static void handleClient(OpenBankPacket payload, IPayloadContext context) {
        context.enqueueWork(ClientScreenOpener::openBank);
    }

    @Override
    public Type<OpenBankPacket> type() {
        return TYPE;
    }
}
