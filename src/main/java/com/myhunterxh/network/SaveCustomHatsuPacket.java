package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hatsu.custom.CustomHatsuData;
import com.myhunterxh.hatsu.custom.HatsuDraft;
import com.myhunterxh.hatsu.custom.Craft;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: guarda un <b>Hatsu propio</b> en un slot. La definición viaja como código
 * exportado (Base64 de {@link CustomHatsuData}), reutilizado también para importar builds compartidos.
 */
public record SaveCustomHatsuPacket(int slot, String code) implements CustomPacketPayload {

    public static final Type<SaveCustomHatsuPacket> TYPE = new Type<>(MyHunterXH.id("save_custom_hatsu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaveCustomHatsuPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> { buf.writeVarInt(p.slot); buf.writeUtf(p.code); },
                    buf -> new SaveCustomHatsuPacket(buf.readVarInt(), buf.readUtf()));

    public static void handleServer(SaveCustomHatsuPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;
            if (payload.slot < 0 || payload.slot >= cap.getCustomHatsuSlots()) return;

            CustomHatsuData sent = CustomHatsuData.importFrom(payload.code);
            if (sent == null) {
                player.displayClientMessage(Component.translatable("hatsu.myhunterxh.custom.invalid"), true);
                return;
            }
            CustomHatsuData data = HatsuDraft.from(sent, cap.getNenType(), Craft.of(cap)).build();
            // Validación de balance y techo por rango (el tipo del Hatsu es el del jugador).
            String err = com.myhunterxh.hatsu.custom.HatsuBalance.validate(
                    data, cap.getNenType(), Craft.of(cap));
            if (err != null) {
                player.displayClientMessage(Component.translatable(err), true);
                return;
            }
            String id = HatsuLookup.slotId(payload.slot);
            cap.setCustomHatsu(id, data);
            cap.learnHatsu(id);
            NenCapabilityProvider.sync(player);
            player.displayClientMessage(Component.translatable("hatsu.myhunterxh.custom.saved",
                    Component.literal(data.name())), true);
        });
    }

    @Override
    public Type<SaveCustomHatsuPacket> type() { return TYPE; }
}
