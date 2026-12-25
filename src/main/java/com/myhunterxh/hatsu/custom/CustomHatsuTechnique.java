package com.myhunterxh.hatsu.custom;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hatsu.NenBeam;
import com.myhunterxh.hatsu.NenChain;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.hatsu.NenDash;
import com.myhunterxh.hatsu.NenImpact;
import com.myhunterxh.hatsu.NenSeed;
import com.myhunterxh.hatsu.NenZone;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.mau.MauEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Técnica Hatsu <b>creada por el jugador</b>. Se construye desde una {@link CustomHatsuData} y despacha
 * a las primitivas de efecto según los efectos elegidos. Reutiliza todo el pipeline de {@link
 * HatsuTechnique} (coste, cooldown, maestría, modos de casteo), así que equipar y castear funcionan igual
 * que cualquier otro Hatsu.
 */
public class CustomHatsuTechnique extends HatsuTechnique {

    private static final int ECHO_TICKS = 20;

    private final CustomHatsuData data;

    public CustomHatsuTechnique(String id, CustomHatsuData data) {
        super(id, data.type(), MentorRank.PRINCIPIANTE, data.counterparts().contains(Counterpart.BLOOD) ? 0.0F : HatsuBalance.aura(data), HatsuBalance.rest(data), 0.0F);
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
        return pay(player, 1) && apply(player, scaled(strength(cap) * power * beat(player)), true, false);
    }

    /** Lo que pega antes de la carga y la maestría. Cumplir un voto también da fuerza. */
    private float strength(INenCapability cap) { return (float) HatsuBalance.hit(data) * cap.expedition().vow().strength(); }

    /** Con el compás de Nana solo sale entera si se lanza a tiempo. */
    private float beat(ServerPlayer p) {
        return data.counterparts().contains(Counterpart.COMPASS) ? Compass.strike(p, id(), maxChargeTicks() + castTimeTicks()) : 1.0F;
    }

    /** Con el pacto de sangre no se gasta aura: se gasta vida. False si no hay bastante, y entonces no sale. */
    private boolean pay(ServerPlayer p, float times) {
        if (!data.counterparts().contains(Counterpart.BLOOD)) return true;
        float cost = Math.max(1.0F, bloodCost(data) * times);
        if (p.getHealth() <= cost + 1.0F) return fail(p, "blood", Math.round(Math.ceil(cost / 2.0F)));
        p.setHealth(p.getHealth() - cost);
        p.serverLevel().sendParticles(ParticleTypes.DAMAGE_INDICATOR, p.getX(), p.getY() + 1, p.getZ(), 4, 0.3, 0.3, 0.3, 0.05);
        return true;
    }

    /** Vida que pide el pacto de sangre en vez del aura. */
    public static float bloodCost(CustomHatsuData data) { return HatsuBalance.aura(data) * 0.12F; }

    @Override
    public boolean executeCharged(ServerPlayer player, INenCapability cap, float chargePct) {
        return pay(player, 1.0F + chargePct * NenConfig.COMMON.hatsuChargeCostMult.get().floatValue()) && apply(player, scaledCharged(strength(cap) * beat(player), chargePct), true, false);
    }

    /**
     * Canalizada: un pulso cada cierto tiempo. El primero no sale hasta cumplir el plazo, para que un toque rápido no sea
     * una técnica instantánea por una fracción del aura; y la curación, las mejoras y el salto son solo del primero.
     */
    @Override
    public boolean onChannelTick(ServerPlayer player, INenCapability cap, int elapsed) {
        int every = NenConfig.COMMON.customChannelPulse.get(), held = elapsed + 1;
        if (held % every != 0) return true;
        return pay(player, every * NenConfig.COMMON.customChannelCostMult.get().floatValue())
                && apply(player, scaled(strength(cap) * NenConfig.COMMON.customChannelDamage.get().floatValue()), held == every, false);
    }

