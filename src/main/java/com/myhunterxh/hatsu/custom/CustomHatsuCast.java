package com.myhunterxh.hatsu.custom;

import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Aplica los <b>efectos de las contrapartes</b> de un Hatsu propio al castear (no solo dan puntos: de
 * verdad condicionan la técnica). {@link #canCast} bloquea el lanzamiento si no se cumple una condición
 * (juramento); {@link #onCast} aplica los efectos secundarios tras un lanzamiento con éxito.
 */
public final class CustomHatsuCast {

    static final String NEN_FAST_KEY = "custom_nen_fast";   // ayuno de Nen (sin regen)
    static final String POST_LOCK_KEY = "custom_postlock";  // bloqueo posterior de otras técnicas custom

    private CustomHatsuCast() {}

    public static boolean isNenFast(INenCapability cap) {
        return cap.getHatsuCooldown(NEN_FAST_KEY) > 0;
    }

    private static String onceKey(String id) { return "custom_once_" + id; }

    /** {@code null} si puede castear; si no, la clave de lang del bloqueo. */
    public static String canCast(ServerPlayer p, INenCapability cap, CustomHatsuTechnique tech) {
        if (cap.getHatsuCooldown(POST_LOCK_KEY) > 0) return "hatsu.myhunterxh.custom.blk_locked";
        for (Counterpart c : tech.data().counterparts()) {
            switch (c) {
                case LOW_HP_ONLY -> {
                    if (p.getHealth() > p.getMaxHealth() * 0.3F) return "hatsu.myhunterxh.custom.blk_low_hp";
                }
                case FULL_HP_ONLY -> {
                    if (p.getHealth() < p.getMaxHealth() * 0.9F) return "hatsu.myhunterxh.custom.blk_full_hp";
                }
                case NIGHT_ONLY -> { if (!isNight(p)) return "hatsu.myhunterxh.custom.blk_night"; }
                case DAY_ONLY -> { if (isNight(p)) return "hatsu.myhunterxh.custom.blk_day"; }
                case STORM_ONLY -> { if (!p.serverLevel().isRaining()) return "hatsu.myhunterxh.custom.blk_storm"; }
                case ONCE_PER_FIGHT -> {
                    if (cap.getHatsuCooldown(onceKey(tech.id())) > 0) return "hatsu.myhunterxh.custom.blk_once";
                }
                default -> { }
            }
        }
        return null;
    }

    /** Efectos secundarios tras castear con éxito. */
    public static void onCast(ServerPlayer p, INenCapability cap, CustomHatsuTechnique tech) {
        ServerLevel lvl = p.serverLevel();
        for (Counterpart c : tech.data().counterparts()) {
            switch (c) {
                case SELF_DAMAGE -> p.hurtServer(lvl, p.damageSources().magic(), 4.0F);
                case KNOCKBACK_SELF -> {
                    Vec3 back = p.getLookAngle().scale(-0.8);
                    p.push(back.x, 0.2, back.z);
                    p.hurtMarked = true;
                }
                case NEN_FAST -> cap.setHatsuCooldown(NEN_FAST_KEY, 200);   // 10 s sin regen
                case POST_LOCK -> cap.setHatsuCooldown(POST_LOCK_KEY, 100); // 5 s de bloqueo
                case ONCE_PER_FIGHT -> cap.setHatsuCooldown(onceKey(tech.id()), 600);
                case SNIPER -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 6));
                default -> { }
            }
        }
    }

    private static boolean isNight(ServerPlayer p) {
        long t = p.serverLevel().getDayTime() % 24000L;
        return t >= 13000 && t < 23000;
    }
}
