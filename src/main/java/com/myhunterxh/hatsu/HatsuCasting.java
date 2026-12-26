package com.myhunterxh.hatsu;

import com.myhunterxh.nen.in.InHandler;
import com.myhunterxh.nen.in.Unseen;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.function.BooleanSupplier;

/**
 * Maquina de estados de casteo en servidor (adaptacion de la logica de "casting" de Iron's
 * Spells &amp; Spellbooks al sistema de Nen). Procesa, tick a tick, las tecnicas CANALIZADAS y
 * con TIEMPO DE CONJURO que el jugador tiene activas. Las tecnicas INSTANT/CHARGE no pasan por
 * aqui (se resuelven en sus paquetes). El estado vive en la capability ({@code castingHatsu} +
 * {@code castProgress}); este servicio es la unica autoridad sobre el efecto y el aura.
 */
public final class HatsuCasting {

    /** Ticks que salen gratis al canalizar algo dominado del todo. */
    private static final int FREE_CHANNEL = 60;

    private HatsuCasting() {}

    /** Avanza el casteo en curso del jugador (llamar cada tick del servidor). */
    public static void serverTick(ServerPlayer player, INenCapability cap) {
        rootIfSniper(player, cap);
        String id = cap.getCastingHatsu();
        if (id.isEmpty()) return;

        HatsuTechnique tech = com.myhunterxh.hatsu.custom.HatsuLookup.resolve(cap, id);
        if (tech == null) { clear(cap); return; }
        if (NenCombat.isLockedOut(cap)) { cancel(player, cap, tech); return; }

        int elapsed = cap.getCastProgress();

        switch (tech.castMode()) {
            case CHANNELED -> {
                boolean hidden = InHandler.hidesHeld(player, cap, tech, elapsed);
                float cost = channelCost(cap, tech) * com.myhunterxh.nen.innate.Innate.costMult(player, cap, tech) * (hidden ? InHandler.costMult() : 1.0F);
                if (cap.getCurrentAura() < cost) { endChannel(player, cap, tech, elapsed); return; }
                if (cost > 0.0F) cap.consumeAura(cost, false);
                boolean keepGoing;
                HatsuTechnique.beginCast(HatsuTechnique.powerOf(cap, tech)
                        * com.myhunterxh.nen.innate.Innate.damageMult(player, cap, tech), tech.id()); // canalizada pega con lo mismo que las demás
                try {
                    keepGoing = Unseen.during(hidden ? player : null, () -> tech.onChannelTick(player, cap, elapsed));
                } finally {
                    HatsuTechnique.endCast();
                }
                int next = elapsed + 1;
                cap.setCastProgress(next);
                int max = tech.maxChannelTicks();
                // Si no había nada que hacer al empezar (nadie a quien curar), no cuenta como usada.
                if (!keepGoing || (max > 0 && next >= max)) endChannel(player, cap, tech, keepGoing || elapsed > 0 ? next : 0);
            }
            case CAST_TIME -> {
                tech.onCastTick(player, cap, elapsed);
                int total = Math.max(1, tech.castTimeTicks());
                int next = elapsed + 1;
                if (next >= total) complete(player, cap, tech);
                else cap.setCastProgress(next);
            }
            default -> clear(cap); // INSTANT/CHARGE no deberian estar aqui
        }
    }

    /** Aura por tick al canalizar, con la maestría, las mejoras del Árbol y el Control. */
    private static float channelCost(INenCapability cap, HatsuTechnique tech) {
        // Dominada del todo, lo que sale gratis es el principio y no la canalización entera.
        boolean paid = !HatsuMastery.isFree(cap, tech.id()) || cap.getCastProgress() >= FREE_CHANNEL;
        return Math.max(0.0F, tech.channelCostPerTick(cap.getNenType()))
                * (paid ? HatsuMastery.costMult(HatsuMastery.level(cap, tech.id())) : 0)
                * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.auraMult(cap, tech.id())
                * com.myhunterxh.nen.system.HunterAttributes.hatsuCostMult(cap)
                * com.myhunterxh.quimera.Preps.costMult(cap, tech.type());
    }

    /** El jugador suelta la tecla: termina la canalizacion o cancela el conjuro en curso. */
    public static void release(ServerPlayer player, INenCapability cap) {
        String id = cap.getCastingHatsu();
        if (id.isEmpty()) return;
        HatsuTechnique tech = com.myhunterxh.hatsu.custom.HatsuLookup.resolve(cap, id);
        if (tech == null) { clear(cap); return; }
        if (tech.castMode() == HatsuCastMode.CHANNELED) {
            endChannel(player, cap, tech, cap.getCastProgress());
        } else {
            cancel(player, cap, tech); // CAST_TIME soltado antes de completarse = cancelado
        }
    }

    // ── Finalizaciones ────────────────────────────────────────────────────────

