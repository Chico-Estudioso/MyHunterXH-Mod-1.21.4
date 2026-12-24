package com.myhunterxh.hatsu.custom;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuImpact;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hatsu.NenBeam;
import com.myhunterxh.hatsu.NenChain;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.hatsu.NenDash;
import com.myhunterxh.hatsu.NenImpact;
import com.myhunterxh.hatsu.NenZone;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Técnica Hatsu <b>creada por el jugador</b>. Se construye desde una {@link CustomHatsuData} y despacha
 * a las primitivas de efecto según los efectos elegidos. Reutiliza todo el pipeline de {@link
 * HatsuTechnique} (coste, cooldown, maestría, modos de casteo), así que equipar y castear funcionan igual
 * que cualquier otro Hatsu.
 */
public class CustomHatsuTechnique extends HatsuTechnique {

    private final CustomHatsuData data;

    public CustomHatsuTechnique(String id, CustomHatsuData data) {
        super(id, data.type(), MentorRank.PRINCIPIANTE, data.baseCost(), data.cooldownTicks(), 0.0F);
        this.data = data;
    }

    public CustomHatsuData data() { return data; }

    @Override public String nameKey() { return data.name(); } // nombre libre del jugador (fallback literal)
    @Override public HatsuCastMode castMode() { return data.castMode(); }
    @Override public int maxChargeTicks() { return data.castMode() != HatsuCastMode.CHARGE ? 0
            : data.counterparts().contains(Counterpart.LONG_CHARGE) ? 80 : 40; }
    @Override public float channelCostPerTick(NenType playerType) {
        return costFor(playerType) * NenConfig.COMMON.customChannelCostMult.get().floatValue();
    }
    @Override public int maxChannelTicks() { return data.castMode() == HatsuCastMode.CHANNELED ? 200 : 0; }
    @Override public int castTimeTicks() { return data.castMode() == HatsuCastMode.CAST_TIME ? 40 : 0; }

    @Override
    public boolean execute(ServerPlayer player, INenCapability cap) {
        // Un conjuro tarda y se puede cortar: a cambio, pega más con la misma aura. Nunca tanto como una carga completa.
        float power = data.castMode() == HatsuCastMode.CAST_TIME ? NenConfig.COMMON.customCastTimeDamage.get().floatValue() : 1.0F;
        return apply(player, scaled(data.damage() * power), true);
    }

    @Override
    public boolean executeCharged(ServerPlayer player, INenCapability cap, float chargePct) {
        return apply(player, scaledCharged(data.damage(), chargePct), true);
    }

    /**
     * Canalizada: un pulso cada cierto tiempo. El primero no sale hasta cumplir el plazo, para que un toque rápido no sea
     * una técnica instantánea por una fracción del aura; y la curación, las mejoras y el salto son solo del primero.
     */
    @Override
    public boolean onChannelTick(ServerPlayer player, INenCapability cap, int elapsed) {
        int every = NenConfig.COMMON.customChannelPulse.get(), held = elapsed + 1;
        return held % every != 0 || apply(player, scaled(data.damage()), held == every);
    }

