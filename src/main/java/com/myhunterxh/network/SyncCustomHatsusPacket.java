package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.hatsu.custom.CustomHatsuData;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Servidor -> cliente: sincroniza los <b>Hatsus propios</b> del jugador (id -> código exportado). El
 * cliente los necesita para construir la técnica (y saber su {@code castMode}) al equiparla/lanzarla.
 * Se envía junto a la sincronización principal.
 */
public record SyncCustomHatsusPacket(Map<String, String> entries, int slots) implements CustomPacketPayload {

    public static final Type<SyncCustomHatsusPacket> TYPE = new Type<>(MyHunterXH.id("sync_custom_hatsus"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncCustomHatsusPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeVarInt(p.entries.size());
                        p.entries.forEach((id, code) -> { buf.writeUtf(id); buf.writeUtf(code); });
                        buf.writeVarInt(p.slots);
                    },
                    buf -> {
                        int n = buf.readVarInt();
                        Map<String, String> m = new LinkedHashMap<>();
                        for (int i = 0; i < n; i++) {
                            String id = buf.readUtf();
                            String code = buf.readUtf();
                            m.put(id, code);
                        }
                        return new SyncCustomHatsusPacket(m, buf.readVarInt());
                    });

    /** Construye el paquete a partir del mapa de definiciones del jugador. */
    public static SyncCustomHatsusPacket of(INenCapability cap) {
        Map<String, String> m = new LinkedHashMap<>();
        cap.getCustomHatsus().forEach((id, data) -> m.put(id, data.export()));
        return new SyncCustomHatsusPacket(m, cap.getCustomHatsuSlots());
    }

    public static void handleClient(SyncCustomHatsusPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            INenCapability cap = ClientNenData.localPlayer();
            if (cap == null) return;
            cap.setCustomHatsuSlots(payload.slots);
            cap.getCustomHatsus().clear();
            payload.entries.forEach((id, code) -> {
                CustomHatsuData data = CustomHatsuData.importFrom(code);
                if (data != null) cap.setCustomHatsu(id, data);
            });
        });
    }

    @Override
    public Type<SyncCustomHatsusPacket> type() { return TYPE; }
}
