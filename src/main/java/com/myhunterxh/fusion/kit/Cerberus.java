package com.myhunterxh.fusion.kit;

import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.entity.SmokeSoldierEntity;
import com.myhunterxh.fusion.Ailment;
import com.myhunterxh.fusion.Fusion;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.fusion.PairKit;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.NenControl;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Cerbero: huele, aúlla y muerde; y cuando hace una cosa, las otras dos cabezas hacen las demás. */
public final class Cerberus extends PairKit {

    private static final int SCENT = 600, PATHS = 200;

    @Nullable private LivingEntity scented;
    private boolean fresh;
    private int scentFor, paths;

    public Cerberus(Fusion f) { super(f); }

    @Override
    protected boolean press(int slot) {
        if (slot == Pair.POWER) {
            paths = PATHS;
            f.sound("entity.wolf.howl", 0.8F, 0.6F);
            f.ring(p.position(), 1.6, 18, 0.6F);
            f.refresh();
            return true;
        }
        boolean done = slot == 0 ? scent(1) : howl(1);
        if (done) others(slot);
        return done;
    }

    @Override
    protected boolean hold(int slot, int ticks) {
        if (ticks % 4 == 0) f.sparks(p.position().add(0, 0.6, 0), 4, 0.4);
        if (ticks == 0) f.sound("entity.wolf.growl", 1.0F, 0.6F);
        return true;
    }

    @Override
    protected void release(int slot, int ticks) {
        bite(Math.min(1, ticks / 18.0), 1);
        others(slot);
    }

    /** Las otras dos cabezas: lo que no ha hecho, a media fuerza. */
    private void others(int did) {
        if (paths <= 0) return;
        paths = 0;
        f.after(8, () -> {
            if (did != 0) scent(0.5);
            if (did != 1) howl(0.5);
            if (did != 2) bite(1, 0.5);
        });
    }

    // ── Rastro ────────────────────────────────────────────────────────────────

    /** Se queda con su olor: lo ve vaya donde vaya, y el primer golpe que le dé lo hace sangrar. */
    private boolean scent(double share) {
        LivingEntity e = f.someone(32);
        if (e == null) {
            if (share == 1) f.say("nobody");
            return false;
        }
        scented = e;
        fresh = true;
        scentFor = (int) (SCENT * share);
        f.line(e.getBoundingBox().getCenter(), p.getEyePosition().add(0, -0.3, 0), 0.25F);
        f.sound("entity.sniffer.scenting", 1.2F, 0.8F);
        return true;
    }

    @Override
    protected void struck(LivingEntity target) {
        if (target != scented || !fresh) return;
        fresh = false;
        Ailment.BLEEDING.raise(target, 2);
    }

    // ── Aullido ───────────────────────────────────────────────────────────────

    /** Todos van a por él, dejan a los suyos en paz y se olvidan de cubrirse. */
    private boolean howl(double share) {
        List<LivingEntity> near = f.near(p.position(), 14).stream().filter(e -> e instanceof Mob && (Aim.hostile(e) || ((Mob) e).getTarget() != null)).toList();
        f.sound("entity.wolf.howl", 1.6F, 0.8F);
        f.wave(p.position().add(0, 1, 0), 10);
        for (LivingEntity e : near) {
            Mob mob = (Mob) e;
            if (!(e instanceof NenMentor mentor && !mentor.isBoss())) mob.setTarget(p);
            Ailment.EXPOSED.add(e);
            show(ParticleTypes.ANGRY_VILLAGER, e.getEyePosition().add(0, 0.5, 0), 1, 0.1, 0);
        }
        return true;
    }

    // ── Dentellada ────────────────────────────────────────────────────────────

