package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.RivalSheet;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Servidor -> cliente: fichas de rivales. Con {@code entityId} = {@link #BOOK} son todos los del Bestiario, para la
 * pestaña Comparar; si no, es lo que Gyo está leyendo de esa entidad ahora mismo.
 */
public record RivalSheetsPacket(int entityId, List<RivalSheet> sheets) implements CustomPacketPayload {

    public static final int BOOK = -1;

    public static final Type<RivalSheetsPacket> TYPE = new Type<>(MyHunterXH.id("rival_sheets"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RivalSheetsPacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeInt(p.entityId);
                buf.writeVarInt(p.sheets.size());
                for (RivalSheet s : p.sheets) RivalSheet.CODEC.encode(buf, s);
            },
            buf -> {
                int id = buf.readInt();
                int n = buf.readVarInt();
                List<RivalSheet> sheets = new ArrayList<>(n);
                for (int i = 0; i < n; i++) sheets.add(RivalSheet.CODEC.decode(buf));
                return new RivalSheetsPacket(id, sheets);
            });

    public static void handleClient(RivalSheetsPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientNenData.applyRivals(payload));
    }

    @Override
    public Type<RivalSheetsPacket> type() { return TYPE; }
}
