package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.fusion.Fusions;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.Innate;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: ha pulsado la tecla de su habilidad nata. */
public record InnateUsePacket() implements CustomPacketPayload {

    public static final Type<InnateUsePacket> TYPE = new Type<>(MyHunterXH.id("innate_use"));

    public static final StreamCodec<RegistryFriendlyByteBuf, InnateUsePacket> CODEC = StreamCodec.unit(new InnateUsePacket());

    public static void handleServer(InnateUsePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer p) || com.myhunterxh.hatsu.clash.Clashes.holds(p)) return;
            if (NenCapabilityProvider.get(p).fusion().pair() != null) Fusions.toggle(p);
            else Innate.use(p);
        });
    }

    @Override
    public Type<InnateUsePacket> type() { return TYPE; }
}
