package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.mau.MauRegistry;
import com.myhunterxh.nen.mau.MauTechnique;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Paquete cliente -> servidor: el jugador activa su tecnica Mau (Shift + clic derecho con
 * la mano vacia). El servidor valida tipo, cooldown y aura, ejecuta la Mau del tipo y
 * aplica coste + cooldown. Sin payload: el tipo se deduce de la capability del jugador.
 */
public record ActivateMauPacket() implements CustomPacketPayload {

    public static final Type<ActivateMauPacket> TYPE =
            new Type<>(MyHunterXH.id("activate_mau"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActivateMauPacket> CODEC =
            StreamCodec.unit(new ActivateMauPacket());

    /** Clave reservada en el mapa de cooldowns de Hatsu (que ya tickea cada tick). */
    private static final String MAU_COOLDOWN_KEY = "mau";

    public static void handleServer(ActivateMauPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);

            if (!cap.isNenUnlocked()) return;
            NenType type = cap.getNenType();
            if (type == NenType.UNKNOWN) {
                player.displayClientMessage(
                        Component.literal("§7Revela tu tipo de Nen con la Copa antes de usar el Mau."), true);
                return;
            }
            if (cap.getHatsuCooldown(MAU_COOLDOWN_KEY) > 0) return;

            float cost = NenConfig.COMMON.mauAuraCost.get().floatValue();
            if (cap.getCurrentAura() < cost) {
                player.displayClientMessage(Component.literal("§cNen insuficiente para el Mau."), true);
                return;
            }

            // Resuelve la Mau equipada. La Mau por defecto de tu tipo siempre es válida; cualquier
            // otra debe estar desbloqueada. Si el valor equipado no vale, cae a la de tu tipo.
            String defaultId = MauRegistry.defaultIdFor(type);
            String equippedId = cap.getEquippedMau();
            boolean valid = equippedId != null && !equippedId.isEmpty() && MauRegistry.exists(equippedId)
                    && (equippedId.equals(defaultId) || cap.getUnlockedMaus().contains(equippedId));
            if (!valid) equippedId = defaultId;

            MauTechnique mau = MauRegistry.byId(equippedId);
            if (mau == null) mau = MauRegistry.forType(type);
            if (mau == null) return;
            if (!mau.execute(player, cap)) return;

            cap.consumeAura(cost, false);
            cap.setHatsuCooldown(MAU_COOLDOWN_KEY, NenConfig.COMMON.mauCooldownTicks.get());
            cap.incrementAbilityUsage("mau");
            NenCapabilityProvider.sync(player);
        });
    }

    @Override
    public Type<ActivateMauPacket> type() {
        return TYPE;
    }
}
