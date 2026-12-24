package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.innate.InnateBuild;
import com.myhunterxh.nen.innate.InnateState;
import com.myhunterxh.story.palace.PalaceStory;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: la habilidad nata elegida. Vacío = más tarde. El servidor vuelve a hacer las cuentas. */
public record InnateChoicePacket(CompoundTag build) implements CustomPacketPayload {

    public static final Type<InnateChoicePacket> TYPE = new Type<>(MyHunterXH.id("innate_choice"));

    public static final StreamCodec<RegistryFriendlyByteBuf, InnateChoicePacket> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeNbt(p.build),
            buf -> {
                CompoundTag tag = buf.readNbt();
                return new InnateChoicePacket(tag == null ? new CompoundTag() : tag);
            });

    public static InnateChoicePacket of(InnateBuild build) {
        return new InnateChoicePacket(build == null ? new CompoundTag() : InnateState.saveBuild(build));
    }

    public static void handleServer(InnateChoicePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) {
                PalaceStory.chosen(p, payload.build.isEmpty() ? null : InnateState.loadBuild(payload.build));
            }
        });
    }

    @Override
    public Type<InnateChoicePacket> type() { return TYPE; }
}
