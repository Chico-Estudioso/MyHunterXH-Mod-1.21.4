package com.myhunterxh.fusion.kit;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.fusion.Fusion;
import com.myhunterxh.fusion.Job;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.fusion.PairKit;
import com.myhunterxh.fusion.Shot;
import com.myhunterxh.fusion.Stillness;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.network.FusionFxPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Pegaso: el que juega con los segundos. Ve dónde vas a estar, vuelve a donde estaba y, si le dejas cargar, los para. */
public final class Pegasus extends PairKit {

    /** Cuánto adelanta, y lo que tiene para aceptarlo. */
    private static final int AHEAD = 30, OFFER = 90, CHARGE = 20;
    private static final double REACH = 24;

    private record Past(Vec3 at, float yaw, float pitch, float health) {}

    private final Deque<Past> past = new ArrayDeque<>();
    private final Map<LivingEntity, Vec3> spots = new HashMap<>();
    /** Dónde estaba cada uno hace un momento, de cinco a diez ticks atrás, y lo último que se ha mirado. */
    private Map<LivingEntity, Vec3> before = Map.of(), latest = Map.of();
    private int beforeAt, latestAt;
    private int offer;
    private int steps;
    /** Ticks que lleva cargando el remate, o -1. */
    private int charging = -1;
    private final List<Entity> stopped = new ArrayList<>();

    public Pegasus(Fusion f) { super(f); }

    @Override
    protected boolean press(int slot) {
        return switch (slot) {
            case 0 -> skip();
            case 1 -> quill();
            case 2 -> bodiless();
            default -> stepBack();
        };
    }

    // ── Adelanto ──────────────────────────────────────────────────────────────

    /** Primero enseña dónde va a estar cada uno; al aceptar, ya están ahí. Un jefe no se mueve: pierde el hilo un momento. */
    private boolean skip() {
        if (offer > 0) {
            accept();
            return true;
        }
        List<FusionFxPacket.Spot> seen = new ArrayList<>();
        for (LivingEntity e : Aim.near(p, 20)) {
            if (!(e instanceof Mob) || !Aim.hostile(e)) continue;
            Vec3 to = Fusion.isBoss(e) ? e.position() : guess(e);
            spots.put(e, to);
            seen.add(new FusionFxPacket.Spot(e.getId(), to, e.getYRot()));
        }
        if (spots.isEmpty()) {
            f.say("nobody");
            return false;
        }
        offer = OFFER;
        PacketDistributor.sendToPlayer(p, new FusionFxPacket(FusionFxPacket.Kind.GHOSTS, p.getId(), OFFER, seen));
        PacketDistributor.sendToPlayer(p, FusionFxPacket.plain(FusionFxPacket.Kind.WAVE, p, OFFER));
        f.sound("block.bell.resonate", 0.8F, 1.6F);
        f.refresh();
        return false;
    }

