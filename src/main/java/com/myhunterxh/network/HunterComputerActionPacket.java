package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.mission.HunterContracts;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: accion en el Ordenador de Cazador. {@code action} puede ser
 * "accept:BOUNTY" / "accept:GATHER" / "accept:EXPLORE" / "accept:MASS", "submit" o "cancel".
 */
public record HunterComputerActionPacket(String action) implements CustomPacketPayload {

    public static final Type<HunterComputerActionPacket> TYPE =
            new Type<>(MyHunterXH.id("hunter_computer_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HunterComputerActionPacket> CODEC =
            StreamCodec.of((buf, p) -> buf.writeUtf(p.action), buf -> new HunterComputerActionPacket(buf.readUtf(32)));

    public static void handleServer(HunterComputerActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sp)) return;
            String a = payload.action;
            if (a.startsWith("accept:")) {
                try {
                    HunterContracts.accept(sp, HunterContracts.Category.valueOf(a.substring(7)));
                } catch (IllegalArgumentException ignored) { /* categoria invalida */ }
            } else if ("submit".equals(a)) {
                HunterContracts.submit(sp);
            } else if ("cancel".equals(a)) {
                HunterContracts.cancel(sp);
            }
        });
    }

    @Override
    public Type<HunterComputerActionPacket> type() { return TYPE; }
}