    private boolean apply(ServerPlayer p, float dmg, boolean opening) {
        ServerLevel level = p.serverLevel();
        NenType type = type();
        var cps = data.counterparts();
        // Contrapartes que modulan el efecto: alcance corto, imprecisa, objetivo único.
        double effRange = cps.contains(Counterpart.SHORT_RANGE) ? data.range() * 0.5 : data.range();
        boolean imprecise = cps.contains(Counterpart.IMPRECISE);
        int effJumps = cps.contains(Counterpart.SINGLE_TARGET) ? 0 : Math.max(1, data.jumps());
        Vec3 impact = Aim.point(p, effRange), floor = Aim.ground(p, effRange);
        // Animación elegida (partículas del estilo) alrededor del lanzador.
        AnimStyleFx.play(level, data.animStyle(), p.position().add(0, 1, 0), data.accentColor());
        boolean did = false;
        for (CustomEffect e : data.effects()) {
            switch (e) {
                case PROJECTILE -> {
                    NenProjectile proj = NenProjectile.shoot(p, type, dmg, data.speed(), data.craterRadius() > 0);
                    proj.setPierce(data.pierce()).setHoming(data.homing()).setLifesteal(data.lifesteal());
                    if (data.craterRadius() > 0) proj.setCraterRadius(data.craterRadius());
                    if (imprecise) {
                        Vec3 v = proj.getDeltaMovement();
                        double s = 0.12;
                        proj.setDeltaMovement(v.x + level.getRandom().nextGaussian() * s,
                                v.y + level.getRandom().nextGaussian() * s,
                                v.z + level.getRandom().nextGaussian() * s);
                    }
                    // Multidisparo: proyectiles extra en abanico.
                    int extra = cps.contains(Counterpart.SINGLE_TARGET) ? 0 : data.multishot();
                    for (int k = 0; k < extra; k++) {
                        NenProjectile ex = NenProjectile.shoot(p, type, dmg, data.speed(), false);
                        ex.setPierce(data.pierce());
                        Vec3 v = ex.getDeltaMovement();
                        double ang = Math.toRadians((k % 2 == 0 ? 1 : -1) * (10 + 6 * (k / 2)));
                        double cos = Math.cos(ang), sin = Math.sin(ang);
                        ex.setDeltaMovement(v.x * cos - v.z * sin, v.y, v.x * sin + v.z * cos);
                    }
                    did = true;
                }
                case BEAM -> { NenBeam.cone(level, p, type, effRange, data.beamAngle(), dmg); did = true; }
                case ZONE -> {
                    NenZone.spawn(level, floor, data.radius(), data.durationTicks(), 10, type, p, data.zoneKind(), dmg);
                    did = true;
                }
                case IMPACT -> { NenImpact.apply(level, impact, type, p, dmg); did = true; }
                case PULL -> {
                    NenControl.pull(level, impact, data.radius(), data.pullStrength(), p, type.getColor());
                    did = true;
                }
                case ENSNARE -> {
                    NenControl.ensnare(level, impact, data.radius(), data.durationTicks(), p, type.getColor());
                    did = true;
                }
                case CHAIN -> {
                    LivingEntity aimed = Aim.target(p, effRange), first = aimed != null ? aimed : nearestLookTarget(p, effRange);
                    if (first != null) {
                        NenChain.lightning(level, p, first, type.getColor(), dmg, effJumps, data.chainRange());
                        did = true;
                    }
                }
                case DASH -> { if (!opening || NenDash.blink(p, effRange, type.getColor())) did = true; }
            }
        }
        // Ventajas de utilidad al lanzar.
        if (opening && data.selfHeal() > 0) p.heal(data.selfHeal());
        if (opening && data.selfBuff()) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 0));
        }
        if (data.knockback() > 0) {
            for (LivingEntity t : Aim.near(level, impact, Math.max(2.0, data.radius()), p)) {
                Vec3 away = t.position().subtract(impact);
                double d = away.length();
                if (d > 0.2) {
                    Vec3 v = away.scale(data.knockback() / d);
                    t.push(v.x, 0.25, v.z);
                    t.hurtMarked = true;
                }
            }
        }
        return did;
    }

    /** Ser vivo más cercano dentro del alcance y aproximadamente hacia donde miras. */
    private static LivingEntity nearestLookTarget(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        LivingEntity best = null;
        double bestDist = range;
        for (LivingEntity t : Aim.near(p, range)) {
            Vec3 to = t.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (dist > range || dist < 0.01) continue;
            if (to.normalize().dot(look) > 0.7 && dist < bestDist && p.hasLineOfSight(t)) {
                bestDist = dist;
                best = t;
            }
        }
        return best;
    }
}
