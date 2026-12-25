package com.myhunterxh.hatsu.custom;

import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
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
    static final String COMBAT_KEY = "custom_combat";       // marca de "en combate" (juramentos por pelea)
    private static final int COMBAT_WINDOW = 200;           // 10 s sin dañar/recibir daño = fin del combate
    private static final String ONCE_PREFIX = "custom_once_";

    private CustomHatsuCast() {}

    public static boolean isNenFast(INenCapability cap) {
        return cap.getHatsuCooldown(NEN_FAST_KEY) > 0;
    }

    /** Marca al jugador como "en combate" (llamar al dañar o recibir daño). */
    public static void markCombat(INenCapability cap) {
        cap.setHatsuCooldown(COMBAT_KEY, COMBAT_WINDOW);
    }

    /** True mientras dure la pelea (10 s desde el último golpe dado o recibido). */
    public static boolean isInCombat(INenCapability cap) {
        return cap.getHatsuCooldown(COMBAT_KEY) > 0;
    }

    /** Gasta algo de un solo uso por combate. False fuera de combate o si ya se usó en este. */
    public static boolean useOncePerCombat(INenCapability cap, String id) {
        if (!isInCombat(cap) || cap.getHatsuCooldown(onceKey(id)) > 0) return false;
        cap.setHatsuCooldown(onceKey(id), COMBAT_WINDOW);
        return true;
    }

    /**
     * Cada tick de servidor: mantiene vivos los juramentos <b>una vez por combate</b> mientras el
     * jugador siga en combate y los <b>reinicia</b> en cuanto el combate termina. Llamar tras el
     * decremento periódico de cooldowns.
     */
    public static void tickCombatReset(INenCapability cap) {
        var map = cap.getHatsuCooldowns();
        if (cap.getHatsuCooldown(COMBAT_KEY) > 0) {
            // En combate: refresca los flags para que no expiren a mitad de pelea.
            map.replaceAll((k, v) -> k.startsWith(ONCE_PREFIX) && v > 0 ? COMBAT_WINDOW : v);
        } else {
            // Fuera de combate: la pelea acabó, se pueden volver a usar.
            map.keySet().removeIf(k -> k.startsWith(ONCE_PREFIX));
        }
    }

    private static String onceKey(String id) { return ONCE_PREFIX + id; }

    /** {@code null} si puede castear; si no, la clave de lang del bloqueo. */
    public static String canCast(ServerPlayer p, INenCapability cap, CustomHatsuTechnique tech) {
        if (tech.id().equals(cap.innate().dormantHatsu())) return "innate.myhunterxh.dormant.blocked";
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
                case NO_WEAPON -> {
                    if (!p.getMainHandItem().isEmpty()) return "hatsu.myhunterxh.custom.blk_no_weapon";
                }
                default -> { }
            }
        }
        return null;
    }

    /** Efectos secundarios tras castear con éxito. */
    public static void onCast(ServerPlayer p, INenCapability cap, CustomHatsuTechnique tech) {
        ServerLevel lvl = p.serverLevel();
        com.myhunterxh.prestige.Keepsakes.herald(p, cap, tech.data().name(), tech.data().accentColor());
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
                case ONCE_PER_FIGHT -> {
                    // Se mantiene bloqueado mientras dure el combate (tickCombatReset lo reinicia al acabar).
                    cap.setHatsuCooldown(onceKey(tech.id()), COMBAT_WINDOW);
                    markCombat(cap);
                }
                case SNIPER -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 6));
                case HIGH_COST -> cap.consumeAura(8.0F, false); // coste de aura extra
                case OVERHEAT -> {
                    String k = "overheat_" + tech.id();
                    if (cap.getHatsuCooldown(k) > 0) cap.consumeAura(8.0F, false); // uso encadenado: más aura
                    cap.setHatsuCooldown(k, 100);
                }
                case LONG_COOLDOWN -> cap.setHatsuCooldown(tech.id(), cap.getHatsuCooldown(tech.id()) + 100);
                case FRIENDLY_FIRE -> p.hurtServer(lvl, p.damageSources().magic(), 2.0F); // riesgo de tu propio efecto
                case ANNOUNCE -> {
                    p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0)); // te delata un instante
                    p.displayClientMessage(Component.translatable("hatsu.myhunterxh.custom.announced",
                            Component.literal(tech.data().name())), false);
                }
                default -> { }
            }
        }
    }

    /**
     * Rompe la canalización de un Hatsu propio <b>Frágil</b> si el lanzador recibe daño mientras castea.
     * Se llama desde el evento de daño entrante.
     */
    public static void breakFragileIfCasting(ServerPlayer p, INenCapability cap) {
        String id = cap.getCastingHatsu();
        if (id == null || id.isEmpty()) return;
        if (!(HatsuLookup.resolve(cap, id) instanceof CustomHatsuTechnique cht)) return;
        if (!cht.data().counterparts().contains(Counterpart.FRAGILE)) return;
        cap.setCastingHatsu("");
        cap.setCastProgress(0);
        p.displayClientMessage(Component.translatable("hatsu.myhunterxh.custom.fragile_broken"), true);
    }

    private static boolean isNight(ServerPlayer p) {
        long t = p.serverLevel().getDayTime() % 24000L;
        return t >= 13000 && t < 23000;
    }
}
