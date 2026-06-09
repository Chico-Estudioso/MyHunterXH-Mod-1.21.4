package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Cliente -> servidor: fija la barra de combate (loadout) de Hatsus. La lista lleva un id
 * por ranura ("" = vacia). El servidor solo acepta ids realmente aprendidos; el resto se
 * vacian. Luego sincroniza para que el cliente pinte la barra real.
 */
public record SetLoadoutPacket(List<String> ids) implements CustomPacketPayload {

    public static final Type<SetLoadoutPacket> TYPE = new Type<>(MyHunterXH.id("set_loadout"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetLoadoutPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeVarInt(p.ids.size());
                        for (String id : p.ids) buf.writeUtf(id);
                    },
                    buf -> {
                        int n = buf.readVarInt();
                        List<String> list = new ArrayList<>(n);
                        for (int i = 0; i < n; i++) list.add(buf.readUtf());
                        return new SetLoadoutPacket(list);
                    });

    public static void handleServer(SetLoadoutPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;

            List<String> clean = new ArrayList<>();
            for (String id : payload.ids) {
                clean.add((id != null && !id.isEmpty() && cap.hasLearnedHatsu(id)) ? id : "");
            }
            cap.setEquippedHatsus(clean);
            NenCapabilityProvider.sync(player);
        });
    }

    @Override
    public Type<SetLoadoutPacket> type() {
        return TYPE;
    }
}
