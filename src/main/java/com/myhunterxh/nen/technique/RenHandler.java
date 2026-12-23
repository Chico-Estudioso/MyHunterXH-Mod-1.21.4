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
 * (×boost), potencia el daño y la defensa, pero <b>drena aura por segundo</b> y NO rellena
 * el pool al activarse: aguantarlo cuesta. Se suelta volviendo a pulsar la tecla, o se cae
 * solo cuando el aura se agota; al terminar entra en cooldown.
 *
 * <p>{@code renActiveTicks} se reutiliza como "ticks sostenidos" (cuenta hacia arriba; 0 =
 * inactivo), de modo que {@code renActiveTicks > 0} sigue significando "Ren activo".</p>
 */
public final class RenHandler {

    private RenHandler() {}

    /** Alterna el Ren: lo activa si esta listo, o lo suelta si ya esta sostenido. */
    public static boolean toggle(LivingEntity entity, INenCapability cap) {
        if (cap.getRenActiveTicks() > 0) {
            end(entity, cap, true);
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

        cap.setNenActivated(true);
        cap.setActiveTechnique(NenTechnique.REN);
        cap.setRenActiveTicks(1);
        // Amplia el pool (boost) pero SIN rellenar: el porcentaje de aura baja al expandirse.
        NenProgression.recalculate(cap);

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.lightning_bolt.thunder"),
                SoundSource.PLAYERS, 0.5F, 0.4F);
        // Estallido inicial de carga de Ki (visible para todos).
        if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
            com.myhunterxh.nen.system.NenAuraVfx.burst(player, cap);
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
                end(entity, cap, true);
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

    /** Termina el Ren: revierte el pool, opcionalmente arranca cooldown y cambia de tecnica. */
    private static void end(LivingEntity entity, INenCapability cap, boolean startCooldown) {
        int held = cap.getRenActiveTicks();
        cap.setRenActiveTicks(0);
        // Prueba de Ren: premia batir tu marca de Ren sostenido (solo jugadores en servidor).
        if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
            com.myhunterxh.nen.system.NenRenTest.reward(player, cap, held);
        }
        NenProgression.recalculate(cap); // revierte el boost del pool (clamp del aura actual)
        if (startCooldown) {
            cap.setRenCooldownTicks(NenConfig.COMMON.renCooldownTicks.get());
        }
        if (cap.getActiveTechnique() == NenTechnique.REN) {
            cap.setActiveTechnique(cap.isNenActivated() ? NenTechnique.TEN : NenTechnique.NONE);
        }
    }
}
