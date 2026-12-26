package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.in.Unseen;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cliente -> servidor: activa una tecnica Hatsu aprendida (desde la rueda). */
public record ActivateHatsuPacket(String techniqueId) implements CustomPacketPayload {

    public static final Type<ActivateHatsuPacket> TYPE = new Type<>(MyHunterXH.id("activate_hatsu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActivateHatsuPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeUtf(p.techniqueId),
                    buf -> new ActivateHatsuPacket(buf.readUtf()));

    public static void handleServer(ActivateHatsuPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || com.myhunterxh.hatsu.clash.Clashes.holds(player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked()) return;

            HatsuTechnique tech = com.myhunterxh.hatsu.custom.HatsuLookup.resolve(cap, payload.techniqueId);
            if (tech == null || !cap.hasLearnedHatsu(payload.techniqueId)) return;

            if (com.myhunterxh.expedition.Vow.sleeps(cap, tech)) {
                player.displayClientMessage(Component.translatable(com.myhunterxh.expedition.Vow.why(cap)), true);
                return;
            }
            // Contrapartes del Hatsu propio: condiciones/juramentos que pueden bloquear el lanzamiento.
            if (tech instanceof com.myhunterxh.hatsu.custom.CustomHatsuTechnique cht) {
                String blk = com.myhunterxh.hatsu.custom.CustomHatsuCast.canCast(player, cap, cht);
                if (blk != null) { player.displayClientMessage(Component.translatable(blk), true); return; }
            }

            if (NenCombat.isLockedOut(cap)) {
                player.displayClientMessage(Component.translatable("nen.myhunterxh.fail.collapse", (cap.getCollapseLockout() + 19) / 20), true);
                return;
            }
            if (cap.getHatsuCooldown(payload.techniqueId) > 0) {
                int secs = (cap.getHatsuCooldown(payload.techniqueId) + 19) / 20;
                player.displayClientMessage(Component.translatable("nen.myhunterxh.fail.cooldown", secs), true);
                return;
            }
            int mastery = com.myhunterxh.hatsu.HatsuMastery.level(cap, payload.techniqueId);
            // El segundo toque no se cobra: el aura ya se pagó en el primero.
            boolean secondTap = com.myhunterxh.hatsu.TwoStep.isArmed(player, cap, payload.techniqueId);
            var innate = com.myhunterxh.nen.innate.Innate.boost(player, cap, tech);
            float cost = secondTap ? 0.0F : tech.realCost(cap) * innate.cost();
            if (cap.getCurrentAura() < cost) {
                player.displayClientMessage(Component.translatable("nen.myhunterxh.fail.aura"), true);
                return;
            }

            // Lanzar con el aura apagada o en Zetsu la enciende.
            com.myhunterxh.nen.technique.Stances.wake(player, cap);
            boolean executed, hidden = com.myhunterxh.nen.in.InHandler.hides(player, cap, tech, cost);
            HatsuTechnique.beginCast(com.myhunterxh.hatsu.HatsuMastery.damageMult(mastery)
                    * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.damageMult(cap, payload.techniqueId)
                    * HatsuTechnique.auraScale(cap.getMaxAura()) * innate.damage(), payload.techniqueId);
            HatsuTechnique.beginPrimeCheck(com.myhunterxh.hatsu.TwoStep.isArmed(player, cap, payload.techniqueId));
            try {
                executed = Unseen.during(hidden ? player : null, () -> tech.execute(player, cap));
            } finally {
                HatsuTechnique.endCast();
            }
            if (executed) {
                cap.consumeAura(cost, false);
                // Técnicas en dos tiempos ("en espera"): el toque de armado NO aplica cooldown todavía
                // (así el segundo toque no choca contra "En recarga"); solo el lanzamiento final lo hace.
                boolean primed = HatsuTechnique.consumePrimed() || tech.isPrimedAfterCast(player, cap);
                if (primed) {
                    // Preparada: ventana limitada para el 2º toque (ver TwoStep).
                    com.myhunterxh.hatsu.TwoStep.arm(player, cap, tech, HatsuTechnique.consumePrimedTarget());
                } else {
                    if (hidden) com.myhunterxh.nen.in.InHandler.spent(player, cap, tech);
                    // 2º toque (o técnica de un solo tiempo): se libera la espera y entra en cooldown.
                    if (payload.techniqueId.equals(cap.getPrimedHatsu())) com.myhunterxh.hatsu.TwoStep.disarm(player, cap);
                    if (tech.cooldownTicks() > 0) {
                        int cd = Math.max(1, Math.round(tech.cooldownTicks()
                                * com.myhunterxh.hatsu.HatsuMastery.cooldownMult(mastery)
                                * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.cooldownMult(cap, payload.techniqueId)));
                        cap.setHatsuCooldown(payload.techniqueId, cd);
                    }
                }
                com.myhunterxh.hatsu.HatsuMastery.used(player, cap, tech);
                if (!primed) com.myhunterxh.nen.system.HunterAttributes.onHatsuCast(player, cap, cost);
                com.myhunterxh.nen.innate.Innate.afterCast(player, cap, innate);
                com.myhunterxh.nen.system.NenXp.grantFromHatsu(cap);
                if (!"nen_copy".equals(payload.techniqueId)) cap.setLastHatsu(payload.techniqueId);
                if (tech instanceof com.myhunterxh.hatsu.custom.CustomHatsuTechnique cht2) {
                    com.myhunterxh.hatsu.custom.CustomHatsuCast.onCast(player, cap, cht2);
                }
                NenCapabilityProvider.sync(player);
                Unseen.by(hidden ? player : null, () -> {
                    com.myhunterxh.hatsu.CastAnim.release(player, tech);
                    com.myhunterxh.hatsu.CastAnim.voice(player, tech);
                });
            }
        });
    }

    @Override
    public Type<ActivateHatsuPacket> type() {
        return TYPE;
    }
}
