package com.myhunterxh.fusion.kit;

import com.myhunterxh.fusion.Ailment;
import com.myhunterxh.fusion.Fusion;
import com.myhunterxh.fusion.PairKit;
import com.myhunterxh.fusion.Shot;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.NenControl;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Kukulkán: viento, lluvia y cambiar las cosas de sitio. */
public final class Kukulkan extends PairKit {

    private static final int CURTAIN_TICKS = 140, DIVE_OPEN = 36, MOST_CUTS = 6;
    private static final double[] DIVE = {3.8, 3.4, 3.0};

    private int dives, diveOpen;
    private boolean diving;
    /** Ticks que lleva la cortina, o -1, y si ya va con quien la puso. */
    private int curtain = -1;
    private boolean follows;
    private Vec3 curtainAt = Vec3.ZERO;
    /** Lo que ha tirado cada uno desde que empezó la fusión. */
    private final Map<UUID, Integer> thrown = new HashMap<>();
    private final Set<UUID> seen = new HashSet<>();

    public Kukulkan(Fusion f) { super(f); }

    @Override
    protected boolean press(int slot) {
        return switch (slot) {
            case 0 -> whirl();
            case 1 -> dive();
            case 2 -> curtain();
            default -> swap();
        };
    }

    private boolean whirl() {
        Vec3 at = Aim.ground(p, 16);
        f.sound("entity.breeze.wind_burst", at, 1.0F, 0.7F);
        f.repeat(40, t -> {
            for (int i = 0; i < 5; i++) {
                double h = f.random().nextDouble() * 3.2, a = t * 0.55 + i * 1.3 + h, r = 0.6 + h * 0.75;
                Vec3 spot = at.add(Math.cos(a) * r, h, Math.sin(a) * r);
                f.glow(spot, 0.4F);
                if (i == 0) show(ParticleTypes.CLOUD, spot, 1, 0.1, 0.01);
            }
            for (LivingEntity e : f.near(at.add(0, 1, 0), 3.2)) {
                Vec3 in = at.subtract(e.position());
                if (in.length() > 0.6) f.push(e, new Vec3(in.x * 0.18, Math.min(0.15, e.getDeltaMovement().y + 0.05), in.z * 0.18));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Fusion.lasting(e, 30), 2));
                if (t % 5 == 0) f.hurt(e, 1.0);
            }
        });
        return true;
    }

    // ── Caída ─────────────────────────────────────────────────────────────────

    /** En el suelo, primero sube; la siguiente pulsación baja. Cada vez que da a alguien puede repetir. */
    private boolean dive() {
        if (diving) return false;
        if (p.onGround()) {
            Vec3 way = ahead().scale(0.35);
            f.launch(new Vec3(way.x, 1.0, way.z));
            diveOpen = DIVE_OPEN;
            f.sound("entity.breeze.jump", 1.0F, 1.0F);
            f.refresh();
            return false;
        }
        diving = true;
        LivingEntity aim = f.someone(14);
        Vec3 way = aim == null ? look().multiply(0.8, 0, 0.8) : aim.position().subtract(p.position()).multiply(0.22, 0, 0.22);
        f.sound("item.trident.riptide_2", 0.8F, 1.3F);
        f.run(t -> {
            f.launch(new Vec3(Math.clamp(way.x, -1.3, 1.3), -1.4, Math.clamp(way.z, -1.3, 1.3)));
            f.sparks(p.position().add(0, 1.6, 0), 3, 0.25);
            List<LivingEntity> hit = f.near(p.position(), 2.3);
            if (!hit.isEmpty()) {
                for (LivingEntity e : hit) {
                    f.hurt(e, DIVE[dives]);
                    f.push(e, new Vec3(0, -0.4, 0));
                }
                f.wave(p.position(), 3);
                f.sound("item.mace.smash_air", 1.0F, 1.0F + dives * 0.2F);
                f.launch(new Vec3(0, 0.95, 0));
                land(true);
                return false;
            }
            if (t < 30 && !p.onGround()) return true;
            f.wave(p.position(), 2);
            land(false);
            return false;
        });
        return false;
    }

    private void land(boolean struck) {
        diving = false;
        if (struck && ++dives < DIVE.length) {
            diveOpen = DIVE_OPEN;
            f.refresh();
            return;
        }
        dives = 0;
        diveOpen = 0;
        f.rest(1);
    }

    // ── Cortina ───────────────────────────────────────────────────────────────

    private boolean curtain() {
        if (curtain >= 0) {
            follows = !follows;
            f.sound("block.pointed_dripstone.drip_water", 1.0F, 1.2F);
            return false;
        }
        curtain = 0;
        follows = false;
        curtainAt = p.position().add(ahead().scale(3.2));
        Map<UUID, Integer> cuts = new HashMap<>();
        f.sound("weather.rain", 0.6F, 1.5F);
        f.run(new com.myhunterxh.fusion.Job() {
            @Override
            public boolean tick(int t) {
                curtain = t;
                if (follows) curtainAt = curtainAt.lerp(p.position(), 0.35);
                Vec3 middle = curtainAt.add(0, 1.3, 0);
                for (int i = 0; i < 7; i++) {
                    double a = f.random().nextDouble() * Math.PI * 2;
                    show(ParticleTypes.FALLING_WATER, curtainAt.add(Math.cos(a) * 2.2, f.random().nextDouble() * 2.8, Math.sin(a) * 2.2), 1, 0, 0);
                }
                if (t % 4 == 0) f.ring(curtainAt, 2.3, 10, 0.25F);
                for (Projectile shot : level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(12), s -> s.isAlive() && s.position().distanceTo(middle) < 2.8)) {
                    if (shot.getOwner() == null || Aim.friend(p, shot.getOwner())) continue;
                    show(ParticleTypes.SPLASH, shot.position(), 8, 0.2, 0.1);
                    f.sound("entity.player.splash.high_speed", shot.position(), 0.6F, 1.6F);
                    shot.discard();
                }
                if (t % 12 == 0) {
                    for (LivingEntity e : f.near(middle, 2.6)) {
                        if (cuts.merge(e.getUUID(), 1, Integer::sum) > MOST_CUTS) continue;
                        f.hurt(e, 1.1);
                        if (cuts.get(e.getUUID()) % 2 == 1) Ailment.BLEEDING.add(e);
                    }
                }
                return t < CURTAIN_TICKS;
            }

            @Override
            public void close() {
                curtain = -1;
                f.rest(2);
            }
        });
        return false;
    }

    // ── Trueque ───────────────────────────────────────────────────────────────

    /** Un proyectil y quien lo tiró; agachándose, los dos últimos enemigos; y si no, quien lo usa y a quien mira. */
    private boolean swap() {
        Projectile shot = incoming();
        if (shot != null) {
            LivingEntity from = (LivingEntity) shot.getOwner();
            trace(shot.position(), from.getBoundingBox().getCenter());
            if (shot instanceof NenProjectile nen) {
                nen.bounce(p);
                if (!nen.isRemoved()) nen.setPos(from.getEyePosition().add(p.getEyePosition().subtract(from.getEyePosition()).normalize().scale(2.5)));
            } else {
                Vec3 v = shot.getDeltaMovement();
                shot.setPos(from.getEyePosition().subtract(v.scale(-2.5 / Math.max(0.1, v.length()))));
                shot.setOwner(p);
                shot.setDeltaMovement(v.scale(-1.2));
                shot.hurtMarked = true;
            }
            dizzy(from); // le pilla por sorpresa: ni se aparta ni se libra por haber recibido un golpe hace nada
            from.invulnerableTime = 0;
            return true;
        }
        LivingEntity seen = f.target(24), before = f.last();
        if (seen == null) {
            f.say("nobody");
            return false;
        }
        if (p.isShiftKeyDown() && before != null && before != seen && !Fusion.isBoss(seen) && !Fusion.isBoss(before)
                && !(seen instanceof net.minecraft.world.entity.player.Player) && !(before instanceof net.minecraft.world.entity.player.Player)) {
            Vec3 a = seen.position(), b = before.position();
            put(seen, b);
            put(before, a);
            trace(a, b);
            dizzy(before);
        } else if (Fusion.isBoss(seen)) {
            // A un jefe no lo mueve nadie: aparece quien lo usa, a su espalda.
            Vec3 back = seen.position().subtract(Vec3.directionFromRotation(0, seen.getYRot()).scale(seen.getBbWidth() / 2 + 1.4));
            if (!fits(back)) {
                f.say("no_room");
                return false;
            }
            trace(p.position(), back);
            put(p, back);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, seen.getEyePosition());
        } else {
            Vec3 a = p.position(), b = seen.position();
            put(p, b);
            put(seen, a);
            trace(a, b);
        }
        dizzy(seen);
        return true;
    }

    private Projectile incoming() {
        Projectile best = null;
        double least = Math.cos(Math.toRadians(14));
        for (Projectile s : level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(24), s -> s.isAlive() && s.getOwner() instanceof LivingEntity from && from.isAlive() && !Aim.friend(p, from))) {
            Vec3 to = s.position().subtract(p.getEyePosition());
            if (to.normalize().dot(look()) >= least && p.hasLineOfSight(s) && (best == null || s.distanceToSqr(p) < best.distanceToSqr(p))) best = s;
        }
        return best;
    }

    private boolean fits(Vec3 at) { return level().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at)); }

    private static void put(Entity e, Vec3 at) {
        if (e.isPassenger()) e.stopRiding();
        e.teleportTo(at.x, at.y, at.z);
        e.setDeltaMovement(Vec3.ZERO);
        e.resetFallDistance();
    }

    private void dizzy(LivingEntity e) {
        Ailment.OFF_BALANCE.raise(e, 2);
        NenControl.bind(e, 16);
    }

    private void trace(Vec3 a, Vec3 b) {
        f.line(a.add(0, 1, 0), b.add(0, 1, 0), 0.35F);
        f.sparks(a.add(0, 1, 0), 14, 0.4);
        f.sparks(b.add(0, 1, 0), 14, 0.4);
        f.sound("entity.enderman.teleport", 0.9F, 1.5F);
    }

    // ── Remate: todo lo que ha volado vuelve a su dueño ───────────────────────

    @Override
    protected int finish() {
        List<LivingEntity> who = new ArrayList<>();
        for (LivingEntity e : f.near(p.position(), 24)) if (Aim.hostile(e)) who.add(e);
        if (who.isEmpty()) {
            f.say("nobody");
            return 0;
        }
        who.sort(java.util.Comparator.comparingDouble(p::distanceToSqr));
        int most = Math.min(8, who.size());
        f.sound("entity.breeze.wind_burst", 1.4F, 0.5F);
        for (int i = 0; i < most; i++) {
            LivingEntity e = who.get(i);
            double each = 2.8 + 0.24 * Math.min(5, thrown.getOrDefault(e.getUUID(), 0));
            for (int n = 0; n < 6; n++) {
                int turn = n;
                f.after(10 + n * 5, () -> {
                    if (!e.isAlive()) return;
                    double a = Math.PI * 2 * turn / 6;
                    Vec3 middle = e.getBoundingBox().getCenter(), from = f.clear(middle, middle.add(Math.cos(a) * 6, 4, Math.sin(a) * 6));
                    Shot.from(f, from, middle.subtract(from).normalize().scale(1.1)).look("dart", 1.0F)
                            .toward(() -> e.getBoundingBox().getCenter(), 0.5).life(24).onHit((x, t) -> f.hurt(x, each)).fire();
                });
            }
        }
        return 70;
    }

    @Override
    protected void tick() {
        if (diveOpen > 0 && --diveOpen == 0 && !diving) {
            if (dives > 0) f.rest(1);
            dives = 0;
            f.refresh();
        }
        if (f.age() % 3 != 0) return;
        for (Projectile s : level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(20), s -> s.getOwner() instanceof LivingEntity && s.getOwner() != p)) {
            if (seen.add(s.getUUID())) thrown.merge(s.getOwner().getUUID(), 1, Integer::sum);
        }
    }

    @Override
    protected float open(int slot) {
        return slot == 1 ? diveOpen / (float) DIVE_OPEN : slot == 2 && curtain >= 0 ? 1 - curtain / (float) CURTAIN_TICKS : 0;
    }
}
