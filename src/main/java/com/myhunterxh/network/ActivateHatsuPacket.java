package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: activa una tecnica Hatsu aprendida (desde la rueda). */
public record ActivateHatsuPacket(String techniqueId) implements CustomPacketPayload {

    public static final Type<ActivateHatsuPacket> TYPE = new Type<>(MyHunterXH.id("activate_hatsu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActivateHatsuPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeUtf(p.techniqueId),
                    buf -> new ActivateHatsuPacket(buf.readUtf()));

    public static void handleServer(ActivateHatsuPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;

            HatsuTechnique tech = HatsuRegistry.get(payload.techniqueId);
            if (tech == null || !cap.hasLearnedHatsu(payload.techniqueId)) return;

            if (NenCombat.isLockedOut(cap)) {
                player.displayClientMessage(Component.literal("Nen bloqueado (colapso)"), true);
                return;
            }
            if (cap.getHatsuCooldown(payload.techniqueId) > 0) {
                int secs = (cap.getHatsuCooldown(payload.techniqueId) + 19) / 20;
                player.displayClientMessage(Component.literal("En recarga... (" + secs + "s)"), true);
                return;
            }
            float cost = tech.costFor(cap.getNenType());
            if (cap.getCurrentAura() < cost) {
                player.displayClientMessage(Component.literal("Nen insuficiente"), true);
                return;
            }

            if (tech.execute(player, cap)) {
                cap.consumeAura(cost, false);
                if (tech.cooldownTicks() > 0) {
                    cap.setHatsuCooldown(payload.techniqueId, tech.cooldownTicks());
                }
                cap.incrementAbilityUsage(payload.techniqueId);
                cap.addHunterXP(NenConfig.COMMON.xpHatsuUse.get());
                NenCapabilityProvider.sync(player);
            }
        });
    }

    @Override
    public Type<ActivateHatsuPacket> type() {
        return TYPE;
    }
}