    private void bite(double charge, double share) {
        LivingEntity prey = scented != null && scented.isAlive() && scented.distanceTo(p) < 14 ? scented : null;
        Vec3 way = prey != null && prey.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize().dot(look()) > 0.5
                ? prey.position().subtract(p.position()).normalize() : look().multiply(1, 0.4, 1);
        Set<UUID> cut = new HashSet<>();
        f.sound("entity.evoker_fangs.attack", 1.0F, 0.7F);
        f.repeat(9, t -> {
            if (t < 6 && share == 1) {
                // Sigue mientras le quede alguien por cruzar: si no, acabaría lejos de a quien acaba de morder.
                boolean more = cut.isEmpty() || f.cone(7, 50).stream().anyMatch(e -> !cut.contains(e.getUUID()));
                f.launch(more ? way.scale(1.0 + 0.9 * charge).add(0, 0.06, 0) : way.scale(0.1));
            }
            Vec3 at = share == 1 ? p.position().add(0, 1, 0) : p.position().add(0, 1, 0).add(ahead().scale(t * 0.9));
            show(ParticleTypes.SWEEP_ATTACK, at, 1, 0.3, 0);
            f.sparks(at, 4, 0.4);
            for (LivingEntity e : f.near(at, 1.9)) {
                if (!cut.add(e.getUUID())) continue;
                f.hurt(e, (5.5 + 3.5 * charge) * share);
                Ailment.BLEEDING.add(e);
            }
        });
    }

    /** Sale corriendo y dos sombras suyas se quedan entreteniendo. */
    @Override
    protected void leap() {
        f.restLeap(100);
        SmokeSoldierEntity.dismiss(p);
        Vec3 side = ahead().yRot((float) Math.PI / 2);
        for (int i = -1; i <= 1; i += 2) SmokeSoldierEntity.summon(p, p.position().add(side.scale(i * 1.1)), color(), 20, 0, 60);
        f.launch(look().scale(1.2).add(0, 0.35, 0));
        for (LivingEntity e : f.near(p.position(), 16)) {
            if (e instanceof Mob mob && mob.getTarget() == p && !Fusion.isBoss(e)) mob.setTarget(null);
        }
        f.sound("entity.wolf.growl", 0.8F, 1.3F);
    }

    // ── Remate: las tres en el mismo sitio ────────────────────────────────────

    @Override
    protected int finish() {
        LivingEntity e = f.someone(14);
        if (e == null) {
            f.say("nobody");
            return 0;
        }
        Vec3[] spot = {e.position()};
        f.sound("entity.wolf.growl", 1.4F, 0.5F);
        f.run(t -> {
            if (t < 12) {
                if (e.isAlive()) spot[0] = e.position();
                f.ring(spot[0], 2.6 - t * 0.05, 18, 0.4F);
                return true;
            }
            if ((t - 12) % 7 != 0) return t < 28;
            int n = (t - 12) / 7;
            for (int i = 0; i < 6; i++) {
                double a = Math.PI * 2 * i / 6 + n * 0.5;
                f.line(spot[0].add(Math.cos(a) * 2.2, 2.8, Math.sin(a) * 2.2), spot[0].add(0, 0.4, 0), 0.5F);
            }
            f.sound("entity.evoker_fangs.attack", spot[0], 1.2F, 0.5F + n * 0.12F);
            for (LivingEntity x : f.near(spot[0].add(0, 0.9, 0), 2.7)) {
                f.hurt(x, 8.0);
                if (n == 0) NenControl.bind(x, 45);
                Ailment.BLEEDING.add(x);
            }
            return n < 2;
        });
        return 34;
    }

    @Override
    protected void tick() {
        if (paths > 0) {
            if (--paths == 0) f.refresh();
            if (f.age() % 5 == 0) for (int i = -1; i <= 1; i += 2) f.glow(p.getEyePosition().add(ahead().yRot((float) Math.PI / 2).scale(i * 0.7)), 0.7F);
        }
        if (scented == null) return;
        if (--scentFor <= 0 || !scented.isAlive() || scented.level() != p.level()) {
            scented = null;
            return;
        }
        if (f.age() % 10 != 0) return;
        scented.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20, 0, false, false));
        if (scented.distanceTo(p) > 16) {
            Vec3 way = scented.getEyePosition().subtract(p.getEyePosition()).normalize();
            for (int i = 2; i < 7; i++) f.glow(p.getEyePosition().add(way.scale(i)).add(0, -0.6, 0), 0.25F);
        }
    }

    @Override
    protected void end() { SmokeSoldierEntity.dismiss(p); }

    @Override
    protected float open(int slot) { return slot == Pair.POWER ? paths / (float) PATHS : slot == 0 && scented != null ? scentFor / (float) SCENT : 0; }
}
