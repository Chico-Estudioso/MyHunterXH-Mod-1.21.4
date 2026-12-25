package com.myhunterxh.fusion;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.ArenaProtection;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.hatsu.HatsuImpact;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.network.FusionFxPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Lo que tienen todas las parejas: tres golpes, la ráfaga y su choque, el golpe pesado, agarrar y lanzar, y rebotar en una pared. */
final class Strikes {

    private static final double REACH = 4.2;
    private static final double[] COMBO = {1.5, 1.5, 2.5};
    /** Ticks entre un golpe y otro, y los que aguanta la cuenta antes de volver al primero. */
    private static final int COMBO_GAP = 8, COMBO_KEEP = 24;
    private static final double RUSH = 0.42, RUSH_LAST = 3.2;
    private static final double HEAVY = 1.5, HEAVY_FULL = 6.0;
    private static final int HEAVY_TICKS = 20, HEAVY_REST = 60;
    private static final double THROW = 3.0;
    private static final int GRAB_TICKS = 60;

    private final Fusion f;
    private int step, stepAt = -100;
    /** Ticks que lleva la ráfaga, o -1. */
    private int rush = -1, rushRest;
    private boolean holdsBack;
    private int heavy = -1, heavyRest;
    @Nullable private Entity grabbed;
    private int grabbedFor;
    private int bouncedAt = -100;
    @Nullable private Clash clash;

    Strikes(Fusion f) { this.f = f; }

    // ── Tres golpes ───────────────────────────────────────────────────────────

    void strike() {
        if (clash != null) {
            clash.beat(f);
            return;
        }
        if (rush >= 0 || heavy >= 0 || grabbed != null || f.isHolding() || f.isUntouchable() || f.age() - stepAt < COMBO_GAP) return;
        if (f.age() - stepAt > COMBO_KEEP) step = 0;
        stepAt = f.age();
        f.p.swing(step == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, true);
        Vec3 fist = f.p.getEyePosition().add(f.p.getLookAngle().scale(1.8));
        f.sparks(fist, 3, 0.25);
        returnShots();
        List<LivingEntity> hit = f.cone(REACH, 50);
        for (LivingEntity e : hit) {
            f.hurt(e, COMBO[step]);
            if (step == 2) f.pushFrom(e, f.p.position(), 0.9, 0.3);
        }
        if (hit.isEmpty()) f.sound("entity.player.attack.sweep", 0.7F, 0.9F + step * 0.15F);
        else f.sound(ModSounds.FUSION_STRIKE, 0.8F, 0.9F + step * 0.1F);
        step = (step + 1) % COMBO.length;
    }

    /** Lo que se devuelve de un golpe, como los balones de Razor. Fundido no se pega con el arma, así que lo hacen sus puños. */
    private void returnShots() {
        Vec3 eye = f.p.getEyePosition(), look = f.p.getLookAngle();
        for (NenProjectile shot : f.level().getEntitiesOfClass(NenProjectile.class, f.p.getBoundingBox().inflate(REACH), NenProjectile::isReturnable)) {
            Vec3 way = shot.getBoundingBox().getCenter().subtract(eye);
            if (way.length() < 1.5 || way.normalize().dot(look) > 0.4) shot.skipAttackInteraction(f.p);
        }
    }

    // ── La ráfaga ─────────────────────────────────────────────────────────────

    void rush(boolean on) {
        if (clash != null) return;
        if (!on) {
            if (rush >= 0) endRush();
            return;
        }
        if (rush >= 0 || rushRest > 0 || heavy >= 0 || grabbed != null || f.isHolding() || f.isUntouchable() || f.isFinishing()) return;
        rush = 0;
        f.sound("entity.evoker.prepare_attack", 0.6F, 1.7F);
    }

    boolean isRushing() { return rush >= NenConfig.COMMON.fusionRushWind.get(); }
    int rushRest() { return rushRest; }
    /** Solo el último golpe de la ráfaga puede rematar. */
    boolean holdsBack() { return holdsBack; }

    /** Un golpe fuerte la corta. */
    void cut() {
        if (rush < 0 || clash != null) return;
        endRush();
        f.say("cut");
    }

    private void endRush() {
        rush = -1;
        rushRest = (int) (NenConfig.COMMON.fusionRushRest.get() * 20 * NenConfig.COMMON.fusionRest.get());
        f.refresh();
    }

