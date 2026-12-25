package com.myhunterxh.nen.innate;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.MobMinds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/** Sangre de asesino: ni venenos ni rayos, y el golpe que nadie ve venir. */
final class AssassinBlood {

    /** Se está volviendo a poner un efecto ya acortado: no hay que acortarlo otra vez. */
    private static boolean easing;

    private AssassinBlood() {}

    static boolean has(LivingEntity e) {
        return e instanceof ServerPlayer p && Innate.works(p, NenCapabilityProvider.get(p), InnateAbility.SANGRE);
    }

    static boolean shrugsOff(LivingEntity e, DamageSource source) { return source.is(DamageTypeTags.IS_LIGHTNING) && has(e); }

    /** Le van a poner un efecto. True si no hay que ponérselo: no le hace nada, o ya se le ha puesto uno más corto. */
    static boolean refuses(LivingEntity e, MobEffectInstance effect) {
        if (easing || effect.getEffect().value().getCategory() != MobEffectCategory.HARMFUL || !has(e)) return false;
        if (effect.is(MobEffects.POISON)) return true;
        // Lo que se hace uno mismo con el aura dura lo que tiene que durar.
        if (effect.isInfiniteDuration() || effect.is(ModEffects.AURA_COLLAPSE) || effect.is(ModEffects.FORCED_ZETSU)) return false;
        int ticks = (int) (effect.getDuration() * (1.0 - Math.min(90.0, Innate.value(NenCapabilityProvider.get(e), 1)) / 100.0));
        easing = true;
        try {
            if (ticks > 0) e.addEffect(new MobEffectInstance(effect.getEffect(), ticks, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
        } finally {
            easing = false;
        }
        return true;
    }

    /** Lo que se multiplica un golpe por no verlo venir, o 1. */
    static float opening(ServerPlayer p, INenCapability cap, LivingEntity target) {
        if (target == p || target.invulnerableTime > 10 || !Innate.works(p, cap, InnateAbility.SANGRE)) return 1.0F;
        if (!p.hasEffect(ModEffects.TRUE_INVISIBILITY) && notices(target, p)) return 1.0F;
        p.serverLevel().sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.7), target.getZ(), 14, 0.25, 0.3, 0.25, 0.25);
        p.level().playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 0.7F);
        p.displayClientMessage(Component.translatable("innate.myhunterxh.sangre.unseen"), true);
        return 1.0F + (float) Innate.value(cap, 0) / 100.0F;
    }

    /** ¿Sabe que está ahí? A un jefe no se le pilla despistado: hay que esconderse. */
    private static boolean notices(LivingEntity target, ServerPlayer p) {
        if (target instanceof NenMentor mentor && mentor.isBoss() || target.getLastHurtByMob() == p) return true;
        if (target instanceof Mob mob) return mob.getTarget() == p;
        return target instanceof Player q && q.getLookAngle().dot(p.getEyePosition().subtract(q.getEyePosition()).normalize()) > 0.2 && q.hasLineOfSight(p);
    }

    static boolean hide(ServerPlayer p, INenCapability cap) {
        int ticks = (int) Math.round(Innate.value(cap, 2) * 20);
        MobMinds.shakeOff(p, 24);
        p.addEffect(new MobEffectInstance(ModEffects.TRUE_INVISIBILITY, ticks, 0));
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks, 0, false, false));
        p.serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY(0.5), p.getZ(), 16, 0.3, 0.5, 0.3, 0.01);
        p.level().playSound(null, p.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.8F, 0.8F);
        cap.setHatsuCooldown(Innate.COOLDOWN, NenConfig.COMMON.shadowSeconds.get() * 20);
        return true;
    }
}
