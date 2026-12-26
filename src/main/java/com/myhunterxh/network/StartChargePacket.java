package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hatsu.CastAnim;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: empieza a cargar una técnica. El servidor pone el reloj en marcha y enseña la postura a los demás;
 * el lanzamiento llega después con {@link ChargedHatsuPacket}, o {@link StopCastPacket} si se cancela.
 */
public record StartChargePacket(String techniqueId) implements CustomPacketPayload {

    public static final Type<StartChargePacket> TYPE = new Type<>(MyHunterXH.id("start_charge"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StartChargePacket> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeUtf(p.techniqueId), buf -> new StartChargePacket(buf.readUtf()));

    public static void handleServer(StartChargePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || com.myhunterxh.hatsu.clash.Clashes.holds(player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked() || NenCombat.isLockedOut(cap)) return;
            HatsuTechnique tech = HatsuLookup.resolve(cap, payload.techniqueId);
            if (tech == null || tech.castMode() != HatsuCastMode.CHARGE || !cap.hasLearnedHatsu(payload.techniqueId)
                    || cap.getHatsuCooldown(payload.techniqueId) > 0) return;
            CastAnim.beginCharge(player, tech);
        });
    }

    @Override
    public Type<StartChargePacket> type() { return TYPE; }
}
