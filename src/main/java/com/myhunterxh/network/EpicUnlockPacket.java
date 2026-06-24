package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.hud.NenFeedback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: dispara el <b>popup épico</b> al desbloquear un Hatsu-paraguas. Lleva el nombre
 * del paraguas y un color de acento (el del tipo del mentor); el cliente muestra un banner central y
 * reproduce un sonido de logro.
 */
public record EpicUnlockPacket(String umbrellaId, int color) implements CustomPacketPayload {

    public static final Type<EpicUnlockPacket> TYPE = new Type<>(MyHunterXH.id("epic_unlock"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EpicUnlockPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeUtf(p.umbrellaId);
                        buf.writeInt(p.color);
                    },
                    buf -> new EpicUnlockPacket(buf.readUtf(128), buf.readInt()));

    public static void handleClient(EpicUnlockPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            String name = net.minecraft.network.chat.Component
                    .translatable("hatsu_umbrella.myhunterxh." + payload.umbrellaId()).getString();
            NenFeedback.epic(name, payload.color());
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F));
            }
        });
    }

    @Override
    public Type<EpicUnlockPacket> type() {
        return TYPE;
    }
}
