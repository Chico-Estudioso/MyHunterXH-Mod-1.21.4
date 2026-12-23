package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Servidor -> cliente: fija (o limpia) el objetivo de la brújula del GPS del teléfono.
 * {@code clear=true} la cancela; si no, {@code target} es la posición a la que apunta el HUD.
 */
public record GpsTargetPacket(BlockPos target, boolean clear, String label) implements CustomPacketPayload {

    public static final Type<GpsTargetPacket> TYPE = new Type<>(MyHunterXH.id("gps_target"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GpsTargetPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBlockPos(p.target == null ? BlockPos.ZERO : p.target);
                buf.writeBoolean(p.clear);
                buf.writeUtf(p.label == null ? "" : p.label, 64);
            },
            buf -> new GpsTargetPacket(buf.readBlockPos(), buf.readBoolean(), buf.readUtf(64)));

    public static void handleClient(GpsTargetPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (payload.clear) ClientNenData.clearGpsTarget();
            // Puede llegar un texto o una clave de traducción; un texto sin clave se queda igual.
            else ClientNenData.setGpsTarget(payload.target,
                    net.minecraft.network.chat.Component.translatable(payload.label).getString());
        });
    }

    @Override
    public Type<GpsTargetPacket> type() { return TYPE; }
}