    /** {@code hit}: el golpe entero, antes de repartirlo entre los efectos. {@code opening}: si no, ni cura, ni salta, ni planta. */
    private boolean apply(ServerPlayer p, float hit, boolean opening, boolean echo) {
        float dmg = (float) (hit * HatsuBalance.share(data));
        ServerLevel level = p.serverLevel();
        NenType type = type();
        var cps = data.counterparts();
        // Contrapartes que modulan el efecto: alcance corto, imprecisa, objetivo único.
        double effRange = cps.contains(Counterpart.SHORT_RANGE) ? data.range() * 0.5 : data.range();
        boolean imprecise = cps.contains(Counterpart.IMPRECISE);
        int effJumps = cps.contains(Counterpart.SINGLE_TARGET) ? 1 : Math.max(1, data.jumps());
        Vec3 impact = Aim.point(p, effRange), floor = Aim.ground(p, effRange);
        // Animación elegida (partículas del estilo) alrededor del lanzador.
        AnimStyleFx.play(level, data.animStyle(), p.position().add(0, 1, 0), data.accentColor());
        boolean did = false;
        for (CustomEffect e : data.effects()) {
            // Cada efecto y cada eco cuentan: sin esto, Minecraft se comería los golpes que llegan seguidos.
            if (CustomEffect.HARMFUL.contains(e)) Aim.near(p, 48).forEach(t -> t.invulnerableTime = 0);
            switch (e) {
                case PROJECTILE -> {
                    NenProjectile proj = NenProjectile.shoot(p, type, dmg, data.speed(), data.craterRadius() > 0);
                    proj.setVolley(true).setPierce(data.pierce()).setHoming(data.homing()).setLifesteal(data.lifesteal(), 10.0F * data.lifesteal());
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
                        ex.setVolley(true).setPierce(data.pierce()).sharing(proj); // a uno solo no le da más de uno
                        Vec3 v = ex.getDeltaMovement();
                        double ang = Math.toRadians((k % 2 == 0 ? 1 : -1) * (10 + 6 * (k / 2)));
                        double cos = Math.cos(ang), sin = Math.sin(ang);
                        ex.setDeltaMovement(v.x * cos - v.z * sin, v.y, v.x * sin + v.z * cos);
                    }
                    if (data.mirror()) behind(p, () -> NenProjectile.shoot(p, type, dmg, data.speed(), false)
                            .setVolley(true).setPierce(data.pierce()).setHoming(data.homing()).sharing(proj));
                    did = true;
                }
                case BEAM -> {
                    List<LivingEntity> front = NenBeam.inCone(p, effRange, data.beamAngle());
                    NenBeam.cone(level, p, type, effRange, data.beamAngle(), dmg);
                    if (data.mirror()) behind(p, () -> {
                        NenBeam.inCone(p, effRange, data.beamAngle()).stream().filter(t -> !front.contains(t))
                                .forEach(t -> t.hurtServer(level, p.damageSources().playerAttack(p), dmg));
                        NenBeam.spray(level, p, type.getColor(), effRange, data.beamAngle(), null);
                    });
                    did = true;
                }
                case ZONE -> {
                    int ticks = data.castMode() == HatsuCastMode.CHANNELED ? Math.min(40, data.durationTicks()) : data.durationTicks();
                    float each = (float) (dmg * HatsuBalance.zoneTotal(data) * 10 / ticks); // el daño es el de quedarse hasta el final
                    boolean soft = data.zoneKind() == NenZone.Kind.FROST || data.zoneKind() == NenZone.Kind.POISON; // estas quitan la mitad y estorban
                    NenZone.spawn(level, floor, data.radius(), ticks, 10, type, p, data.zoneKind(), soft ? each * 1.7F : each);
                    did = true;
                }
                case IMPACT -> {
                    Aim.near(level, impact, 3.0, p).forEach(t -> t.hurtServer(level, p.damageSources().playerAttack(p), dmg));
                    NenImpact.apply(level, impact, type, p, dmg);
                    did = true;
                }
                case SEED -> {
                    if (opening) plant(level, p, floor, dmg);
                    did = true;
                }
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
        if (!echo && data.echo() > 0 && did) echo(level, p, () -> apply(p, hit * data.echo(), false, true));
        // Ventajas de utilidad al lanzar.
        if (opening && data.selfHeal() > 0) p.heal(data.selfHeal());
        if (opening && data.selfBuff()) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 0));
        }
        if (opening && data.shield() > 0) p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, data.shield() - 1));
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

    /** El reflejo de Numa: lo mismo, como si mirara hacia atrás. A nadie le dan los dos. */
    private static void behind(ServerPlayer p, Runnable shot) {
        float yaw = p.getYRot(), head = p.getYHeadRot();
        p.setYRot(yaw + 180);
        p.setYHeadRot(head + 180);
        try {
            shot.run();
        } finally {
            p.setYRot(yaw);
            p.setYHeadRot(head);
        }
    }

    /** La semilla se queda en el suelo. Con eco, estalla dos veces. */
    private void plant(ServerLevel level, ServerPlayer p, Vec3 floor, float dmg) {
        double radius = data.radius();
        int color = type().getColor();
        float hit = (float) (dmg * HatsuBalance.SEED);
        NenSeed.plant(level, p, floor, radius, color, () -> {
            asHatsu(id(), () -> NenSeed.burst(level, p, floor, radius + 1, color, hit));
            if (data.echo() > 0) echo(level, p, () -> NenSeed.burst(level, p, floor, radius + 1, color, hit * data.echo()));
        });
    }

    /** Un segundo después, si quien la lanzó sigue ahí. */
    private void echo(ServerLevel level, ServerPlayer p, Runnable again) {
        int[] left = {ECHO_TICKS};
        MauEffects.add(() -> {
            if (--left[0] > 0) return true;
            if (p.isAlive() && !p.isRemoved() && p.level() == level) {
                level.playSound(null, p.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.5F, 1.6F);
                asHatsu(id(), again);
            }
            return false;
        });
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
