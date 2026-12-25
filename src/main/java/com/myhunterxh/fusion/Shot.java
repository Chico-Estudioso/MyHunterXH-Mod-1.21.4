package com.myhunterxh.fusion;

import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.hatsu.Aim;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * Algo que vuela durante una fusión. A quién da lo decide él, en el servidor; la bola que se ve ({@link NenProjectile}) solo lo sigue. No rompe
 * ni quema el terreno.
 */
public final class Shot implements Job {

    private final Fusion f;
    private Vec3 at, velocity;
    private NenProjectile ball;
    private String shape = "orb";
    private float scale = 1;
    private int color, life = 40, bounces;
    private double radius = 0.5, gravity;
    private boolean pierces;
    private Supplier<Vec3> goal;
    private double turn;
    private BiConsumer<LivingEntity, Integer> onHit = (e, t) -> {};
    private Consumer<Vec3> onEnd = at -> {};
    private IntConsumer each = t -> {};
    private final Set<UUID> struck = new HashSet<>();
    private boolean over;

    private Shot(Fusion f, Vec3 from, Vec3 velocity) {
        this.f = f;
        this.at = from;
        this.velocity = velocity;
        this.color = f.pair.color;
    }

    /** Desde la mano, hacia donde mira. */
    public static Shot ahead(Fusion f, double speed) { return from(f, f.p.getEyePosition().add(f.p.getLookAngle().scale(0.6)).add(0, -0.25, 0), f.p.getLookAngle().scale(speed)); }

    public static Shot from(Fusion f, Vec3 from, Vec3 velocity) { return new Shot(f, from, velocity); }

    /** Cómo se ve: «orb», «disc», «bomb», «dart», «lance», «star» o «beam». */
    public Shot look(String shape, float scale) {
        this.shape = shape;
        this.scale = scale;
        return this;
    }

    public Shot color(int color) { this.color = color; return this; }
    public Shot life(int ticks) { this.life = ticks; return this; }
    public Shot radius(double radius) { this.radius = radius; return this; }
    public Shot gravity(double perTick) { this.gravity = perTick; return this; }
    /** Atraviesa a quien da y sigue. */
    public Shot piercing() { this.pierces = true; return this; }
    /** Veces que rebota en un bloque antes de acabar. */
    public Shot bouncing(int times) { this.bounces = times; return this; }

    /** Se va girando hacia ese sitio, esa parte de lo que le falta en cada tick (0..1). */
    public Shot toward(Supplier<Vec3> goal, double turn) {
        this.goal = goal;
        this.turn = turn;
        return this;
    }

    /** Al dar a alguien, con los ticks que llevaba volando. */
    public Shot onHit(BiConsumer<LivingEntity, Integer> action) { this.onHit = action; return this; }
    /** Donde acaba: contra un bloque, en quien da o en el aire. */
    public Shot onEnd(Consumer<Vec3> action) { this.onEnd = action; return this; }
    public Shot each(IntConsumer action) { this.each = action; return this; }

    public Shot fire() {
        f.run(this);
        return this;
    }

    public Vec3 at() { return at; }
    public Vec3 velocity() { return velocity; }
    public void turnTo(Vec3 velocity) { this.velocity = velocity; }
    /** Puede volver a dar a los que ya ha dado. */
    public void forget() { struck.clear(); }
    public void finish() { over = true; }

    @Override
    public boolean tick(int t) {
        if (over || t >= life) return end();
        each.accept(t);
        if (over) return end();
        if (goal != null) {
            Vec3 to = goal.get();
            if (to != null) {
                Vec3 want = to.subtract(at);
                if (want.lengthSqr() > 1.0E-4) velocity = velocity.add(want.normalize().scale(velocity.length()).subtract(velocity).scale(turn));
            }
        }
        velocity = velocity.add(0, -gravity, 0);
        Vec3 next = at.add(velocity);
        BlockHitResult wall = f.level().clip(new ClipContext(at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, f.p));
        boolean blocked = wall.getType() != HitResult.Type.MISS;
        if (blocked) next = wall.getLocation();
        for (LivingEntity e : Aim.near(f.level(), at.lerp(next, 0.5), at.distanceTo(next) / 2 + radius + 1, f.p)) {
            if (struck.contains(e.getUUID()) || !touches(e, at, next)) continue;
            struck.add(e.getUUID());
            onHit.accept(e, t);
            if (!pierces) {
                at = e.getBoundingBox().getCenter();
                return end();
            }
        }
        at = next;
        if (blocked) {
            if (bounces-- <= 0) return end();
            Direction.Axis side = wall.getDirection().getAxis();
            velocity = new Vec3(side == Direction.Axis.X ? -velocity.x : velocity.x, side == Direction.Axis.Y ? -velocity.y : velocity.y,
                    side == Direction.Axis.Z ? -velocity.z : velocity.z);
            at = at.add(velocity.normalize().scale(0.1));
            struck.clear();
        }
        draw();
        return true;
    }

    private boolean touches(LivingEntity e, Vec3 from, Vec3 to) {
        var box = e.getBoundingBox().inflate(radius);
        return box.contains(from) || box.contains(to) || box.clip(from, to).isPresent();
    }

    private void draw() {
        if (ball == null || ball.isRemoved()) ball = NenProjectile.trainingBall(f.level(), at, velocity, color, scale).setShape(shape);
        ball.setPos(at.x, at.y, at.z);
        ball.setDeltaMovement(velocity);
        ball.hasImpulse = true;
    }

    private boolean end() {
        if (!over) over = true;
        onEnd.accept(at);
        return false;
    }

    @Override
    public void close() {
        over = true;
        if (ball != null) ball.discard();
    }
}