    /** Dónde estará si sigue como va, sin atravesar nada. */
    private Vec3 guess(LivingEntity e) {
        Vec3 was = before.getOrDefault(e, e.position()), step = e.position().subtract(was).multiply(1, 0, 1).scale(1.0 / Math.max(1, f.age() - beforeAt));
        if (step.length() < 0.02 && e instanceof Mob mob && mob.getTarget() != null) step = mob.getTarget().position().subtract(e.position()).multiply(1, 0, 1).normalize().scale(0.12);
        Vec3 best = e.position();
        for (int i = 1; i <= 6; i++) {
            Vec3 next = floor(e.position().add(step.scale(AHEAD * i / 6.0)));
            if (next == null || !level().noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(next))) break;
            best = next;
        }
        return best;
    }

    private Vec3 floor(Vec3 at) {
        HitResult hit = level().clip(new ClipContext(at.add(0, 1.2, 0), at.add(0, -4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    private void accept() {
        spots.forEach((e, at) -> {
            if (!e.isAlive() || e.level() != p.level()) return;
            if (!Fusion.isBoss(e)) {
                e.teleportTo(at.x, at.y, at.z);
                e.setDeltaMovement(Vec3.ZERO);
            }
            NenControl.stun(e, 34);
            f.sparks(e.getBoundingBox().getCenter(), 8, 0.4);
        });
        closeOffer();
        // Para él también han pasado esos segundos: le falta menos para volver a usarlo todo.
        f.hurry(AHEAD);
        f.sound("entity.illusioner.mirror_move", 1.0F, 1.4F);
    }

    private void closeOffer() {
        offer = 0;
        spots.clear();
        PacketDistributor.sendToPlayer(p, FusionFxPacket.plain(FusionFxPacket.Kind.GHOSTS, p, 0));
        PacketDistributor.sendToPlayer(p, FusionFxPacket.plain(FusionFxPacket.Kind.WAVE, p, 0));
    }

    // ── Pluma de luz ──────────────────────────────────────────────────────────

    private boolean quill() {
        int[] walls = {0};
        Vec3[] way = {look()};
        Shot shot = Shot.ahead(f, 2.4).look("lance", 1.4F).life(22).radius(0.5).piercing().bouncing(1);
        shot.each(t -> {
            if (shot.velocity().normalize().dot(way[0]) < 0.999) {
                walls[0]++;
                way[0] = shot.velocity().normalize();
            }
            f.glow(shot.at(), 0.6F);
        }).onHit((e, t) -> f.hurt(e, walls[0] == 0 ? 11.0 : 5.5)).fire();
        f.sound("item.trident.throw", 1.0F, 1.6F);
        return true;
    }

    // ── Sin cuerpo ────────────────────────────────────────────────────────────

    private boolean bodiless() {
        f.setUntouchable(20);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20, 0, false, false));
        f.repeat(20, t -> show(ParticleTypes.END_ROD, p.position().add(0, 1, 0), 3, 0.35, 0.02));
        f.sound("entity.allay.item_given", 1.0F, 1.6F);
        return true;
    }

    // ── Un paso atrás ─────────────────────────────────────────────────────────

    /** Ticks que vuelve. En un combate de jefe, una parte. */
    private int rewind() {
        int ticks = NenConfig.COMMON.fusionRewindTicks.get();
        return BossArena.isInFight(p.getUUID()) ? (int) Math.round(ticks * NenConfig.COMMON.fusionBossShare.get()) : ticks;
    }

    private boolean stepBack() {
        int skip = Math.max(0, past.size() - rewind());
        Past then = past.stream().skip(skip).findFirst().orElse(null);
        if (then == null) return false;
        f.line(p.position().add(0, 1, 0), then.at.add(0, 1, 0), 0.3F);
        if (p.isPassenger()) p.stopRiding();
        p.teleportTo(level(), then.at.x, then.at.y, then.at.z, java.util.Set.of(), then.yaw, then.pitch, true);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        if (then.health > p.getHealth()) p.setHealth(Math.min(p.getMaxHealth(), then.health));
        p.clearFire();
        past.clear();
        f.sparks(p.position().add(0, 1, 0), 24, 0.5);
        f.sound("block.respawn_anchor.deplete", 0.8F, 1.8F);
        return true;
    }

    // ── En el aire ────────────────────────────────────────────────────────────

    /** Pisa el aire: hasta tres veces antes de tocar el suelo. */
    @Override
    protected void leap() {
        if (steps >= 3) return;
        steps++;
        f.restLeap(4);
        f.launch(new Vec3(look().x * 0.65, 0.72, look().z * 0.65));
        show(ParticleTypes.CLOUD, p.position(), 10, 0.3, 0.02);
        f.ring(p.position(), 0.7, 10, 0.4F);
        f.sound("entity.breeze.jump", 0.7F, 1.6F);
    }

    // ── Remate: tres segundos ─────────────────────────────────────────────────

    /** Se carga a la vista de todos y un golpe lo corta. Después, nadie se mueve menos él, y lo que pegue cae junto al final. */
    @Override
    protected int finish() {
        int stop = NenConfig.COMMON.fusionStopTicks.get();
        charging = 0;
        f.sound("block.beacon.ambient", 1.6F, 1.8F);
        f.run(new Job() {
            @Override
            public boolean tick(int t) {
                if (charging < 0) return false;
                if (t < CHARGE) {
                    charging = t;
                    f.ring(p.position(), 5.0 - t * 0.2, 24, 0.5F);
                    return true;
                }
                if (t == CHARGE) halt(stop);
                int since = t - CHARGE;
                for (Entity e : List.copyOf(stopped)) {
                    if (since >= (e instanceof LivingEntity alive ? Fusion.lasting(alive, stop) : stop)) release(e);
                }
                return since < stop && !stopped.isEmpty();
            }

            @Override
            public void close() {
                charging = -1;
                List.copyOf(stopped).forEach(Pegasus.this::release);
            }
        });
        return CHARGE + stop + 2;
    }

    private void halt(int stop) {
        List<FusionFxPacket.Spot> seen = new ArrayList<>();
        AABB box = p.getBoundingBox().inflate(REACH);
        for (Entity e : level().getEntities(p, box, e -> e.isAlive() && e.distanceTo(p) <= REACH)) {
            boolean stops = e instanceof Mob mob && !Aim.friend(p, mob) || e instanceof Projectile shot && !Aim.friend(p, shot.getOwner() == null ? shot : shot.getOwner());
            if (!stops || Stillness.holds(e)) continue;
            Stillness.hold(e, p);
            stopped.add(e);
            seen.add(new FusionFxPacket.Spot(e.getId(), e.position(), e.getYRot()));
        }
        charging = CHARGE;
        PacketDistributor.sendToPlayersNear(level(), null, p.getX(), p.getY(), p.getZ(), 64, new FusionFxPacket(FusionFxPacket.Kind.STILL, p.getId(), stop, seen));
        f.sound("block.bell.use", 1.6F, 0.5F);
        f.sound("entity.illusioner.cast_spell", 1.0F, 0.6F);
    }

    /** Le vuelve a pasar el tiempo, y con él todo lo que se le ha pegado, hasta un tope. */
    private void release(Entity e) {
        if (!stopped.remove(e)) return;
        if (e instanceof LivingEntity alive && alive.isAlive()) f.hurt(alive, 12.0); // todavía parado: se suma a lo guardado
        float held = Stillness.free(e);
        PacketDistributor.sendToPlayersNear(level(), null, p.getX(), p.getY(), p.getZ(), 64, FusionFxPacket.plain(FusionFxPacket.Kind.CLEAR, e, 0));
        if (!(e instanceof LivingEntity alive) || !alive.isAlive()) return;
        f.settle(alive, Math.min(held, alive.getMaxHealth() * NenConfig.COMMON.fusionStopCap.get().floatValue()));
        show(ParticleTypes.CRIT, alive.getBoundingBox().getCenter(), 30, 0.4, 0.5);
        f.sound("entity.player.attack.crit", alive.position(), 1.2F, 0.7F);
    }

    @Override
    protected void hurt(DamageSource source, float amount) {
        if (charging < 0 || charging >= CHARGE - 1) return;
        charging = -1;
        f.cutFinish(10);
    }

    @Override
    protected void tick() {
        past.addLast(new Past(p.position(), p.getYRot(), p.getXRot(), p.getHealth()));
        while (past.size() > NenConfig.COMMON.fusionRewindTicks.get()) past.removeFirst();
        if (p.onGround()) steps = 0;
        if (offer > 0 && --offer == 0) {
            closeOffer();
            f.rest(0);
        }
        if (f.age() % 5 != 0) return;
        before = latest;
        beforeAt = latestAt;
        latest = new HashMap<>();
        latestAt = f.age();
        for (LivingEntity e : Aim.near(p, 22)) latest.put(e, e.position());
    }

    @Override
    protected void end() {
        if (offer > 0) closeOffer();
    }

    @Override
    protected float open(int slot) { return slot == 0 ? offer / (float) OFFER : 0; }

    @Override
    protected void write(CompoundTag tag) { tag.putInt("back", rewind()); }
}
