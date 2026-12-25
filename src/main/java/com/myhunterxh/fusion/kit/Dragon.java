package com.myhunterxh.fusion.kit;

import com.myhunterxh.fusion.Fusion;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.fusion.PairKit;
import com.myhunterxh.fusion.Shot;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.HatsuImpact;
import com.myhunterxh.hatsu.NenControl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Dragón: fuego que se sopla, que cae y que va por debajo del suelo, y lo que toca pesa lo que él diga. */
public final class Dragon extends PairKit {

    private static final int MOST_WEIGHT = 5;

    /** El peso reunido: cada enemigo al que ha vuelto montaña. */
    private int weight;

    public Dragon(Fusion f) { super(f); }

    @Override
    protected boolean press(int slot) {
        return switch (slot) {
            case 1 -> rain();
            case 2 -> buried();
            default -> hoard();
        };
    }

    // ── Llamarada ─────────────────────────────────────────────────────────────

    private void breath(double range, double half, int flames) {
        Vec3 from = p.getEyePosition().add(look().scale(0.7)).add(0, -0.2, 0);
        double wide = Math.tan(Math.toRadians(half)) * 0.8;
        for (int i = 0; i < flames; i++) {
            Vec3 v = look().add(f.random().nextGaussian() * wide * 0.5, f.random().nextGaussian() * wide * 0.4, f.random().nextGaussian() * wide * 0.5).scale(range * 0.075);
            level().sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 0, v.x, v.y, v.z, 1);
        }
        f.glow(from.add(look().scale(range * f.random().nextDouble())), 0.7F);
    }

    @Override
    protected boolean hold(int slot, int ticks) {
        breath(8, 24, 8);
        if (ticks % 5 == 0) f.sound("entity.blaze.shoot", 0.5F, 0.7F);
        if (ticks % 4 == 3) {
            for (LivingEntity e : f.cone(8, 24)) {
                f.hurt(e, 0.75);
                e.igniteForSeconds(3);
            }
        }
        return true;
    }

    // ── Lluvia ────────────────────────────────────────────────────────────────

    /** Caen desde detrás de a quien mira y vienen hacia quien las llama. No rompen el terreno. */
    private boolean rain() {
        LivingEntity e = f.someone(22);
        Vec3 spot = e != null ? e.position() : Aim.ground(p, 22), back = spot.subtract(p.position()).multiply(1, 0, 1);
        Vec3 away = back.lengthSqr() < 0.01 ? ahead() : back.normalize();
        f.sound("entity.ender_dragon.flap", 1.2F, 0.6F);
        f.repeat(8, t -> f.ring(spot, 2.4, 16, 0.35F));
        for (int i = 0; i < 8; i++) {
            f.after(8 + i * 5, () -> {
                Vec3 aim = (e != null && e.isAlive() ? e.position() : spot).add(f.random().nextGaussian() * 0.7, 0.3, f.random().nextGaussian() * 0.7);
                Vec3 from = f.clear(aim, aim.add(away.scale(6)).add(0, 9, 0)); // bajo techo, caen desde el techo
                Shot.from(f, from, aim.subtract(from).normalize().scale(1.15)).look("bomb", 1.5F).life(26).each(t -> {}).onEnd(at -> {
                    show(ParticleTypes.EXPLOSION, at, 1, 0, 0);
                    show(ParticleTypes.LAVA, at, 5, 0.4, 0);
                    f.sound("entity.generic.explode", at, 0.5F, 1.2F);
                    for (LivingEntity x : f.near(at, 1.9)) {
                        f.hurt(x, 1.3);
                        x.igniteForSeconds(3);
                    }
                }).fire();
            });
        }
        return true;
    }

    // ── Fuego enterrado ───────────────────────────────────────────────────────

    private boolean buried() {
        LivingEntity e = f.last() != null ? f.last() : f.someone(24);
        if (e == null) {
            f.say("nobody");
            return false;
        }
        f.sound("item.firecharge.use", 1.0F, 0.6F);
        Vec3[] at = {p.position()};
        f.run(t -> {
            if (!e.isAlive()) return false;
            Vec3 d = e.position().subtract(at[0]).multiply(1, 0, 1);
            double far = d.length();
            at[0] = floor(at[0].add(far < 0.6 ? Vec3.ZERO : d.scale(Math.min(0.7, far) / far)));
            show(ParticleTypes.SMALL_FLAME, at[0].add(0, 0.1, 0), 4, 0.25, 0.01);
            if (t % 3 == 0) show(ParticleTypes.SMOKE, at[0], 2, 0.2, 0.01);
            if (far > 0.9) return t < 70;
            for (double y = 0; y < 3.5; y += 0.4) show(ParticleTypes.FLAME, at[0].add(0, y, 0), 5, 0.3, 0.04);
            f.sound("entity.blaze.shoot", at[0], 1.0F, 0.5F);
            for (LivingEntity x : f.near(at[0].add(0, 1, 0), 1.8)) {
                f.hurt(x, 6.0);
                f.push(x, new Vec3(0, 0.6, 0));
                x.igniteForSeconds(4);
            }
            return false;
        });
        return true;
    }

    private Vec3 floor(Vec3 at) {
        BlockHitResult hit = level().clip(new ClipContext(at.add(0, 1.6, 0), at.add(0, -6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
    }

    // ── Tesoro ────────────────────────────────────────────────────────────────

    /** Lo que toca pesa como una montaña; agachándose, como una pluma. */
    private boolean hoard() {
        LivingEntity e = f.target(5.5);
        if (e == null) {
            f.say("nobody");
            return false;
        }
        f.p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        if (p.isShiftKeyDown()) {
            f.push(e, look().scale(0.8).add(0, 1.3, 0));
            e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, Fusion.lasting(e, 80), 0));
            show(ParticleTypes.CLOUD, e.position(), 14, 0.4, 0.05);
            f.sound("entity.breeze.jump", 1.0F, 1.4F);
            return true;
        }
        if (weight < MOST_WEIGHT) weight++;
        boolean flying = !e.onGround();
        f.hurt(e, flying ? 4.0 : 1.5);
        NenControl.bind(e, 60);
        f.push(e, new Vec3(0, -2.2, 0)); // lo último: el golpe lo levantaría
        show(ParticleTypes.WAX_ON, e.getBoundingBox().getCenter(), 24, 0.5, 0.1);
        f.wave(e.position(), 2.5F);
        f.sound("block.anvil.land", 0.8F, 0.6F);
        return true;
    }

    /** Salto con caída que abre el suelo. */
    @Override
    protected void leap() {
        f.restLeap(60);
        f.run(t -> {
            f.launch(new Vec3(look().x * 0.5, -2.0, look().z * 0.5));
            if (!p.onGround()) return t < 40;
            f.wave(p.position(), 4.5F);
            show(ParticleTypes.EXPLOSION, p.position(), 2, 0.6, 0);
            f.sound("item.mace.smash_ground_heavy", 1.0F, 0.8F);
            for (LivingEntity e : f.near(p.position(), 3.5)) {
                f.hurt(e, 2.0);
                f.pushFrom(e, p.position(), 0.6, 0.5);
            }
            HatsuImpact.crater(level(), BlockPos.containing(p.position()).below(), 1);
            return false;
        });
    }

    // ── Remate: aliento con el peso reunido ───────────────────────────────────

    @Override
    protected int finish() {
        double each = 1.6 + 0.25 * weight;
        f.sound("entity.ender_dragon.growl", 1.2F, 0.7F);
        f.run(t -> {
            if (t < 14) {
                f.sparks(p.getEyePosition().add(look()), 6, 0.4);
                return true;
            }
            breath(13, 28, 16 + weight * 3);
            if (t % 5 == 0) {
                f.sound("entity.ender_dragon.shoot", 0.8F, 0.6F);
                for (LivingEntity e : f.cone(13, 28)) {
                    f.hurt(e, each);
                    f.push(e, look().scale(0.12));
                    e.igniteForSeconds(4);
                }
            }
            return t < 60;
        });
        return 64;
    }

    @Override
    protected int count(int slot) { return slot == Pair.POWER || slot == Pair.FINISH ? weight : 0; }
}
