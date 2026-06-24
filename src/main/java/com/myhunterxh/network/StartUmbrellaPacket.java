package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: "Comenzar a aprender el Hatsu" de un mentor. El servidor valida la cercanía y
 * desbloquea el <b>Hatsu-paraguas</b> del mentor (aprende su técnica raíz), suma lealtad y dispara el
 * popup épico en el cliente.
 *
 * <p>De momento el desbloqueo es directo; en la fase de misiones se exigirá completar una misión de
 * confianza del mentor antes de permitirlo.
 */
public record StartUmbrellaPacket(int mentorId) implements CustomPacketPayload {

    public static final Type<StartUmbrellaPacket> TYPE = new Type<>(MyHunterXH.id("start_umbrella"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StartUmbrellaPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeVarInt(p.mentorId),
                    buf -> new StartUmbrellaPacket(buf.readVarInt()));

    public static void handleServer(StartUmbrellaPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sp)) return;
            Entity e = sp.level().getEntity(payload.mentorId());
            if (!(e instanceof NenMentor mentor)) return;
            if (sp.distanceToSqr(mentor) > 100.0) return; // ~10 bloques

            INenCapability cap = NenCapabilityProvider.get(sp);
            if (!cap.isNenUnlocked()) return;

            String mid = BuiltInRegistries.ENTITY_TYPE.getKey(mentor.getType()).getPath();
            HatsuUmbrellas.Umbrella u = HatsuUmbrellas.forMentor(mid);
            if (u == null) return;
            if (cap.hasUnlockedUmbrella(u.id())) return;

            // Misión de confianza: hay que haber vencido al mentor en un sparring (a KO) primero.
            if (!cap.hasCompletedTrust(mid)) {
                sp.displayClientMessage(Component.literal(
                        "§cPrimero debes ganarte su confianza venciéndole en un sparring (Shift + interactuar)."), true);
                return;
            }
            cap.unlockUmbrella(u.id());
            cap.learnHatsu(u.rootTechniqueId());
            cap.addMentorContact(mid);
            cap.addMentorLoyalty(mid, NenConfig.COMMON.mentorLoyaltyPerTraining.get());
            NenCapabilityProvider.sync(sp);

            PacketDistributor.sendToPlayer(sp, new EpicUnlockPacket(u.display(), mentor.getMentorType().getColor()));
        });
    }

    @Override
    public Type<StartUmbrellaPacket> type() {
        return TYPE;
    }
}
