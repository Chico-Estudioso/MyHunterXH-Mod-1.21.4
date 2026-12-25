package com.myhunterxh.nen.innate;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.technique.Stances;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/** Hilo de vida: cose a los suyos y, de vez en cuando, sujeta a quien cae. */
final class LifeThread {

    private LifeThread() {}

    /** ¿Es de los suyos? Otro jugador lo es mientras no se estén pegando. */
    private static boolean mine(ServerPlayer p, LivingEntity e) {
        if (e instanceof Player q && q != p) return !q.isSpectator() && q.getLastHurtByMob() != p && p.getLastHurtByMob() != q;
        return Aim.friend(p, e);
    }

    private static List<LivingEntity> near(ServerPlayer p, double reach) {
        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach),
                e -> e.isAlive() && e.distanceTo(p) <= reach && mine(p, e));
    }

    /** Cura a todos los suyos, y a sí mismo. */
    static boolean sew(ServerPlayer p, INenCapability cap) {
        List<LivingEntity> hurt = near(p, Innate.value(cap, 1)).stream().filter(e -> e.getHealth() < e.getMaxHealth()).toList();
        if (hurt.isEmpty()) {
            p.displayClientMessage(Component.translatable("innate.myhunterxh.hilo.whole"), true);
            return false;
        }
        float cost = cap.getMaxAura() * NenConfig.COMMON.threadAura.get().floatValue();
        if (cap.getCurrentAura() < cost) {
            p.displayClientMessage(Component.translatable("nen.myhunterxh.fail.aura"), true);
            return false;
        }
        Stances.wake(p, cap);
        cap.consumeAura(cost, false);
        for (LivingEntity e : hurt) {
            e.heal(e.getMaxHealth() * (float) Innate.value(cap, 0) / 100.0F);
            if (e != p) Innate.thread(p.serverLevel(), p, e, InnateAbility.HILO.color() & 0xFFFFFF);
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.2F);
        cap.setHatsuCooldown(Innate.COOLDOWN, NenConfig.COMMON.threadSeconds.get() * 20);
        return true;
    }

    /** Alguien va a morir: ¿lo sujeta un hilo, el suyo o el de alguien cercano? */
    static boolean catches(LivingEntity fallen, DamageSource source) {
        if (!(fallen.level() instanceof ServerLevel level) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        for (ServerPlayer p : level.players()) {
            INenCapability cap = NenCapabilityProvider.get(p);
            if (!Innate.works(p, cap, InnateAbility.HILO) || cap.getHatsuCooldown(Innate.KNOT) > 0 || p != fallen && !p.isAlive()
                    || fallen.distanceTo(p) > Innate.value(cap, 1) || !mine(p, fallen)) continue;
            fallen.setHealth(Math.max(1.0F, fallen.getMaxHealth() * NenConfig.COMMON.threadCatch.get().floatValue()));
            fallen.clearFire();
            fallen.removeEffect(MobEffects.POISON);
            fallen.removeEffect(MobEffects.WITHER);
            fallen.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 2));
            cap.setHatsuCooldown(Innate.KNOT, (int) Math.round(Innate.value(cap, 2) * 60 * 20));
            Innate.thread(level, p, fallen, InnateAbility.HILO.color() & 0xFFFFFF);
            level.playSound(null, fallen.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.5F);
            p.sendSystemMessage(p == fallen ? Component.translatable("innate.myhunterxh.hilo.self")
                    : Component.translatable("innate.myhunterxh.hilo.caught", fallen.getDisplayName()));
            if (p != fallen && fallen instanceof ServerPlayer q) q.sendSystemMessage(Component.translatable("innate.myhunterxh.hilo.by", p.getDisplayName()));
            NenCapabilityProvider.sync(p);
            return true;
        }
        return false;
    }
}
