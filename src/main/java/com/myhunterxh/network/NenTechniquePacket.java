package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.skills.AuraActivation;
import com.myhunterxh.nen.technique.RenHandler;
import com.myhunterxh.nen.technique.TenHandler;
import com.myhunterxh.nen.technique.ZetsuHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Paquete cliente -> servidor: el cliente solicita activar una tecnica de Nen.
 * El servidor valida (nivel, bloqueo, requisitos) y aplica; el cliente nunca
 * decide logica.
 */
public record NenTechniquePacket(Action action) implements CustomPacketPayload {

    public enum Action {
        TOGGLE_AURA,
        TEN,
        REN,
        ZETSU,
        OFF
    }

    public static final Type<NenTechniquePacket> TYPE =
            new Type<>(MyHunterXH.id("nen_technique"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NenTechniquePacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeVarInt(p.action.ordinal()),
                    buf -> new NenTechniquePacket(
                            Action.values()[Math.floorMod(buf.readVarInt(), Action.values().length)]));

    /** Manejador en servidor. */
    public static void handleServer(NenTechniquePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;

            boolean changed = switch (payload.action) {
                case TOGGLE_AURA -> AuraActivation.toggle(player, cap);
                case TEN -> TenHandler.activate(player, cap);
                case REN -> RenHandler.activate(player, cap);
                case ZETSU -> ZetsuHandler.activate(player, cap);
                case OFF -> {
                    cap.setActiveTechnique(com.myhunterxh.nen.NenTechnique.NONE);
                    yield true;
                }
            };

            if (changed) {
                NenCapabilityProvider.sync(player);
            }
        });
    }

    @Override
    public Type<NenTechniquePacket> type() {
        return TYPE;
    }
}
