package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientScreenOpener;
import com.myhunterxh.nen.NenType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Paquete servidor -> cliente: abre la pantalla de revelacion del tipo de Nen con el
 * tipo que el servidor ha determinado en la prueba de la Copa con Hoja. Es el servidor
 * quien decide el tipo (la asignacion aleatoria), por lo que el cliente recibe aqui el
 * resultado ya resuelto en lugar de leerlo de su capability (que aun podria estar
 * desactualizada en el instante del clic).
 */
public record OpenNenRevealPacket(String nenType) implements CustomPacketPayload {

    public static final Type<OpenNenRevealPacket> TYPE =
            new Type<>(MyHunterXH.id("open_nen_reveal"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenNenRevealPacket> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, OpenNenRevealPacket::nenType,
                    OpenNenRevealPacket::new);

    public static void handleClient(OpenNenRevealPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientScreenOpener.openReveal(NenType.byName(payload.nenType())));
    }

    @Override
    public Type<OpenNenRevealPacket> type() {
        return TYPE;
    }
}
