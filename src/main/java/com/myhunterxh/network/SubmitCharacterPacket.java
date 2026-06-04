package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.exam.PersonalityTest;
import com.myhunterxh.nen.HunterClan;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.ClanAttributes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Cliente -> servidor: resultado de la creación de personaje. Lleva las respuestas del test
 * de personalidad (un índice por pregunta) y el clan elegido. El servidor guarda la
 * inclinación calculada (orientativa, NO asigna Nen) y aplica el bonus del clan.
 */
public record SubmitCharacterPacket(List<Integer> answers, String clan) implements CustomPacketPayload {

    public static final Type<SubmitCharacterPacket> TYPE =
            new Type<>(MyHunterXH.id("submit_character"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SubmitCharacterPacket> CODEC =
            StreamCodec.of(SubmitCharacterPacket::encode, SubmitCharacterPacket::decode);

    private static void encode(RegistryFriendlyByteBuf buf, SubmitCharacterPacket p) {
        buf.writeVarInt(p.answers.size());
        for (int a : p.answers) buf.writeVarInt(a);
        buf.writeUtf(p.clan);
    }

    private static SubmitCharacterPacket decode(RegistryFriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Integer> answers = new ArrayList<>(n);
        for (int i = 0; i < n; i++) answers.add(buf.readVarInt());
        return new SubmitCharacterPacket(answers, buf.readUtf(48));
    }

    public static void handleServer(SubmitCharacterPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (cap.isCharacterCreated()) return; // solo una vez

            int[] idx = new int[payload.answers.size()];
            for (int i = 0; i < idx.length; i++) idx[i] = payload.answers.get(i);
            cap.setPersonalityLeaning(PersonalityTest.leaning(idx));

            HunterClan clan = HunterClan.byName(payload.clan);
            cap.setHunterClan(clan);
            ClanAttributes.apply(player, clan);

            cap.setCharacterCreated(true);
            NenCapabilityProvider.sync(player);
            player.displayClientMessage(Component.translatable("character.myhunterxh.created",
                    Component.translatable(clan.getTranslationKey())), false);
        });
    }

    @Override
    public Type<SubmitCharacterPacket> type() { return TYPE; }
}
