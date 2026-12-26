package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.clash.Clashes;
import com.myhunterxh.nen.NenType;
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

import java.util.function.BooleanSupplier;

/**
 * Cliente -> servidor: lanza una tecnica Hatsu CARGADA. {@code chargeTicks} es cuanto tiempo
 * se mantuvo pulsada; el servidor deriva la fraccion de carga (0..1), el coste de aura
 * (mas carga, mas aura) y el efecto escalado. Si no llega el aura para la carga pedida, se
 * recorta a lo que el jugador pueda pagar (sin fallar). Validacion completa server-side.
 */
public record ChargedHatsuPacket(String techniqueId, int chargeTicks) implements CustomPacketPayload {

    public static final Type<ChargedHatsuPacket> TYPE = new Type<>(MyHunterXH.id("charged_hatsu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChargedHatsuPacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> { buf.writeUtf(p.techniqueId); buf.writeVarInt(p.chargeTicks); },
                    buf -> new ChargedHatsuPacket(buf.readUtf(), buf.readVarInt()));

    public static void handleServer(ChargedHatsuPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            INenCapability cap = NenCapabilityProvider.get(player);
            if (!cap.isNenUnlocked() || Clashes.holds(player)) return;

            // Se cierra la carga pase lo que pase: si algo de lo de abajo la rechaza, el cuerpo vuelve a su sitio.
            int charged = com.myhunterxh.hatsu.CastAnim.endCharge(player, payload.techniqueId, payload.chargeTicks);
            if (!launch(player, cap, payload.techniqueId, charged)) com.myhunterxh.hatsu.CastAnim.stop(player);
        });
    }

    /** Suelta ya lo que esté cargando: otra persona ha soltado lo suyo y van a chocar. */
    public static void release(ServerPlayer player) {
        String id = com.myhunterxh.hatsu.CastAnim.charging(player);
        int charged = com.myhunterxh.hatsu.CastAnim.endCharge(player, id, Integer.MAX_VALUE);
        if (!launch(player, NenCapabilityProvider.get(player), id, charged)) com.myhunterxh.hatsu.CastAnim.stop(player);
    }

    /** True si se intentó: false cuando algo impide siquiera lanzarla. */
    private static boolean launch(ServerPlayer player, INenCapability cap, String techniqueId, int chargeTicks) {
        HatsuTechnique tech = com.myhunterxh.hatsu.custom.HatsuLookup.resolve(cap, techniqueId);
        if (tech == null || !cap.hasLearnedHatsu(techniqueId)) return false;
        if (NenCombat.isLockedOut(cap)) {
            player.displayClientMessage(Component.translatable("nen.myhunterxh.fail.collapse", (cap.getCollapseLockout() + 19) / 20), true);
            return false;
        }
        if (cap.getHatsuCooldown(techniqueId) > 0) return false;

        if (com.myhunterxh.expedition.Vow.sleeps(cap, tech)) {
            player.displayClientMessage(Component.translatable(com.myhunterxh.expedition.Vow.why(cap)), true);
            return false;
        }
        if (tech instanceof com.myhunterxh.hatsu.custom.CustomHatsuTechnique cht) {
            String blk = com.myhunterxh.hatsu.custom.CustomHatsuCast.canCast(player, cap, cht);
            if (blk != null) { player.displayClientMessage(Component.translatable(blk), true); return false; }
        }

        NenType type = cap.getNenType();
        int maxTicks = tech.maxChargeTicks();
        float pct = maxTicks > 0
                ? Math.max(0.0F, Math.min(1.0F, chargeTicks / (float) maxTicks))
                : 0.0F;

        int mastery = com.myhunterxh.hatsu.HatsuMastery.level(cap, techniqueId);
        var innate = com.myhunterxh.nen.innate.Innate.boost(player, cap, tech);
        float cm = com.myhunterxh.hatsu.HatsuMastery.costMult(cap, techniqueId)
                * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.auraMult(cap, techniqueId)
                * com.myhunterxh.nen.system.HunterAttributes.hatsuCostMult(cap)
                * com.myhunterxh.quimera.Preps.costMult(cap, tech.type())
                * innate.cost();

        float base = tech.costFor(type) * cm;
        float aura = cap.getCurrentAura();
        if (aura < base) {
            player.displayClientMessage(Component.translatable("nen.myhunterxh.fail.aura"), true);
            return false;
        }
        // Recorta la carga a lo que el aura permita pagar.
        float cost = tech.chargedCostFor(type, pct) * cm;
        if (cost > aura) {
            float mult = NenConfig.COMMON.hatsuChargeCostMult.get().floatValue();
            if (mult > 0.0F && base > 0.0F) {
                pct = Math.max(0.0F, Math.min(pct, (aura / base - 1.0F) / mult));
            } else {
                pct = 0.0F;
            }
            cost = tech.chargedCostFor(type, pct) * cm;
        }

        com.myhunterxh.nen.technique.Stances.wake(player, cap);
        boolean hidden = com.myhunterxh.nen.in.InHandler.hides(player, cap, tech, cost);
        float power = pct;
        // Lo que hace la técnica. Si choca con otra espera a ganar, así que lleva consigo todo lo que hace falta para salir más tarde.
        BooleanSupplier land = () -> {
            HatsuTechnique.beginCast(com.myhunterxh.hatsu.HatsuMastery.damageMult(mastery)
                    * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.damageMult(cap, techniqueId)
                    * HatsuTechnique.auraScale(cap.getMaxAura()) * innate.damage(), techniqueId);
            HatsuTechnique.beginPrimeCheck(com.myhunterxh.hatsu.TwoStep.isArmed(player, cap, techniqueId));
            try {
                return Unseen.during(hidden ? player : null, () -> tech.executeCharged(player, cap, power));
            } finally {
                HatsuTechnique.endCast();
            }
        };
        // Lo escondido no choca: no lo han visto venir.
        boolean clashed = !hidden && Clashes.begin(player, tech, power, land);
        if (clashed || land.getAsBoolean()) {
            cap.consumeAura(cost, false);
            // Técnicas en dos tiempos ("en espera"): el toque de armado no aplica cooldown todavía.
            boolean primed = !clashed && (HatsuTechnique.consumePrimed() || tech.isPrimedAfterCast(player, cap));
            if (primed) {
                com.myhunterxh.hatsu.TwoStep.arm(player, cap, tech, HatsuTechnique.consumePrimedTarget());
            } else {
                if (hidden) com.myhunterxh.nen.in.InHandler.spent(player, cap, tech);
                if (techniqueId.equals(cap.getPrimedHatsu())) com.myhunterxh.hatsu.TwoStep.disarm(player, cap);
                if (tech.cooldownTicks() > 0) {
                    int cd = Math.max(1, Math.round(tech.cooldownTicks()
                            * com.myhunterxh.hatsu.HatsuMastery.cooldownMult(mastery)
                            * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.cooldownMult(cap, techniqueId)));
                    cap.setHatsuCooldown(techniqueId, cd);
                }
            }
            com.myhunterxh.hatsu.HatsuMastery.used(player, cap, tech);
            if (!primed) com.myhunterxh.nen.system.HunterAttributes.onHatsuCast(player, cap, cost);
            com.myhunterxh.nen.innate.Innate.afterCast(player, cap, innate);
            com.myhunterxh.nen.system.NenXp.grantFromHatsu(cap);
            if (!"nen_copy".equals(techniqueId)) cap.setLastHatsu(techniqueId);
            if (tech instanceof com.myhunterxh.hatsu.custom.CustomHatsuTechnique cht2) {
                com.myhunterxh.hatsu.custom.CustomHatsuCast.onCast(player, cap, cht2);
            }
            NenCapabilityProvider.sync(player);
            if (clashed) return true; // la postura y la voz son cosa del choque
            Unseen.by(hidden ? player : null, () -> com.myhunterxh.hatsu.CastAnim.voice(player, tech));
        }
        // Al aire también se ve el gesto: sin objetivo no cuesta aura, pero no se queda en nada.
        Unseen.by(hidden ? player : null, () -> com.myhunterxh.hatsu.CastAnim.release(player, tech));
        return true;
    }

    @Override
    public Type<ChargedHatsuPacket> type() {
        return TYPE;
    }
}
