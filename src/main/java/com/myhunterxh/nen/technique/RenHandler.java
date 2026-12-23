package com.myhunterxh.nen.technique;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenCombat;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Ren: estallido de aura <b>sostenido</b>. Mientras se mantiene amplia el pool de aura
 * (×boost) y es la postura que más pega, pero defiende como Ten, <b>drena aura por segundo</b> y NO
 * rellena el pool al activarse: aguantarlo cuesta. Se suelta volviendo a pulsar la tecla, cambiando de
 * postura, o se cae solo cuando el aura se agota. La recarga depende de lo que hayas aguantado.
 *
 * <p>{@code renActiveTicks} se reutiliza como "ticks sostenidos" (cuenta hacia arriba; 0 =
 * inactivo), de modo que {@code renActiveTicks > 0} sigue significando "Ren activo".</p>
 */
public final class RenHandler {

    private RenHandler() {}

    /** Alterna el Ren: lo activa si esta listo, o lo suelta si ya esta sostenido. */
    public static boolean toggle(LivingEntity entity, INenCapability cap) {
        if (cap.getRenActiveTicks() > 0) {
            Stances.rest(entity, cap);
            return true;
        }
        return activate(entity, cap);
    }

    public static boolean activate(LivingEntity entity, INenCapability cap) {
        if (!SkillTree.REN.isUnlocked(cap)) return false;
        if (NenCombat.isLockedOut(cap)) return false;
        if (cap.getRenActiveTicks() > 0) return false;
        // No se puede entrar en Ren sin aura que sostener.
        if (cap.getCurrentAura() <= 0.0F) return false;
        // Aura 90: una vez por combate se salta la recarga.
        if (cap.getRenCooldownTicks() > 0) {
            if (!com.myhunterxh.nen.system.AttributeBonuses.useInstantRen(cap)) return false;
            cap.setRenCooldownTicks(0);
        }

        Stances.enter(entity, cap, NenTechnique.REN);
        cap.setRenActiveTicks(1);
        // Amplia el pool (boost) pero SIN rellenar: el porcentaje de aura baja al expandirse.
        NenProgression.recalculate(cap);

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.lightning_bolt.thunder"),
                SoundSource.PLAYERS, 0.5F, 0.4F);
        // Estallido inicial de carga de Ki (visible para todos).
        if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
            com.myhunterxh.nen.system.NenAuraVfx.burst(player, cap);
            com.myhunterxh.hatsu.CastAnim.release(player, com.myhunterxh.hatsu.CastFocus.BODY);
        }
        return true;
    }

    /**
     * Avanza el Ren sostenido. Cuenta el tiempo aguantado y lo suelta si se agota el aura o
     * se alcanza el tope de seguridad. El drenaje de aura lo aplica {@link NenRegeneration}.
     * Devuelve true en las transiciones (para sincronizar).
     */
    public static boolean tick(LivingEntity entity, INenCapability cap) {
        if (cap.getRenActiveTicks() > 0) {
            // Se cae el Ren al quedarse casi sin aura (deja un colchon para no colapsar por el Ren).
            if (cap.getCurrentAura() <= 1.0F
                    || cap.getRenActiveTicks() >= NenConfig.COMMON.renDurationTicks.get()) {
                Stances.rest(entity, cap);
                return true;
            }
            cap.setRenActiveTicks(cap.getRenActiveTicks() + 1);
            return false;
        }
        if (cap.getRenCooldownTicks() > 0) {
            cap.setRenCooldownTicks(cap.getRenCooldownTicks() - 1);
            return cap.getRenCooldownTicks() == 0;
        }
        return false;
    }

    /** Lo que deja el Ren al soltarse: marca de aguante, pool normal y recarga. Solo lo llama {@link Stances}. */
    static void stop(LivingEntity entity, INenCapability cap) {
        int held = cap.getRenActiveTicks();
        cap.setRenActiveTicks(0);
        // Prueba de Ren: premia batir tu marca de Ren sostenido (solo jugadores en servidor).
        if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
            com.myhunterxh.nen.system.NenRenTest.reward(player, cap, held);
        }
        NenProgression.recalculate(cap); // revierte el boost del pool (clamp del aura actual)
        cap.setRenCooldownTicks(cooldownFor(held));
    }

    /** Recarga según lo aguantado: soltarlo enseguida no castiga con el minuto entero. */
    public static int cooldownFor(int heldTicks) {
        NenConfig cfg = NenConfig.COMMON;
        int max = cfg.renCooldownTicks.get();
        return Math.min(max, Math.max(Math.min(max, cfg.renCooldownMinTicks.get()),
                Math.round(heldTicks * cfg.renCooldownPerHeld.get().floatValue())));
    }
}