    private void tickRush() {
        int wind = NenConfig.COMMON.fusionRushWind.get(), t = rush++ - wind, most = NenConfig.COMMON.fusionRushTicks.get();
        Vec3 look = f.p.getLookAngle(), front = f.p.getEyePosition().add(look.scale(2.2)).add(0, -0.3, 0);
        if (t < 0) {
            f.sparks(front, 2, 0.5);
            return;
        }
        if (meet()) return;
        boolean last = t >= most - 1;
        if (t % 2 == 0 || last) {
            for (int i = 0; i < 4; i++) {
                Vec3 at = front.add((f.random().nextDouble() - 0.5) * 2, (f.random().nextDouble() - 0.5) * 1.6, (f.random().nextDouble() - 0.5) * 2);
                f.glow(at, 0.5F);
                f.show(ParticleTypes.CRIT, at, 2, 0.1, 0.3);
            }
            returnShots();
            holdsBack = !last;
            for (LivingEntity e : f.cone(4.6, 40)) {
                f.hurt(e, last ? RUSH_LAST : RUSH);
                if (last) f.push(e, look.scale(1.7).add(0, 0.55, 0));
                else f.push(e, Vec3.ZERO); // lo sujeta: cada golpe lo apartaría
            }
            holdsBack = false;
            f.sound(ModSounds.FUSION_STRIKE, 0.5F, 1.1F + f.random().nextFloat() * 0.4F);
        }
        if (t % 4 == 0) f.p.swing(t % 8 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
        if (last) {
            f.show(ParticleTypes.EXPLOSION, front, 1, 0, 0);
            f.sound("entity.generic.explode", 0.6F, 1.5F);
            endRush();
        }
    }

    // ── El choque ─────────────────────────────────────────────────────────────

    /** Otra ráfaga por delante: se traban. */
    private boolean meet() {
        BossBrain b = BossArena.brainOf(f.p.getUUID());
        if (b != null && b.isFlurrying() && b.distance() < 5) {
            clash = new Clash(f, null, b);
            b.lock(true);
        } else {
            Fusion other = Fusions.rushingAt(f);
            if (other == null) return false;
            clash = new Clash(f, other, null);
            other.strikes.clash = clash;
        }
        clash.begin();
        return true;
    }

    boolean isLocked() { return clash != null; }
    /** El tick del mundo en el que empezó, o 0. */
    long clashStart() { return clash == null ? 0 : clash.start; }

    void endClash() {
        clash = null;
        if (rush >= 0) endRush();
        f.refresh();
    }

    // ── El golpe pesado ───────────────────────────────────────────────────────

    void heavy(boolean on) {
        if (clash != null) return;
        if (on) {
            if (heavy >= 0 || heavyRest > 0 || rush >= 0 || grabbed != null || f.isHolding() || f.isUntouchable() || f.isFinishing()) return;
            heavy = 0;
            f.sound(ModSounds.FUSION_HEAVY_READY, 0.6F, 1.0F);
            return;
        }
        if (heavy < 0) return;
        double charge = Math.min(1.0, heavy / (double) HEAVY_TICKS);
        heavy = -1;
        heavyRest = (int) (HEAVY_REST * NenConfig.COMMON.fusionRest.get());
        f.p.swing(InteractionHand.MAIN_HAND, true);
        Vec3 look = f.p.getLookAngle(), front = f.p.getEyePosition().add(look.scale(2));
        returnShots();
        for (LivingEntity e : f.cone(4.6, 40)) {
            f.hurt(e, HEAVY + (HEAVY_FULL - HEAVY) * charge);
            f.push(e, look.scale(charge >= 0.5 ? 1.2 + 1.4 * charge : 0.5).add(0, 0.25 + 0.35 * charge, 0));
        }
        f.show(ParticleTypes.SWEEP_ATTACK, front, 1, 0, 0);
        f.wave(front, (float) (1.5 + 3 * charge));
        f.sound(ModSounds.FUSION_HEAVY_HIT, 1.0F, (float) (1.25 - 0.35 * charge));
        if (charge >= 0.5) f.screen(FusionFxPacket.Kind.LENS, 10, 24);
    }

    // ── Agarrar y lanzar ──────────────────────────────────────────────────────

    boolean isGrabbing() { return grabbed != null; }

    /** Agarra o, si ya lleva algo, lo lanza. True si con esto se acaba. */
    boolean grab() {
        if (f.isUntouchable()) return false;
        if (grabbed != null) {
            hurl();
            return true;
        }
        LivingEntity e = f.target(REACH);
        if (e != null) {
            if (!isLight(e)) {
                f.say("big");
                return false;
            }
            grabbed = e;
        } else {
            grabbed = block();
            if (grabbed == null) {
                f.say("nothing");
                return false;
            }
        }
        grabbedFor = 0;
        f.sound("entity.fishing_bobber.retrieve", 0.8F, 0.7F);
        return false;
    }

    /** Ni jefes, ni instructores, ni otros jugadores, ni nada más ancho que quien lo coge. */
    private static boolean isLight(LivingEntity e) {
        return e instanceof Mob && !(e instanceof NenMentor) && !Fusion.isBoss(e) && e.getBbWidth() <= 1.4F && e.getBbHeight() <= 2.6F && !e.isPassenger() && !e.isVehicle();
    }

    /** Arranca el bloque que mira, si se puede romper y no es de nadie. */
    @Nullable
    private Entity block() {
        if (!HatsuImpact.blockDamageEnabled() || !(f.p.pick(REACH + 0.5, 1.0F, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return null;
        ServerLevel level = f.level();
        BlockPos at = hit.getBlockPos();
        BlockState state = level.getBlockState(at);
        float hard = state.getDestroySpeed(level, at);
        if (state.isAir() || state.hasBlockEntity() || hard < 0 || hard > NenConfig.COMMON.impactMaxBlockHardness.get()
                || ArenaProtection.isProtected(level, at) || !level.mayInteract(f.p, at)
                || NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, at, state, f.p)).isCanceled()) return null;
        FallingBlockEntity out = FallingBlockEntity.fall(level, at, state);
        out.disableDrop();
        out.setNoGravity(true);
        return out;
    }

    private void tickGrab() {
        Entity e = grabbed;
        if (e.isRemoved() || e instanceof LivingEntity alive && !alive.isAlive() || ++grabbedFor > GRAB_TICKS) {
            drop();
            f.rest(Pair.GRAB);
            return;
        }
        Vec3 at = f.p.getEyePosition().add(f.p.getLookAngle().scale(1.9 + e.getBbWidth() / 2)).add(0, -e.getBbHeight() / 2, 0);
        if (e instanceof LivingEntity alive) {
            if (grabbedFor % 8 == 1) NenControl.stun(alive, 12);
            e.teleportTo(at.x, at.y, at.z);
        } else {
            e.setPos(at.x, at.y, at.z);
        }
        e.setDeltaMovement(Vec3.ZERO);
        e.hurtMarked = true;
        e.resetFallDistance();
        if (grabbedFor % 3 == 0) f.line(f.p.getEyePosition().add(0, -0.4, 0), at.add(0, e.getBbHeight() / 2, 0), 0.2F);
    }

    private void drop() {
        if (grabbed != null) grabbed.setNoGravity(false);
        grabbed = null;
        f.refresh();
    }

    private void hurl() {
        Entity e = grabbed;
        drop();
        Vec3 v = f.p.getLookAngle().scale(1.7).add(0, 0.15, 0);
        e.setDeltaMovement(v);
        e.hurtMarked = true;
        f.p.swing(InteractionHand.MAIN_HAND, true);
        f.sound("entity.player.attack.knockback", 1.0F, 0.7F);
        f.run(t -> {
            if (e.isRemoved() || t > 40) return false;
            if (t < 6 && e instanceof LivingEntity) { // el primer empujón, sostenido: si no, el roce lo frena en seco
                e.setDeltaMovement(v.scale(Math.pow(0.93, t)));
                e.hurtMarked = true;
            }
            f.sparks(e.position().add(0, e.getBbHeight() / 2, 0), 2, 0.2);
            boolean crash = t > 1 && (e.horizontalCollision || e.onGround());
            for (LivingEntity other : f.near(e.getBoundingBox().getCenter(), 1.4)) {
                if (other == e) continue;
                f.hurt(other, THROW);
                f.pushFrom(other, f.p.position(), 0.9, 0.35);
                crash = true;
            }
            if (!crash) return true;
            if (e instanceof LivingEntity alive) f.hurt(alive, THROW);
            f.wave(e.position(), 2.5F);
            f.sound("entity.generic.explode", e.position(), 0.6F, 1.4F);
            return false;
        });
    }

    // ── Rebote ────────────────────────────────────────────────────────────────

    /** En el aire y contra una pared: sale disparado hacia donde mira. */
    boolean bounce() {
        if (f.pair == Pair.KRAKEN || f.p.onGround() || f.age() - bouncedAt < 6 || !isByWall()) return false;
        bouncedAt = f.age();
        Vec3 look = f.p.getLookAngle();
        f.launch(new Vec3(look.x * 1.1, Math.max(0.55, look.y * 1.1 + 0.3), look.z * 1.1));
        f.sparks(f.p.position().add(0, 0.6, 0), 10, 0.3);
        f.sound("entity.slime.jump", 0.8F, 1.4F);
        return true;
    }

    private boolean isByWall() {
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            if (!f.level().noCollision(f.p, f.p.getBoundingBox().deflate(0.05).move(Math.cos(a) * 0.4, 0, Math.sin(a) * 0.4))) return true;
        }
        return false;
    }

    // ── El turno ──────────────────────────────────────────────────────────────

    void tick() {
        if (rushRest > 0) rushRest--;
        if (heavyRest > 0) heavyRest--;
        if (clash != null) {
            clash.tick(f);
            return;
        }
        if (rush >= 0) tickRush();
        if (heavy >= 0 && ++heavy <= HEAVY_TICKS && heavy % 3 == 0) {
            f.show(ParticleTypes.CRIT, f.p.getEyePosition().add(f.p.getLookAngle()).add(0, -0.4, 0), 3, 0.2, 0.05);
        }
        if (grabbed != null) tickGrab();
    }

    /** Va a hacer otra cosa: lo que estaba cargando se queda en nada. Lo agarrado, no. */
    void stop() {
        if (clash != null) return;
        if (rush >= 0) endRush();
        heavy = -1;
    }

    void close() {
        if (clash != null) clash.cancel();
        drop();
        rush = heavy = -1;
    }
}
