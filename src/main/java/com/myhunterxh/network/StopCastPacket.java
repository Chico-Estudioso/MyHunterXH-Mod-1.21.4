package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hatsu.HatsuCasting;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: suelta el casteo en curso. En una tecnica CANALIZADA termina la
 * canalizacion (aplica fin + cooldown); en una con TIEMPO DE CONJURO la cancela si aun no se
 * habia completado. No lleva id: solo afecta al casteo activo del jugador.
 */
public record StopCastPacket() implements CustomPacketPayload {

    public static final Type<StopCastPacket> TYPE = new Type<>(MyHunterXH.id("stop_cast"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StopCastPacket> CODEC =
            StreamCodec.unit(new StopCastPacket());

    public static void handleServer(StopCastPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            com.myhunterxh.hatsu.CastAnim.cancelCharge(player);
            INenCapability cap = NenCapabilityProvider.get(player);
            if (cap.getCastingHatsu().isEmpty()) return;
            HatsuCasting.release(player, cap);
        });
    }

    @Override
    public Type<StopCastPacket> type() {
        return TYPE;
    }
}
