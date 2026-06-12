package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.shop.Bank;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: acción en el Banco de Jenny.
 * {@code action} 0 = depositar todas las monedas; 1 = retirar {@code coins} monedas.
 */
public record BankActionPacket(int action, int coins) implements CustomPacketPayload {

    public static final int DEPOSIT_ALL = 0;
    public static final int WITHDRAW = 1;

    public static final Type<BankActionPacket> TYPE = new Type<>(MyHunterXH.id("bank_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BankActionPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> { buf.writeInt(p.action); buf.writeInt(p.coins); },
                    buf -> new BankActionPacket(buf.readInt(), buf.readInt()));

    public static void handleServer(BankActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) {
                if (payload.action() == DEPOSIT_ALL) {
                    Bank.depositAll(sp);
                } else if (payload.action() == WITHDRAW) {
                    Bank.withdraw(sp, payload.coins());
                }
            }
        });
    }

    @Override
    public Type<BankActionPacket> type() {
        return TYPE;
    }
}
