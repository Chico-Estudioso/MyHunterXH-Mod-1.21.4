package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.AttributeBonuses;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.RivalSheets;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: poner un punto en un atributo o esquivar. El servidor comprueba siempre si se puede. */
public record AttributeActionPacket(Action action, int value) implements CustomPacketPayload {

    public enum Action {
        /** {@code value} = índice del atributo. */
        SPEND,
        /** {@code value} = -1 izquierda, 1 derecha, 0 atrás. */
        DODGE
    }

    public static final Type<AttributeActionPacket> TYPE = new Type<>(MyHunterXH.id("attribute_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AttributeActionPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.action);
                buf.writeByte(p.value);
            },
            buf -> new AttributeActionPacket(buf.readEnum(Action.class), buf.readByte()));

    public static void handleServer(AttributeActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (payload.action == Action.DODGE) {
                AttributeBonuses.dodge(player, cap, Integer.signum(payload.value));
                return;
            }
            HunterAttribute attribute = HunterAttribute.byIndex(payload.value);
            if (attribute != null && HunterAttributes.spend(player, cap, attribute)) {
                NenCapabilityProvider.sync(player);
                RivalSheets.sendBook(player); // los veredictos cambian con el punto
            }
        });
    }

    @Override
    public Type<AttributeActionPacket> type() { return TYPE; }
}
