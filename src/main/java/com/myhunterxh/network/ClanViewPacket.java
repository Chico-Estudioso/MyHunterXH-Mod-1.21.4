package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import com.myhunterxh.company.Clan;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: el clan entero, para su pantalla.
 *
 * @param mode  qué hacer con él
 * @param focus a quién enseñar primero, si se abre
 * @param at    el estandarte, si se va a fundar
 * @param note  lo que ha contestado el servidor, o vacío
 */
public record ClanViewPacket(Mode mode, CompoundTag clan, String focus, BlockPos at, Component note) implements CustomPacketPayload {

    public enum Mode { REFRESH, OPEN, FOUND, SHUT }

    public static final Type<ClanViewPacket> TYPE = new Type<>(MyHunterXH.id("clan_view"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClanViewPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.mode);
                buf.writeNbt(p.clan);
                buf.writeUtf(p.focus, 64);
                buf.writeBlockPos(p.at);
                ComponentSerialization.STREAM_CODEC.encode(buf, p.note);
            },
            buf -> {
                Mode mode = buf.readEnum(Mode.class);
                CompoundTag clan = buf.readNbt();
                return new ClanViewPacket(mode, clan == null ? new CompoundTag() : clan, buf.readUtf(64), buf.readBlockPos(),
                        ComponentSerialization.STREAM_CODEC.decode(buf));
            });

    public static void open(ServerPlayer p, Clan clan, String focus) { send(p, Mode.OPEN, clan.save(), focus, BlockPos.ZERO, CommonComponents.EMPTY); }

    public static void refresh(ServerPlayer p, Clan clan, Component note) { send(p, Mode.REFRESH, clan.save(), "", BlockPos.ZERO, note); }

    /** La pantalla de fundar. {@code no}: por qué no se puede, o vacío. */
    public static void found(ServerPlayer p, BlockPos at, Component no) { send(p, Mode.FOUND, new CompoundTag(), "", at, no); }

    /** Cierra la pantalla: empieza algo en el mundo. */
    public static void shut(ServerPlayer p) { send(p, Mode.SHUT, new CompoundTag(), "", BlockPos.ZERO, CommonComponents.EMPTY); }

    private static void send(ServerPlayer p, Mode mode, CompoundTag clan, String focus, BlockPos at, Component note) {
        PacketDistributor.sendToPlayer(p, new ClanViewPacket(mode, clan, focus, at, note));
    }

    public static void handleClient(ClanViewPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.clan(payload));
    }

    @Override
    public Type<ClanViewPacket> type() { return TYPE; }
}
