package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterClan;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Pasivas tematicas de clan (creacion de personaje). A diferencia del bonus de atributo
 * fijo de {@link ClanAttributes}, estas actuan de forma continua y se integran en cuatro
 * puntos: daño entrante, golpe de Nen, muerte de un objetivo y tick periodico. Toda la
 * logica es de servidor; los valores salen de {@link NenConfig}.
 *
 * @see HunterClan.Passive
 */
public final class ClanPassives {

    private ClanPassives() {}

    private static HunterClan.Passive passiveOf(INenCapability cap) {
        if (cap == null) return HunterClan.Passive.NONE;
        HunterClan clan = cap.getHunterClan();
        return clan == null ? HunterClan.Passive.NONE : clan.getPassive();
    }

    // --- Daño entrante (victima) ---

    /**
     * Reduce el daño entrante segun la pasiva defensiva del clan de la victima:
     * Zoldyck mitiga veneno/marchitamiento/magia, Freecs amortigua las caidas.
     * Devuelve el daño (posiblemente) reducido.
     */
    public static float modifyIncomingDamage(INenCapability cap, DamageSource source, float amount) {
        NenConfig c = NenConfig.COMMON;
        switch (passiveOf(cap)) {
            case POISON_WARD -> {
                if (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.WITHER)
                        || source.is(DamageTypes.INDIRECT_MAGIC)) {
                    return amount * (1.0F - c.clanZoldyckPoisonReduction.get().floatValue());
                }
            }
            case FEATHER_STEP -> {
                if (source.is(DamageTypeTags.IS_FALL)) {
                    return amount * (1.0F - c.clanFreecsFallReduction.get().floatValue());
                }
            }
            default -> { }
        }
        return amount;
    }

    // --- Golpe ofensivo ---

    /**
     * Multiplicador de daño cuerpo a cuerpo de Krueger (furia escarlata): activo solo
     * mientras el atacante esta por debajo del umbral de vida. 1.0 si no aplica.
     */
    public static float meleeRageMultiplier(LivingEntity attacker, INenCapability cap) {
        if (passiveOf(cap) != HunterClan.Passive.SCARLET_RAGE) return 1.0F;
        NenConfig c = NenConfig.COMMON;
        float threshold = c.clanKruegerRageThreshold.get().floatValue();
        if (attacker.getHealth() <= attacker.getMaxHealth() * threshold) {
            return 1.0F + c.clanKruegerRageBonus.get().floatValue();
        }
        return 1.0F;
    }

    /**
     * Lucilfer (ladron de aura): al conectar un golpe de Nen, absorbe aura proporcional al
     * daño hacia el propio pool y, si el objetivo tenia aura, se la drena. Servidor.
     */
    public static void onNenHit(INenCapability attackerCap, LivingEntity target, float dealtDamage) {
        if (passiveOf(attackerCap) != HunterClan.Passive.AURA_THIEF || dealtDamage <= 0.0F) return;
        float fraction = NenConfig.COMMON.clanLucilferAuraStealFraction.get().floatValue();
        float stolen = dealtDamage * fraction;
        if (stolen <= 0.0F) return;
        attackerCap.addAura(stolen);
        INenCapability targetCap = NenCapabilityProvider.getOrNull(target);
        if (targetCap != null && targetCap.getCurrentAura() > 0.0F) {
            targetCap.consumeAura(stolen, true);
        }
    }

    // --- Muerte de un objetivo (matador) ---

    /** Hui Guo Rou (fortuna real): Jenny extra al matar. Devuelve el Jenny otorgado. */
    public static int onKillJenny(INenCapability cap) {
        if (passiveOf(cap) != HunterClan.Passive.ROYAL_PURSE) return 0;
        int jenny = NenConfig.COMMON.clanHuiGuoRouJennyPerKill.get();
        if (jenny > 0) cap.addJenny(jenny);
        return jenny;
    }

    /** Pariston (mente astuta): multiplicador de XP de Cazador al matar. 1.0 si no aplica. */
    public static float killXpMultiplier(INenCapability cap) {
        if (passiveOf(cap) != HunterClan.Passive.CUNNING_MIND) return 1.0F;
        return 1.0F + NenConfig.COMMON.clanParistonXpBonus.get().floatValue();
    }

    // --- Tick periodico (Netero/Zoldyck/Biscuit/Nostrade) ---

    /** Netero (flujo marcial): multiplicador de la regeneracion pasiva de aura. */
    public static float auraRegenMultiplier(INenCapability cap) {
        if (passiveOf(cap) != HunterClan.Passive.MARTIAL_FLOW) return 1.0F;
        return 1.0F + NenConfig.COMMON.clanNeteroAuraRegenBonus.get().floatValue();
    }

    /**
     * Efectos por tick del clan (servidor). Zoldyck purga veneno/marchitamiento, Biscuit
     * cura fuera de combate y Nostrade resalta a los hostiles cercanos.
     */
    public static void tick(ServerPlayer player, INenCapability cap) {
        NenConfig c = NenConfig.COMMON;
        switch (passiveOf(cap)) {
            case POISON_WARD -> {
                if (player.tickCount % 20 == 0) {
                    player.removeEffect(MobEffects.POISON);
                    player.removeEffect(MobEffects.WITHER);
                }
            }
            case RECUPERATE -> {
                int interval = c.clanBiscuitHealTicks.get();
                boolean outOfCombat = player.tickCount - player.getLastHurtByMobTimestamp() > 200;
                if (outOfCombat && player.getHealth() < player.getMaxHealth()
                        && player.tickCount % interval == 0) {
                    player.heal(1.0F);
                }
            }
            case FORESIGHT -> {
                int radius = c.clanNostradeForesightRadius.get();
                if (radius > 0 && player.tickCount % 40 == 0) {
                    for (LivingEntity near : player.serverLevel().getEntitiesOfClass(
                            LivingEntity.class, player.getBoundingBox().inflate(radius),
                            e -> e instanceof Enemy)) {
                        near.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
                    }
                }
            }
            default -> { }
        }
    }
}