    /** Dispara el efecto de una tecnica con TIEMPO DE CONJURO al completarse. */
    private static void complete(ServerPlayer player, INenCapability cap, HatsuTechnique tech) {
        NenType type = cap.getNenType();
        int mastery = HatsuMastery.level(cap, tech.id());
        var innate = com.myhunterxh.nen.innate.Innate.boost(player, cap, tech);
        float cost = tech.realCost(cap) * innate.cost();
        boolean executed = false, clashed = false, hidden = cap.getCurrentAura() >= cost && InHandler.hides(player, cap, tech, cost);

        if (cap.getCurrentAura() >= cost) {
            BooleanSupplier land = () -> {
                HatsuTechnique.beginCast(HatsuMastery.damageMult(mastery)
                        * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.damageMult(cap, tech.id())
                        * HatsuTechnique.auraScale(cap.getMaxAura()) * innate.damage(), tech.id());
                HatsuTechnique.beginPrimeCheck(com.myhunterxh.hatsu.TwoStep.isArmed(player, cap, tech.id()));
                try {
                    return Unseen.during(hidden ? player : null, () -> tech.execute(player, cap));
                } finally {
                    HatsuTechnique.endCast();
                }
            };
            clashed = !hidden && com.myhunterxh.hatsu.clash.Clashes.begin(player, tech, 1.0F, land);
            executed = clashed || land.getAsBoolean();
            if (executed) {
                cap.consumeAura(cost, false);
                // Técnicas en dos tiempos ("en espera"): el toque de armado no aplica cooldown todavía.
                boolean primed = !clashed && (HatsuTechnique.consumePrimed() || tech.isPrimedAfterCast(player, cap));
                if (primed) {
                    TwoStep.arm(player, cap, tech, HatsuTechnique.consumePrimedTarget());
                } else {
                    if (hidden) InHandler.spent(player, cap, tech);
                    if (tech.id().equals(cap.getPrimedHatsu())) TwoStep.disarm(player, cap);
                    applyCooldown(cap, tech, mastery);
                }
                reward(player, cap, tech);
                if (!primed) com.myhunterxh.nen.system.HunterAttributes.onHatsuCast(player, cap, cost);
                com.myhunterxh.nen.innate.Innate.afterCast(player, cap, innate);
                payOaths(player, cap, tech);
            }
        }
        if (clashed) { /* la postura y la voz son cosa del choque */
        } else if (executed) {
            Unseen.by(hidden ? player : null, () -> {
                CastAnim.release(player, tech);
                CastAnim.voice(player, tech);
            });
        } else CastAnim.stop(player);
        clear(cap);
        NenCapabilityProvider.sync(player);
    }

    /** Termina la canalizacion: hook de fin, cooldown y recompensa de uso. */
    private static void endChannel(ServerPlayer player, INenCapability cap, HatsuTechnique tech, int total) {
        tech.onChannelEnd(player, cap, total);
        if (total > 0) {
            applyCooldown(cap, tech, HatsuMastery.level(cap, tech.id()));
            com.myhunterxh.nen.system.HunterAttributes.onHatsuCast(player, cap,
                    channelCost(cap, tech) * total);
            reward(player, cap, tech);
            if (total >= NenConfig.COMMON.customChannelPulse.get()) payOaths(player, cap, tech); // antes no ha salido nada
        }
        CastAnim.stop(player);
        clear(cap);
        NenCapabilityProvider.sync(player);
    }

    /** Las contrapartes de un Hatsu propio se pagan igual se lance como se lance. Después de poner la recarga. */
    private static void payOaths(ServerPlayer player, INenCapability cap, HatsuTechnique tech) {
        if (tech instanceof com.myhunterxh.hatsu.custom.CustomHatsuTechnique own) {
            com.myhunterxh.hatsu.custom.CustomHatsuCast.onCast(player, cap, own);
        }
    }

    /** Cancela el casteo sin efecto ni cooldown (interrumpido). */
    private static void cancel(ServerPlayer player, INenCapability cap, HatsuTechnique tech) {
        CastAnim.stop(player);
        clear(cap);
        NenCapabilityProvider.sync(player);
    }

    private static void applyCooldown(INenCapability cap, HatsuTechnique tech, int mastery) {
        if (tech.cooldownTicks() > 0) {
            int cd = Math.max(1, Math.round(tech.cooldownTicks() * HatsuMastery.cooldownMult(mastery)
                    * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.cooldownMult(cap, tech.id())));
            cap.setHatsuCooldown(tech.id(), cd);
        }
    }

    private static void reward(ServerPlayer player, INenCapability cap, HatsuTechnique tech) {
        HatsuMastery.used(player, cap, tech);
        com.myhunterxh.nen.system.NenXp.grantFromHatsu(cap);
        if (!"nen_copy".equals(tech.id())) cap.setLastHatsu(tech.id());
    }

    /**
     * Si lo que prepara (cargando, conjurando o canalizando) es un Hatsu propio con la contraparte <b>Francotirador</b>, lo
     * inmoviliza: lentitud extrema y velocidad horizontal a cero cada tick. Con Control 90 ya puede moverse.
     */
    private static void rootIfSniper(ServerPlayer player, INenCapability cap) {
        String id = cap.getCastingHatsu().isEmpty() ? CastAnim.charging(player) : cap.getCastingHatsu();
        if (id.isEmpty() || com.myhunterxh.nen.system.HunterAttributes.has(cap, com.myhunterxh.nen.HunterAttribute.CONTROL, 3)) return;
        if (com.myhunterxh.hatsu.custom.HatsuLookup.resolve(cap, id) instanceof com.myhunterxh.hatsu.custom.CustomHatsuTechnique cht
                && cht.data().counterparts().contains(com.myhunterxh.hatsu.custom.Counterpart.SNIPER)) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 6, 10, false, false));
            Vec3 m = player.getDeltaMovement();
            player.setDeltaMovement(0.0, m.y, 0.0);
            player.hurtMarked = true;
        }
    }

    private static void clear(INenCapability cap) {
        InHandler.endHeld(cap);
        cap.setCastingHatsu("");
        cap.setCastProgress(0);
    }
}
