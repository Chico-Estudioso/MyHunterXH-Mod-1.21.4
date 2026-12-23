package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * Modificadores de dano de Nen y gestion del "Colapso de Aura". Todo se ejecuta en
 * servidor; el cliente nunca decide dano.
 */
public final class NenCombat {

    private NenCombat() {}

    /**
     * Multiplicador de dano que recibe {@code target} segun su cobertura de aura:
     * <ul>
     *   <li>Sin Nen / sin aura activa: x{@code damage_no_nen}</li>
     *   <li>Ten activo: x{@code damage_ten}</li>
     *   <li>Ren activo: x{@code damage_ren}</li>
     *   <li>Aura activa sin tecnica: x{@code damage_aura_only}</li>
     * </ul>
     */
    public static float targetDamageMultiplier(LivingEntity target) {
        NenConfig cfg = NenConfig.COMMON;
        INenCapability cap = NenCapabilityProvider.getOrNull(target);
        if (cap == null || !cap.isNenUnlocked() || !cap.isNenActivated()) {
            return cfg.combatDamageNoNen.get().floatValue();
        }
        NenTechnique tech = cap.getActiveTechnique();
        return switch (tech) {
            case TEN -> cfg.combatDamageTen.get().floatValue();
            case REN, KEN -> cfg.combatDamageRen.get().floatValue(); // maxima cobertura defensiva
            case RYU -> cfg.combatDamageTen.get().floatValue(); // defensa equilibrada (nivel Ten)
            case ZETSU -> cfg.combatDamageNoNen.get().floatValue(); // sin aura = vulnerable
            case NONE -> cfg.combatDamageAuraOnly.get().floatValue();
        };
    }

    /**
     * Aplica el modificador de Nen al dano de un ataque impregnado de aura.
     * @param attackerHasNen si el atacante usa aura ofensiva (Ko/Shu/item impregnado)
     */
    public static float modifyOutgoingDamage(LivingEntity target, float baseDamage, boolean attackerHasNen) {
        if (!attackerHasNen) return baseDamage;
        return baseDamage * targetDamageMultiplier(target);
    }

    /**
     * Comprueba si el aura ha llegado a 0 estando en combate y, de ser asi, dispara
     * el Colapso de Aura: Weakness III + Slowness II + bloqueo de Nen + sonido.
     */
    public static void checkCollapse(LivingEntity entity, INenCapability cap) {
        if (!cap.isNenUnlocked() || !cap.isNenActivated()) return;
        if (cap.getCurrentAura() > 0.0F) return;
        triggerCollapse(entity, cap);
    }

    public static void triggerCollapse(LivingEntity entity, INenCapability cap) {
        NenConfig cfg = NenConfig.COMMON;

        // Apaga toda actividad de Nen.
        cap.setNenActivated(false);
        cap.setActiveTechnique(NenTechnique.NONE);
        // Aura 60: el colapso dura menos.
        float shorter = HunterAttributes.has(cap, com.myhunterxh.nen.HunterAttribute.AURA, 2)
                ? cfg.attrCollapseFactor.get().floatValue() : 1.0F;
        int lockout = Math.round(cfg.collapseLockoutDuration.get() * shorter);
        cap.setCollapseLockout(lockout);

        entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,
                Math.round(cfg.collapseWeaknessDuration.get() * shorter), 2, false, true));
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                Math.round(cfg.collapseSlownessDuration.get() * shorter), 1, false, true));
        entity.addEffect(new MobEffectInstance(ModEffects.AURA_COLLAPSE,
                lockout, 0, false, false));

        entity.level().playSound(null, entity.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.wither.shoot"), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** True si la entidad no puede activar/usar Nen por estar en Colapso. */
    public static boolean isLockedOut(INenCapability cap) {
        return cap.getCollapseLockout() > 0;
    }
}
