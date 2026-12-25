package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.company.ClanActions;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: algo que se pide desde la pantalla del clan. Lo comprueba {@link ClanActions}. */
public record ClanActionPacket(String action, BlockPos at) implements CustomPacketPayload {

    private static final int MOST = 256;

    public ClanActionPacket(String action) { this(action, BlockPos.ZERO); }

    public static final Type<ClanActionPacket> TYPE = new Type<>(MyHunterXH.id("clan_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClanActionPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUtf(p.action, MOST);
                buf.writeBlockPos(p.at);
            },
            buf -> new ClanActionPacket(buf.readUtf(MOST), buf.readBlockPos()));

    public static void handleServer(ClanActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) ClanActions.act(p, payload.action, payload.at);
        });
    }

    @Override
    public Type<ClanActionPacket> type() { return TYPE; }
}
