package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Servidor -> quien lo tiene a la vista: lo que se ve del Nen de otro jugador. Nada más: lo suyo no le importa a nadie. */
public record AuraLookPacket(int entityId, boolean on, String nenType, String technique, String tint, String title) implements CustomPacketPayload {

    public static final Type<AuraLookPacket> TYPE = new Type<>(MyHunterXH.id("aura_look"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AuraLookPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeBoolean(p.on);
                buf.writeUtf(p.nenType);
                buf.writeUtf(p.technique);
                buf.writeUtf(p.tint);
                buf.writeUtf(p.title);
            },
            buf -> new AuraLookPacket(buf.readVarInt(), buf.readBoolean(), buf.readUtf(32), buf.readUtf(32), buf.readUtf(64), buf.readUtf(64)));

    public static AuraLookPacket of(Player p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        return new AuraLookPacket(p.getId(), cap.isNenUnlocked() && cap.isNenActivated(), cap.getNenType().getSerialName(),
                cap.getActiveTechnique().getSerialName(), cap.nameless().tint(), cap.nameless().title());
    }

    public static void handleClient(AuraLookPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientNenData.applyLook(payload));
    }

    @Override
    public Type<AuraLookPacket> type() { return TYPE; }
}
