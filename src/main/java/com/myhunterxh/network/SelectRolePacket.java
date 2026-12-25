package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.RoleAttributes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Paquete cliente -> servidor: el jugador elige su rol (trabajo extra) tras el examen.
 * Solo se permite si tiene Nen desbloqueado y aun no tiene rol (NONE). El servidor valida
 * y aplica los modificadores de atributo del rol.
 */
public record SelectRolePacket(String role) implements CustomPacketPayload {

    public static final Type<SelectRolePacket> TYPE = new Type<>(MyHunterXH.id("select_role"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectRolePacket> CODEC =
            StreamCodec.of((buf, p) -> buf.writeUtf(p.role), buf -> new SelectRolePacket(buf.readUtf()));

    public static void handleServer(SelectRolePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;
            // Solo se elige una vez, salvo con la Mano del origen.
            boolean again = cap.prestige().owns(com.myhunterxh.prestige.PrestigeTool.MANO) && !com.myhunterxh.prestige.PrestigeGear.isBusy(player);
            if (cap.getHunterRole() != HunterRole.NONE && !again) {
                player.displayClientMessage(Component.translatable("notice.myhunterxh.role_taken"), true);
                return;
            }
            HunterRole chosen = HunterRole.byName(payload.role);
            if (chosen == HunterRole.NONE) return;
            cap.setHunterRole(chosen);
            RoleAttributes.apply(player, cap);
            NenCapabilityProvider.sync(player);
            player.displayClientMessage(Component.translatable("role.myhunterxh.chosen",
                    Component.translatable(chosen.getTranslationKey())), false);
        });
    }

    @Override
    public Type<SelectRolePacket> type() { return TYPE; }
}
