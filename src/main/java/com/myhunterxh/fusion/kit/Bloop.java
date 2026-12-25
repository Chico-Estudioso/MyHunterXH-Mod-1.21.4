package com.myhunterxh.fusion.kit;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.fusion.Fusion;
import com.myhunterxh.fusion.Hush;
import com.myhunterxh.fusion.Job;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.fusion.PairKit;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.network.FusionFxPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Bloop: se traga lo que tiene delante, va por debajo del suelo y se queda con el sonido. */
public final class Bloop extends PairKit {

    private static final int DIVE = 30, ECHO = 160, HUSH = 120, MOST_SOUND = 10;
    private static final double HUSH_RADIUS = 7;

    private int under = -1;
    /** El ruido que lleva dentro: golpes que le han dado y lo que se ha tragado. */
    private int sound;

    public Bloop(Fusion f) { super(f); }

    @Override
    protected boolean press(int slot) {
        return switch (slot) {
            case 1 -> below();
            case 2 -> echo();
            default -> hush();
        };
    }

    // ── Tragar ────────────────────────────────────────────────────────────────

    private Vec3 mouth() { return p.getEyePosition().add(look().scale(1.4)).add(0, -0.3, 0); }

    @Override
    protected boolean hold(int slot, int ticks) {
        Vec3 in = mouth();
        if (ticks % 10 == 0) f.sound("entity.warden.sonic_charge", 0.5F, 0.7F);
        for (int i = 0; i < 3; i++) {
            Vec3 from = in.add(look().scale(2 + f.random().nextDouble() * 7)).add((f.random().nextDouble() - 0.5) * 5, (f.random().nextDouble() - 0.5) * 3, (f.random().nextDouble() - 0.5) * 5);
            Vec3 v = in.subtract(from).scale(0.12);
            level().sendParticles(ParticleTypes.BUBBLE_POP, from.x, from.y, from.z, 0, v.x, v.y, v.z, 1);
        }
        for (LivingEntity e : f.cone(10, 50)) {
            double d = e.position().distanceTo(p.position());
            if (d > 2) f.push(e, p.position().add(ahead().scale(1.3)).subtract(e.position()).normalize().scale(0.42).add(0, 0.04, 0));
        }
        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(10))) {
            Vec3 d = p.position().subtract(item.position());
            if (d.normalize().dot(look()) > -0.5) continue;
            item.setDeltaMovement(d.normalize().scale(0.5).add(0, 0.06, 0));
            item.hurtMarked = true;
        }
        return true;
    }

    @Override
    protected void release(int slot, int ticks) {
        double power = 5.0 + 5.5 * Math.min(1, ticks / 25.0);
        f.sparks(mouth(), 16, 0.6);
        f.sound("entity.generic.eat", 1.0F, 0.4F);
        f.sound("entity.evoker_fangs.attack", 1.0F, 0.6F);
        for (LivingEntity e : f.cone(4.6, 60)) {
            f.hurt(e, power);
            f.pushFrom(e, p.position(), 0.6, 0.3);
            hear(2);
        }
    }

    // ── Desde abajo ───────────────────────────────────────────────────────────

    /** Se hunde y se mueve por debajo; al volver a pulsar, o al acabarse el aire, sale. */
    private boolean below() {
        if (under >= 0) {
            under = DIVE;
            return false;
        }
        sink(DIVE, 10.5, true);
        return false;
    }

    private void sink(int ticks, double base, boolean rests) {
        under = DIVE - ticks;
        f.setUntouchable(ticks + 1);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks + 2, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 3, false, false));
        f.sparks(p.position(), 20, 0.5);
        f.sound("entity.player.splash", 0.8F, 0.6F);
        f.run(new Job() {
            @Override
            public boolean tick(int t) {
                under++;
                if (t % 2 == 0) {
                    show(ParticleTypes.SPLASH, p.position().add(0, 0.1, 0), 6, 0.4, 0.02);
                    f.ring(p.position(), 0.8, 6, 0.3F);
                }
                return under < DIVE;
            }

            @Override
            public void close() {
                under = -1;
                p.removeEffect(MobEffects.INVISIBILITY);
                f.wave(p.position(), 3.5F);
                show(ParticleTypes.SPLASH, p.position().add(0, 0.5, 0), 40, 1.2, 0.2);
                f.sound("entity.player.splash.high_speed", 1.0F, 0.6F);
                for (LivingEntity e : f.near(p.position(), 3.2)) {
                    f.hurt(e, base);
                    f.push(e, new Vec3(0, 0.8, 0));
                }
                if (rests) f.rest(1);
            }
        });
        f.refresh();
    }

    /** En el aire: cae, se mete en el suelo y sale un poco más allá. */
    @Override
    protected void leap() {
        f.restLeap(50);
        Vec3 way = ahead().scale(0.7);
        f.run(t -> {
            f.launch(new Vec3(way.x, -1.5, way.z));
            if (p.onGround()) {
                f.launch(way.scale(2.2));
                if (under < 0) sink(10, 1.5, false);
                return false;
            }
            return t < 40;
        });
    }

    // ── Eco ───────────────────────────────────────────────────────────────────

    private boolean echo() {
        Map<Entity, Vec3> was = new HashMap<>();
        f.wave(p.position().add(0, 0.5, 0), 9);
        f.sound("block.sculk_sensor.clicking", 1.0F, 0.7F);
        f.repeat(ECHO, t -> {
            if (t % 4 != 0) return;
            for (LivingEntity e : Aim.near(p, 28)) {
                Vec3 now = e.position(), before = was.put(e, now);
                if (before != null && before.distanceToSqr(now) > 0.0025) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 16, 0, false, false));
            }
            if (t % 40 == 0) f.sound("entity.warden.heartbeat", 0.6F, 1.2F);
        });
        return true;
    }

    // ── Silencio ──────────────────────────────────────────────────────────────

    private boolean hush() {
        Vec3 at = p.position();
        Hush h = new Hush(level(), at, HUSH_RADIUS);
        f.sound("block.conduit.deactivate", 1.2F, 0.6F);
        f.screen(FusionFxPacket.Kind.LENS, 16, 24);
        f.run(new Job() {
            @Override
            public boolean tick(int t) {
                if (t % 5 == 0) f.ring(at, HUSH_RADIUS, 36, 0.4F);
                if (t < 12) return true; // el aro se ve antes de callar
                if (t == 12) Hush.add(h);
                if (t % 5 != 0) return t < HUSH;
                BossBrain boss = BossArena.brainOf(p.getUUID());
                for (LivingEntity e : f.near(at, HUSH_RADIUS)) {
                    if (Fusion.isBoss(e)) {
                        // Un jefe solo lo nota una parte del rato.
                        if (boss != null && e == boss.boss && t < 12 + Fusion.lasting(e, HUSH)) boss.hush(6);
                    } else if (Aim.hostile(e) || e instanceof Player) {
                        NenControl.silence(e, 8);
                    }
                    if (t % 20 == 0) hear(1);
                }
                return t < HUSH;
            }

            @Override
            public void close() { Hush.remove(h); }
        });
        return true;
    }

    private void hear(int much) {
        sound = Math.min(MOST_SOUND, sound + much);
        f.refresh();
    }

    @Override
    protected void hurt(DamageSource source, float amount) { hear(1); }

    // ── Remate: el sonido guardado ────────────────────────────────────────────

    @Override
    protected int finish() {
        int stored = sound;
        f.sound("entity.warden.sonic_charge", 1.4F, 0.8F);
        f.repeat(16, t -> f.ring(p.position().add(0, 1, 0), 3.0 - t * 0.17, 12, 0.5F));
        f.after(16, () -> {
            Vec3 way = look();
            for (int i = 1; i <= 12; i++) show(ParticleTypes.SONIC_BOOM, p.getEyePosition().add(way.scale(i)), 1, 0, 0);
            f.wave(p.position().add(way), 8);
            f.screen(FusionFxPacket.Kind.LENS, 24, 32);
            f.sound("entity.warden.sonic_boom", 1.6F, 0.8F);
            for (LivingEntity e : f.cone(13, 42)) {
                f.hurt(e, 16 + stored);
                f.push(e, way.scale(1.6).add(0, 0.6, 0));
            }
        });
        return 24;
    }

    @Override
    protected float open(int slot) { return slot == 1 && under >= 0 ? 1 - under / (float) DIVE : 0; }

    @Override
    protected int count(int slot) { return slot == Pair.FINISH ? sound : 0; }
}
