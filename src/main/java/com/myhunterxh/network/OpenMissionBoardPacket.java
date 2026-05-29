package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> cliente: abre la pantalla del tablón de misiones. */
public record OpenMissionBoardPacket() implements CustomPacketPayload {

    public static final Type<OpenMissionBoardPacket> TYPE =
            new Type<>(MyHunterXH.id("open_mission_board"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenMissionBoardPacket> CODEC =
            StreamCodec.of((buf, p) -> {}, buf -> new OpenMissionBoardPacket());

    public static void handleClient(OpenMissionBoardPacket payload, IPayloadContext context) {
        context.enqueueWork(ClientScreenOpener::openMissionBoard);
    }

    @Override
    public Type<OpenMissionBoardPacket> type() {
        return TYPE;
    }
}
