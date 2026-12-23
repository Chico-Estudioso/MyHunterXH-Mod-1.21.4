package com.myhunterxh.hatsu;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Maquina de estados de casteo en servidor (adaptacion de la logica de "casting" de Iron's
 * Spells &amp; Spellbooks al sistema de Nen). Procesa, tick a tick, las tecnicas CANALIZADAS y
 * con TIEMPO DE CONJURO que el jugador tiene activas. Las tecnicas INSTANT/CHARGE no pasan por
 * aqui (se resuelven en sus paquetes). El estado vive en la capability ({@code castingHatsu} +
 * {@code castProgress}); este servicio es la unica autoridad sobre el efecto y el aura.
 */
public final class HatsuCasting {

    private HatsuCasting() {}

    /** Avanza el casteo en curso del jugador (llamar cada tick del servidor). */
    public static void serverTick(ServerPlayer player, INenCapability cap) {
        String id = cap.getCastingHatsu();
        if (id.isEmpty()) return;

        HatsuTechnique tech = com.myhunterxh.hatsu.custom.HatsuLookup.resolve(cap, id);
        if (tech == null) { clear(cap); return; }
        if (NenCombat.isLockedOut(cap)) { cancel(player, cap, tech); return; }

        NenType type = cap.getNenType();
        int elapsed = cap.getCastProgress();

        // Francotirador: te clava en el sitio mientras apuntas (canalizas / conjuras).
        // Control 90: ya puede moverse mientras tanto.
        if (!com.myhunterxh.nen.system.HunterAttributes.has(cap, com.myhunterxh.nen.HunterAttribute.CONTROL, 3)) {
            rootIfSniper(player, tech);
        }

        switch (tech.castMode()) {
            case CHANNELED -> {
                float cost = Math.max(0.0F, tech.channelCostPerTick(type))
                        * com.myhunterxh.nen.system.HunterAttributes.hatsuCostMult(cap);
                if (cap.getCurrentAura() < cost) { endChannel(player, cap, tech, elapsed); return; }
                if (cost > 0.0F) cap.consumeAura(cost, false);
                boolean keepGoing = tech.onChannelTick(player, cap, elapsed);
                // Orbe de poder en el puño mientras se canaliza (sube y se mantiene).
                if (elapsed % 3 == 0) {
                    NenFlavor.concentrationOrb(player, type.getColor(), Math.min(1.0F, elapsed / 20.0F));
                }
                int next = elapsed + 1;
                cap.setCastProgress(next);
                int max = tech.maxChannelTicks();
                if (!keepGoing || (max > 0 && next >= max)) endChannel(player, cap, tech, next);
            }
            case CAST_TIME -> {
                tech.onCastTick(player, cap, elapsed);
                int total = Math.max(1, tech.castTimeTicks());
                // Orbe de poder en el puño que crece según avanza el conjuro.
                if (elapsed % 3 == 0) {
                    NenFlavor.concentrationOrb(player, type.getColor(), (float) elapsed / total);
                }
                int next = elapsed + 1;
                if (next >= total) complete(player, cap, tech);
                else cap.setCastProgress(next);
            }
            default -> clear(cap); // INSTANT/CHARGE no deberian estar aqui
        }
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
        int usesBefore = cap.getAbilityUsage(tech.id());
        int mastery = HatsuMastery.level(usesBefore);
        float cost = tech.realCost(cap);

        if (cap.getCurrentAura() >= cost) {
            boolean executed;
            HatsuTechnique.beginCast(HatsuMastery.damageMult(mastery)
                    * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.damageMult(cap, tech.id())
                    * HatsuTechnique.auraScale(cap.getMaxAura()));
            HatsuTechnique.beginPrimeCheck(com.myhunterxh.hatsu.TwoStep.isArmed(player, cap, tech.id()));
            try {
                executed = tech.execute(player, cap);
            } finally {
                HatsuTechnique.endCast();
            }
            if (executed) {
                cap.consumeAura(cost, false);
                // Técnicas en dos tiempos ("en espera"): el toque de armado no aplica cooldown todavía.
                boolean primed = HatsuTechnique.consumePrimed() || tech.isPrimedAfterCast(player, cap);
                if (primed) {
                    TwoStep.arm(player, cap, tech, HatsuTechnique.consumePrimedTarget());
                } else {
                    if (tech.id().equals(cap.getPrimedHatsu())) TwoStep.disarm(player, cap);
                    applyCooldown(cap, tech, mastery);
                }
                reward(player, cap, tech, usesBefore);
                if (!primed) com.myhunterxh.nen.system.HunterAttributes.onHatsuCast(player, cap, cost);
            }
        }
        clear(cap);
        NenCapabilityProvider.sync(player);
    }

    /** Termina la canalizacion: hook de fin, cooldown y recompensa de uso. */
    private static void endChannel(ServerPlayer player, INenCapability cap, HatsuTechnique tech, int total) {
        tech.onChannelEnd(player, cap, total);
        if (total > 0) {
            applyCooldown(cap, tech, HatsuMastery.level(cap.getAbilityUsage(tech.id())));
            com.myhunterxh.nen.system.HunterAttributes.onHatsuCast(player, cap,
                    tech.channelCostPerTick(cap.getNenType()) * total);
            reward(player, cap, tech, cap.getAbilityUsage(tech.id()));
        }
        clear(cap);
        NenCapabilityProvider.sync(player);
    }

    /** Cancela el casteo sin efecto ni cooldown (interrumpido). */
    private static void cancel(ServerPlayer player, INenCapability cap, HatsuTechnique tech) {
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

    private static void reward(ServerPlayer player, INenCapability cap, HatsuTechnique tech, int usesBefore) {
        cap.incrementAbilityUsage(tech.id());
        cap.addHunterXP(NenConfig.COMMON.xpHatsuUse.get());
        if (!"nen_copy".equals(tech.id())) cap.setLastHatsu(tech.id());
        HatsuMastery.notifyIfLeveledUp(player, tech, usesBefore);
    }

    /**
     * Si la tecnica en curso es un Hatsu propio con la contraparte <b>Francotirador</b>, inmoviliza al
     * lanzador durante el apuntado: lentitud extrema y velocidad horizontal a cero cada tick.
     */
    private static void rootIfSniper(ServerPlayer player, HatsuTechnique tech) {
        if (tech instanceof com.myhunterxh.hatsu.custom.CustomHatsuTechnique cht
                && cht.data().counterparts().contains(com.myhunterxh.hatsu.custom.Counterpart.SNIPER)) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 6, 10, false, false));
            Vec3 m = player.getDeltaMovement();
            player.setDeltaMovement(0.0, m.y, 0.0);
            player.hurtMarked = true;
        }
    }

    private static void clear(INenCapability cap) {
        cap.setCastingHatsu("");
        cap.setCastProgress(0);
    }
}
