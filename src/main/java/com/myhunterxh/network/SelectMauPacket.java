package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.mau.MauRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: equipa una Mau (触) como la activa. El servidor valida que exista, que
 * esté desbloqueada (o sea la Mau por defecto de tu tipo) y que su tipo requerido sea compatible.
 */
public record SelectMauPacket(String mauId) implements CustomPacketPayload {

    public static final Type<SelectMauPacket> TYPE = new Type<>(MyHunterXH.id("select_mau"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectMauPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeUtf(p.mauId),
                    buf -> new SelectMauPacket(buf.readUtf()));

    public static void handleServer(SelectMauPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;

            String id = payload.mauId;
            if (id == null || !MauRegistry.exists(id)) return;

            NenType type = cap.getNenType();
            String defaultId = MauRegistry.defaultIdFor(type);
            boolean isDefault = id.equals(defaultId);

            // Debe estar desbloqueada (o ser la Mau por defecto de tu tipo).
            if (!isDefault && !cap.getUnlockedMaus().contains(id)) return;

            // Tipo requerido compatible (null = universal; la de tu tipo siempre pasa).
            NenType req = MauRegistry.requiredType(id);
            if (!isDefault && req != null && req != NenType.UNKNOWN && req != type) return;

            cap.setEquippedMau(id);
            NenCapabilityProvider.sync(player);
        });
    }

    @Override
    public Type<SelectMauPacket> type() {
        return TYPE;
    }
}
