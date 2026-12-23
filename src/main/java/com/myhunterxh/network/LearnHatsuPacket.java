package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: el jugador pide aprender una tecnica de un mentor. */
public record LearnHatsuPacket(int mentorId, String techniqueId) implements CustomPacketPayload {

    public static final Type<LearnHatsuPacket> TYPE = new Type<>(MyHunterXH.id("learn_hatsu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LearnHatsuPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeVarInt(p.mentorId);
                        buf.writeUtf(p.techniqueId);
                    },
                    buf -> new LearnHatsuPacket(buf.readVarInt(), buf.readUtf()));

    public static void handleServer(LearnHatsuPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;
            if (!cap.isHatsuTreeUnlocked()) {
                player.displayClientMessage(
                        net.minecraft.network.chat.Component.translatable("hatsu.myhunterxh.tree_locked"), true);
                return;
            }

            Entity entity = player.level().getEntity(payload.mentorId);
            if (!(entity instanceof NenMentor mentor)) return;
            if (player.distanceToSqr(mentor) > 100.0) return; // ~10 bloques
            if (!mentor.getTaughtTechniqueIds().contains(payload.techniqueId)) return;

            HatsuTechnique tech = HatsuRegistry.get(payload.techniqueId);
            if (tech == null || cap.hasLearnedHatsu(payload.techniqueId)) return;

            // Meruem solo ensena tras ser derrotado en duelo.
            String mentorName = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                    .getKey(mentor.getType()).getPath();
            if (mentorName.equals("meruem") && !cap.isDefeatedMeruem()) {
                player.displayClientMessage(Component.literal("Debes derrotar a Meruem en duelo primero"), true);
                return;
            }

            if (!tech.rank().canTrain(cap.getHunterRank())) {
                player.displayClientMessage(Component.literal("Rango de Cazador insuficiente"), true);
                return;
            }
            NenType playerType = cap.getNenType();
            if (playerType.isOpposite(tech.type())
                    && cap.getHunterLevel() < HatsuTechnique.OPPOSITE_TYPE_MIN_LEVEL) {
                player.displayClientMessage(
                        Component.literal("Necesitas nivel " + HatsuTechnique.OPPOSITE_TYPE_MIN_LEVEL
                                + " para una técnica de tipo opuesto"), true);
                return;
            }
            if (cap.getCurrentAura() < tech.trainingCost()) {
                player.displayClientMessage(Component.literal("Nen insuficiente para entrenar"), true);
                return;
            }

            cap.consumeAura(tech.trainingCost(), false);
            cap.learnHatsu(payload.techniqueId);

            // Entrenar con un mentor invocado por el Teléfono refuerza el vínculo (lealtad sin combatir).
            if (mentor.getPersistentData().getBoolean("PhoneSummon")) {
                cap.addMentorLoyalty(mentorName,
                        com.myhunterxh.common.config.NenConfig.COMMON.mentorLoyaltyPerTraining.get());
                player.sendSystemMessage(Component.literal("§d♥ Lealtad con "
                        + mentor.getDisplayName().getString() + ": " + cap.getMentorLoyalty(mentorName)));
            }

            NenCapabilityProvider.sync(player);
            com.myhunterxh.story.Tutorial.once(player, "first_hatsu",
                    "§a[Gon] §f¡Tu primer Hatsu! Equípalo (H) y lánzalo en combate: dañar con Nen da XP.");

            player.level().playSound(null, player.blockPosition(),
                    com.myhunterxh.common.registry.ModSounds.vanilla("item.totem.use"), SoundSource.PLAYERS, 0.8F, 1.2F);
            player.displayClientMessage(Component.translatable("mentor.myhunterxh.learned",
                    Component.translatable(tech.nameKey())), false);
        });
    }

    @Override
    public Type<LearnHatsuPacket> type() {
        return TYPE;
    }
}
