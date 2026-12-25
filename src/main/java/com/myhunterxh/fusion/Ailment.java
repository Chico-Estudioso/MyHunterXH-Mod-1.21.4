package com.myhunterxh.fusion;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.hunt.alpha.AlphaEntity;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.warden.Warden;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Lo que dejan encima los ataques de una pareja. Se acumulan por niveles y a un jefe le duran una parte. */
public enum Ailment {
    /** Cada nivel deja curarse menos: la mitad, un cuarto, nada. */
    BLEEDING(ModEffects.BLEEDING, 3),
    /** Quien dispara falla mucho más. */
    OFF_BALANCE(ModEffects.OFF_BALANCE, 3),
    /** Desde el quinto nivel, además frena. */
    MELTING(ModEffects.MELTING, 10),
    /** Cada nivel hace que todo le duela más. */
    EXPOSED(ModEffects.EXPOSED, 3);

    private static final int HEAVY_MELT = 5;

    public final DeferredHolder<MobEffect, MobEffect> effect;
    public final int most;

    Ailment(DeferredHolder<MobEffect, MobEffect> effect, int most) {
        this.effect = effect;
        this.most = most;
    }

    public static boolean isBoss(LivingEntity e) {
        return e instanceof NenMentor mentor && mentor.isBoss() || e instanceof AlphaEntity || e instanceof WitherBoss || e instanceof EnderDragon || e instanceof Warden;
    }

    public static int lasting(LivingEntity e, int ticks) {
        return isBoss(e) ? (int) Math.round(ticks * NenConfig.COMMON.fusionBossShare.get()) : ticks;
    }

    /** Nivel que lleva encima, de 0 a {@link #most}. */
    public int level(LivingEntity e) {
        MobEffectInstance now = e.getEffect(effect);
        return now == null ? 0 : Math.min(most, now.getAmplifier() + 1);
    }

    /** Un nivel más. */
    public void add(LivingEntity e) { raise(e, level(e) + 1); }

    /** Lo deja en ese nivel como poco. */
    public void raise(LivingEntity e, int level) {
        int ticks = lasting(e, NenConfig.COMMON.fusionAilmentTicks.get()), to = Math.min(most, Math.max(level, level(e)));
        if (ticks <= 0 || to <= 0) return;
        e.addEffect(new MobEffectInstance(effect, ticks, to - 1));
        if (this == MELTING && to >= HEAVY_MELT) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
    }

    /** Lo que se cura de verdad quien se desangra. */
    static float heals(LivingEntity e, float amount) {
        return switch (BLEEDING.level(e)) {
            case 0 -> amount;
            case 1 -> amount * 0.5F;
            case 2 -> amount * 0.25F;
            default -> 0;
        };
    }

    /** Lo que se multiplica todo lo que le hacen. */
    static float openness(LivingEntity e) { return 1 + EXPOSED.level(e) * NenConfig.COMMON.fusionExposed.get().floatValue(); }
}
