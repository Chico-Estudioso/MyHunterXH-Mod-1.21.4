package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: inicia el casteo de una tecnica CANALIZADA o con TIEMPO DE CONJURO. El
 * servidor solo marca el estado de casteo (id + progreso 0); el efecto y el consumo de aura los
 * procesa {@link com.myhunterxh.hatsu.HatsuCasting} tick a tick. Validacion completa server-side.
 */
public record StartCastPacket(String techniqueId) implements CustomPacketPayload {

    public static final Type<StartCastPacket> TYPE = new Type<>(MyHunterXH.id("start_cast"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StartCastPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeUtf(p.techniqueId),
                    buf -> new StartCastPacket(buf.readUtf()));

    public static void handleServer(StartCastPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || com.myhunterxh.hatsu.clash.Clashes.holds(player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;

            HatsuTechnique tech = com.myhunterxh.hatsu.custom.HatsuLookup.resolve(cap, payload.techniqueId);
            if (tech == null || !cap.hasLearnedHatsu(payload.techniqueId)) return;

            HatsuCastMode mode = tech.castMode();
            if (mode != HatsuCastMode.CHANNELED && mode != HatsuCastMode.CAST_TIME) return;

            if (com.myhunterxh.expedition.Vow.sleeps(cap, tech)) {
                player.displayClientMessage(Component.translatable(com.myhunterxh.expedition.Vow.why(cap)), true);
                return;
            }
            if (tech instanceof com.myhunterxh.hatsu.custom.CustomHatsuTechnique cht) {
                String blk = com.myhunterxh.hatsu.custom.CustomHatsuCast.canCast(player, cap, cht);
                if (blk != null) { player.displayClientMessage(Component.translatable(blk), true); return; }
            }

            if (NenCombat.isLockedOut(cap)) {
                player.displayClientMessage(Component.translatable("nen.myhunterxh.fail.collapse", (cap.getCollapseLockout() + 19) / 20), true);
                return;
            }
            if (cap.getHatsuCooldown(payload.techniqueId) > 0) return;
            if (cap.getCurrentAura() <= 0.0F) {
                player.displayClientMessage(Component.translatable("nen.myhunterxh.fail.aura"), true);
                return;
            }
            // Ya casteando algo: ignora (el cliente envia un unico inicio por pulsacion).
            if (!cap.getCastingHatsu().isEmpty()) return;

            com.myhunterxh.nen.technique.Stances.wake(player, cap);
            cap.setCastingHatsu(payload.techniqueId);
            cap.setCastProgress(0);
            if (mode == HatsuCastMode.CHANNELED) com.myhunterxh.hatsu.CastAnim.channel(player, tech);
            else com.myhunterxh.hatsu.CastAnim.cast(player, tech, tech.castTimeTicks());
        });
    }

    @Override
    public Type<StartCastPacket> type() {
        return TYPE;
    }
}
