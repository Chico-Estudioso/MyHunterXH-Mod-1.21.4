package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.mentor.Learning;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.mentor.lesson.Lessons;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: lo que se le pide a un instructor que se tiene delante. */
public record MentorActionPacket(int mentorId, Action action) implements CustomPacketPayload {

    public enum Action { LESSON, DUEL, GIFT, PAY, OPEN }

    public static final Type<MentorActionPacket> TYPE = new Type<>(MyHunterXH.id("mentor_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MentorActionPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.mentorId);
                buf.writeEnum(p.action);
            },
            buf -> new MentorActionPacket(buf.readVarInt(), buf.readEnum(Action.class)));

    public static void handleServer(MentorActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p && p.level().getEntity(payload.mentorId) instanceof NenMentor mentor
                    && p.distanceToSqr(mentor) <= 100.0) act(p, mentor, payload.action);
        });
    }

    public static void act(ServerPlayer p, NenMentor mentor, Action action) {
        Teacher t = Teacher.of(mentor);
        INenCapability cap = NenCapabilityProvider.get(p);
        if (t == null || mentor.isBusy() || mentor.isBoss() || Bonds.refusal(p, cap, t) != null) return;
        switch (action) {
            case LESSON -> Lessons.start(p, mentor, t);
            case DUEL -> mentor.startDuel(p);
            case GIFT -> Bonds.gift(p, cap, t, p.getMainHandItem());
            case PAY -> Bonds.pay(p, cap, t);
            case OPEN -> Learning.open(p, cap, t);
        }
    }

    @Override
    public Type<MentorActionPacket> type() { return TYPE; }
}
