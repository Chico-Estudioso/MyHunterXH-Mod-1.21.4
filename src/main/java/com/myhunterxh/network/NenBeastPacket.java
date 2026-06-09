package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.NenBeasts;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: acciones de la Bestia de Nen. {@code TOGGLE} conjura o despide al
 * familiar; {@code COMMAND_ATTACK} le ordena atacar a lo que el dueño esté mirando. El
 * servidor valida (Nen desbloqueado, aura) y aplica.
 */
public record NenBeastPacket(Action action) implements CustomPacketPayload {

    public enum Action { TOGGLE, COMMAND_ATTACK }

    public static final Type<NenBeastPacket> TYPE = new Type<>(MyHunterXH.id("nen_beast"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NenBeastPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeVarInt(p.action.ordinal()),
                    buf -> new NenBeastPacket(
                            Action.values()[Math.floorMod(buf.readVarInt(), Action.values().length)]));

    public static void handleServer(NenBeastPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            switch (payload.action) {
                case TOGGLE -> NenBeasts.toggle(player);
                case COMMAND_ATTACK -> NenBeasts.commandAttack(player);
            }
        });
    }

    @Override
    public Type<NenBeastPacket> type() { return TYPE; }
}
