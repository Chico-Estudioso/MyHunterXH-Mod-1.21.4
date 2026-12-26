package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

/**
 * Servidor -> cliente: cómo va el choque de Hatsus de quien lo recibe.
 *
 * @param foe    id de la entidad contra la que choca
 * @param every  ticks entre dos compases
 * @param mine   puntos suyos
 * @param theirs puntos del otro
 */
public record ClashPacket(State state, int foe, int color, int every, int beats, int mine, int theirs) implements CustomPacketPayload {

    /** READY y CALM: soltar ahora haría chocar, o ya no. GONE: se ha cortado sin ganador. */
    public enum State { READY, CALM, START, SCORE, WON, LOST, TIED, GONE }

    public static final Type<ClashPacket> TYPE = new Type<>(MyHunterXH.id("clash"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClashPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.state);
                buf.writeInt(p.foe);
                buf.writeInt(p.color);
                buf.writeVarInt(p.every);
                buf.writeVarInt(p.beats);
                buf.writeVarInt(p.mine);
                buf.writeVarInt(p.theirs);
            },
            buf -> new ClashPacket(buf.readEnum(State.class), buf.readInt(), buf.readInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

    /** Soltar ahora haría chocar con {@code foe}; con null, ya no. */
    public static ClashPacket hint(@Nullable LivingEntity foe) { return new ClashPacket(foe == null ? State.CALM : State.READY, foe == null ? 0 : foe.getId(), 0, 0, 0, 0, 0); }

    public static void handleClient(ClashPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> com.myhunterxh.client.clash.ClientClash.receive(payload));
    }

    @Override
    public Type<ClashPacket> type() { return TYPE; }
}
