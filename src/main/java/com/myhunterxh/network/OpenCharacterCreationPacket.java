package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre la interfaz de creación de personaje. */
public record OpenCharacterCreationPacket() implements CustomPacketPayload {

    public static final Type<OpenCharacterCreationPacket> TYPE =
            new Type<>(MyHunterXH.id("open_character_creation"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenCharacterCreationPacket> CODEC =
            StreamCodec.of((buf, p) -> {}, buf -> new OpenCharacterCreationPacket());

    public static void handleClient(OpenCharacterCreationPacket payload, IPayloadContext context) {
        context.enqueueWork(ClientScreenOpener::openCharacterCreation);
    }

    @Override
    public Type<OpenCharacterCreationPacket> type() { return TYPE; }
}
