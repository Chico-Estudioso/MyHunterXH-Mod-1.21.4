package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.gacha.Gacha;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: tira una vez en el Gacha. El servidor comprueba fichas, gasta una, elige un
 * Mau extra de tu tipo (por rareza), lo desbloquea y devuelve el resultado ({@link GachaResultPacket}).
 */
public record GachaRollPacket() implements CustomPacketPayload {

    public static final Type<GachaRollPacket> TYPE = new Type<>(MyHunterXH.id("gacha_roll"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GachaRollPacket> CODEC =
            StreamCodec.unit(new GachaRollPacket());

    public static void handleServer(GachaRollPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;

            if (Gacha.tokens(player) < Gacha.ROLL_COST) {
                player.displayClientMessage(Component.literal("§7No tienes Fichas de Gacha."), true);
                return;
            }
            String id = Gacha.roll(cap);
            if (id == null) {
                player.displayClientMessage(Component.literal("§7Ya has conseguido todos los Maus de tu tipo."), true);
                PacketDistributor.sendToPlayer(player, new GachaResultPacket(""));
                return;
            }
            Gacha.consumeTokens(player, Gacha.ROLL_COST);
            cap.unlockMau(id);
            NenCapabilityProvider.sync(player);
            player.displayClientMessage(Component.translatable("mau.myhunterxh.unlocked",
                    Component.translatable("mau.myhunterxh." + id)), false);
            PacketDistributor.sendToPlayer(player, new GachaResultPacket(id));
        });
    }

    @Override
    public Type<GachaRollPacket> type() { return TYPE; }
}
