package com.myhunterxh.nen.technique;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenTier;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.in.Unseen;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.HunterAttributes;
import net.minecraft.world.entity.LivingEntity;

/**
 * Las posturas de aura (Ten, Ren, Zetsu, Ken y Ryu): solo hay una a la vez y se entra y se sale siempre por aquí, para que
 * ninguna deje restos al cambiar. También dice cuánto pega y cuánto aguanta cada una: Ren ataca, Ken defiende, Ryu queda
 * en medio y Ten es la que no cuesta nada.
 */
public final class Stances {

    private Stances() {}

    // ── Cambiar ───────────────────────────────────────────────────────────────

    public static void enter(LivingEntity entity, INenCapability cap, NenTechnique stance) {
        leave(entity, cap);
        cap.setNenActivated(true);
        cap.setActiveTechnique(stance);
    }

    /** Sale de la postura actual sin entrar en otra: el Ren arranca su recarga y el Zetsu devuelve la velocidad normal. */
    private static void leave(LivingEntity entity, INenCapability cap) {
        if (cap.getRenActiveTicks() > 0) RenHandler.stop(entity, cap);
        if (cap.getActiveTechnique() == NenTechnique.ZETSU) ZetsuHandler.release(entity);
        cap.setActiveTechnique(NenTechnique.NONE);
    }

    /** Aura encendida y en reposo: Ten si ya lo domina. A esto se vuelve al soltar Ren, Ken o Ryu. */
    public static void rest(LivingEntity entity, INenCapability cap) {
        enter(entity, cap, SkillTree.TEN.isUnlocked(cap) ? NenTechnique.TEN : NenTechnique.NONE);
    }

    /** Aura apagada del todo. */
    public static void off(LivingEntity entity, INenCapability cap) {
        leave(entity, cap);
        cap.setNenActivated(false);
        cap.setEnActive(false);
    }

    /** Usar aura con el aura apagada o en Zetsu la enciende. True si estaba apagada. */
    public static boolean wake(LivingEntity entity, INenCapability cap) {
        if (cap.isNenActivated()) return false;
        rest(entity, cap);
        return true;
    }

    // ── Cuánto pega y cuánto aguanta ──────────────────────────────────────────

    /** Multiplicador de los golpes en esta postura. 0 = el golpe no lleva aura. */
    public static float offense(INenCapability cap) {
        NenConfig cfg = NenConfig.COMMON;
        return switch (cap.getActiveTechnique()) {
            case TEN -> cfg.tenOffenseMultiplier.get().floatValue();
            case RYU -> cfg.ryuStrikeMultiplier.get().floatValue();
            case REN -> cfg.renStrikeMultiplier.get().floatValue();
            default -> 0.0F;
        };
    }

    /** Cuánto se parece la defensa de una postura a la de Ken: 0 = Ten, 1 = Ken. */
    private static float guard(NenTechnique stance) {
        return switch (stance) {
            case KEN -> 1.0F;
            case RYU -> 0.5F;
            default -> 0.0F;
        };
    }

    /** Parte del daño que para (0-1), ya con la Resistencia del jugador. */
    public static float defense(LivingEntity entity, INenCapability cap) {
        // Un jefe no va por tramos de nivel: su aguante depende de si está entero, abierto o aturdido. Escondido en Zetsu, como
        // Illumi, queda igual que aturdido: sin nada, cualquier golpe le entraba ocho veces más fuerte.
        if (entity instanceof NenMentor boss && boss.isBoss()) {
            NenConfig cfg = NenConfig.COMMON;
            if (!cap.isNenActivated()) return Math.min(boss.getAuraGuard(), cfg.bossStaggerGuard.get().floatValue());
            // De lo que no ve venir no se cubre.
            return Unseen.surprises(boss) ? Math.min(boss.getAuraGuard(), cfg.bossOpenGuard.get().floatValue()) : boss.getAuraGuard();
        }
        NenTechnique stance = cap.getActiveTechnique();
        if (!cap.isNenActivated() || stance == NenTechnique.NONE || stance == NenTechnique.ZETSU) return 0.0F;
        NenTier tier = NenTier.fromLevel(cap.getHunterLevel());
        float guard = guard(stance);
        float resist = tier.tenResistance() + (tier.kenResistance() - tier.tenResistance()) * guard;
        return resist * HunterAttributes.auraDefense(entity, cap, guard);
    }

    /** Cuánto le entra un golpe con aura a quien está en esta postura. */
    public static float exposure(LivingEntity entity, INenCapability cap) {
        NenConfig cfg = NenConfig.COMMON;
        if (entity instanceof NenMentor boss && boss.isBoss()) return cfg.combatDamageTen.get().floatValue(); // lo demás lo dice su guardia
        if (!cap.isNenUnlocked() || !cap.isNenActivated() || cap.getActiveTechnique() == NenTechnique.ZETSU) {
            return cfg.combatDamageNoNen.get().floatValue();
        }
        if (cap.getActiveTechnique() == NenTechnique.NONE) return cfg.combatDamageAuraOnly.get().floatValue();
        float ten = cfg.combatDamageTen.get().floatValue(), ken = cfg.combatDamageKen.get().floatValue();
        return ten + (ken - ten) * guard(cap.getActiveTechnique());
    }
}
