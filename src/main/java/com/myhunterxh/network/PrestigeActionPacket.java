package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.prestige.PrestigeGear;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: lo que se hace con el Equipo del Cazador y la ofrenda. El servidor comprueba que se pueda. */
public record PrestigeActionPacket(Kind kind, String arg) implements CustomPacketPayload {

    public enum Kind {
        /** Ofrecer una pieza (su nombre, {@code Offering.idOf}). */
        OFFER,
        /** Fabricar un objeto, o encenderlo y apagarlo. */
        CRAFT, SWITCH,
        /** Abrir el zurrón, o una de las mesas del bolsillo ("mesa" o "cofre"). */
        POUCH, POCKET,
        /** Guardar el sitio de ahora en un hueco de la baliza, o viajar a él. */
        BEACON_SAVE, BEACON_GO,
        /** Cambiar a otra barra de Hatsus: su número, o vacío para la siguiente. */
        LOADOUT,
        /** El segundo salto de las botas. */
        JUMP,
        /** Recuperar los puntos de ficha. */
        POINTS,
        /** Ponerse o quitarse algo del espejo. */
        WEAR
    }

    public static final Type<PrestigeActionPacket> TYPE = new Type<>(MyHunterXH.id("prestige_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PrestigeActionPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.kind);
                buf.writeUtf(p.arg, 128);
            },
            buf -> new PrestigeActionPacket(buf.readEnum(Kind.class), buf.readUtf(128)));

    public static void handleServer(PrestigeActionPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer p) PrestigeGear.act(p, payload.kind, payload.arg);
        });
    }

    @Override
    public Type<PrestigeActionPacket> type() { return TYPE; }
}
