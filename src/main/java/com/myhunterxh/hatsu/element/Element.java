package com.myhunterxh.hatsu.element;

import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.nen.ElementAffinity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** De qué está hecho un golpe. Los cuatro primeros se quedan en quien los recibe; los otros tres solo pasan. */
public enum Element {
    FUEGO(0xFF5A1E, true, ParticleTypes.FLAME),
    AGUA(0x2E8BFF, true, ParticleTypes.SPLASH),
    HIELO(0x9FE8FF, true, ParticleTypes.SNOWFLAKE),
    VENENO(0x8BD12E, true, ParticleTypes.SNEEZE),
    RAYO(0xFFE24A, false, ParticleTypes.ELECTRIC_SPARK),
    VIENTO(0xBFF7D0, false, ParticleTypes.CLOUD),
    /** Un puñetazo, un mazazo, una roca. */
    GOLPE(0xD8B07A, false, ParticleTypes.CRIT);

    public final String id = name().toLowerCase(Locale.ROOT);
    public final int color;
    /** ¿Deja a quien lo recibe mojado, ardiendo, helado o envenenado? */
    public final boolean stays;
    public final ParticleOptions particle;

    Element(int color, boolean stays, ParticleOptions particle) {
        this.color = color;
        this.stays = stays;
        this.particle = particle;
    }

    public Component title() { return Component.translatable("element.myhunterxh." + id); }

    /** El de la afinidad de un Transmutador, o null si no tiene. La tierra pega como un golpe. */
    public static @Nullable Element of(@Nullable ElementAffinity a) {
        return a == null ? null : switch (a) {
            case FUEGO -> FUEGO;
            case AGUA -> AGUA;
            case HIELO -> HIELO;
            case RAYO -> RAYO;
            case VIENTO -> VIENTO;
            case VENENO -> VENENO;
            case TIERRA -> GOLPE;
            case NONE -> null;
        };
    }

    /** ¿Lo lleva encima ahora? La lluvia y el agua mojan a cualquiera, y arder o estar envenenado es lo de siempre de Minecraft. */
    public boolean isOn(LivingEntity e) {
        return switch (this) {
            case FUEGO -> e.isOnFire();
            case AGUA -> e.hasEffect(ModEffects.SOAKED) || e.isInWaterRainOrBubble();
            case HIELO -> e.hasEffect(ModEffects.CHILLED);
            case VENENO -> e.hasEffect(MobEffects.POISON);
            default -> false;
        };
    }

    void put(LivingEntity e, int ticks) {
        switch (this) {
            case FUEGO -> { if (!e.fireImmune()) e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), ticks)); }
            case AGUA -> {
                e.clearFire();
                e.addEffect(new MobEffectInstance(ModEffects.SOAKED, ticks, 0));
            }
            case HIELO -> e.addEffect(new MobEffectInstance(ModEffects.CHILLED, ticks, 0));
            case VENENO -> { if (!e.hasEffect(MobEffects.POISON)) e.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, 0)); }
            default -> { }
        }
    }

    void clear(LivingEntity e) {
        switch (this) {
            case FUEGO -> e.clearFire();
            case AGUA -> e.removeEffect(ModEffects.SOAKED);
            case HIELO -> e.removeEffect(ModEffects.CHILLED);
            case VENENO -> e.removeEffect(MobEffects.POISON);
            default -> { }
        }
    }
}
