package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hatsu.umbrella.HatsuUpgrades;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: compra un <b>nodo de mejora</b> del árbol skill-tree con puntos de habilidad.
 * El servidor valida (paraguas desbloqueado, nodo padre poseído, puntos suficientes) y lo aplica.
 */
public record BuyUpgradePacket(String upgradeId) implements CustomPacketPayload {

    public static final Type<BuyUpgradePacket> TYPE = new Type<>(MyHunterXH.id("buy_upgrade"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BuyUpgradePacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeUtf(p.upgradeId),
                    buf -> new BuyUpgradePacket(buf.readUtf(128)));

    public static void handleServer(BuyUpgradePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sp)) return;
            INenCapability cap = NenCapabilityProvider.get(sp);
            if (!cap.isNenUnlocked()) return;
            HatsuUpgrades.Upgrade u = HatsuUpgrades.byId(payload.upgradeId());
            if (u == null) return;
            if (cap.hasLearnedUpgrade(u.id())) {
                sp.displayClientMessage(Component.literal("§7Ya tienes esa mejora."), true);
                return;
            }
            if (!HatsuUpgrades.canBuy(cap, u)) {
                sp.displayClientMessage(Component.literal("§cNo cumples los requisitos o te faltan puntos."), true);
                return;
            }
            cap.addLearnedUpgrade(u.id());
            NenCapabilityProvider.sync(sp);
            sp.level().playSound(null, sp.blockPosition(),
                    com.myhunterxh.common.registry.ModSounds.vanilla("ui.button.click"),
                    SoundSource.PLAYERS, 0.6F, 1.5F);
            sp.displayClientMessage(Component.literal("§a✦ Mejora adquirida: §f" + u.label()
                    + " §7(quedan " + HatsuUpgrades.pointsAvailable(cap) + " pts)"), true);
        });
    }

    @Override
    public Type<BuyUpgradePacket> type() {
        return TYPE;
    }
}
