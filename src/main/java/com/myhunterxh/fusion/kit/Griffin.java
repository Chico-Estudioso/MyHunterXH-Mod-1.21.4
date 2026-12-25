package com.myhunterxh.fusion.kit;

import com.myhunterxh.fusion.Ailment;
import com.myhunterxh.fusion.Fusion;
import com.myhunterxh.fusion.Job;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.fusion.PairKit;
import com.myhunterxh.fusion.Shot;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.NenControl;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Grifo: embiste, levanta, suelta plumas y pone reglas que también le obligan a él. */
public final class Griffin extends PairKit {

    private static final int RULE_TICKS = 400, GRACE = 20, FEATHERS = 10, MOST_RULES = 2;

    /** No pisar un sitio, no alejarse, no pegar a quien la pone. */
    private enum Law { STEP, LEAVE, HIT }

    private final List<Rule> rules = new ArrayList<>();
    private int feathers;
    /** El golpe de una regla no cuenta como que él la rompa. */
    private boolean judging;

    public Griffin(Fusion f) { super(f); }

    @Override
    protected boolean press(int slot) {
        return switch (slot) {
            case 0 -> charge();
            case 1 -> claw();
            default -> judge();
        };
    }

    private boolean charge() {
        Shot.ahead(f, 1.1).look("lance", 2.4F).life(26).radius(1.1).piercing().each(t -> {})
                .onHit((e, t) -> {
                    f.hurt(e, Math.min(7.5, 3.0 + 0.3 * t));
                    f.push(e, look().scale(0.5).add(0, 0.25, 0));
                    Ailment.BLEEDING.add(e);
                }).fire();
        f.sound("entity.phantom.swoop", 1.2F, 0.7F);
        return true;
    }

    private boolean claw() {
        Vec3 way = ahead();
        f.sound("entity.player.attack.sweep", 1.0F, 0.7F);
        f.run(t -> {
            // Se para en cuanto lo tiene delante: si no, lo pasaría de largo.
            boolean there = !f.cone(2.4, 65).isEmpty();
            if (t < 2 || t < 6 && !there) {
                f.launch(there ? Vec3.ZERO : way.scale(1.25).add(0, 0.12, 0));
                return true;
            }
            f.launch(way.scale(0.1));
            show(ParticleTypes.SWEEP_ATTACK, p.getEyePosition().add(way.scale(1.6)), 3, 0.5, 0);
            for (LivingEntity e : f.cone(4.6, 65)) {
                f.hurt(e, 6.8);
                f.push(e, new Vec3(way.x * 0.2, 0.95, way.z * 0.2));
            }
            return false;
        });
        return true;
    }

    // ── Abanico ───────────────────────────────────────────────────────────────

    @Override
    protected boolean hold(int slot, int ticks) {
        int now = Math.min(FEATHERS, 1 + ticks / 4);
        if (now != feathers) {
            feathers = now;
            f.sound("item.armor.equip_leather", 0.6F, 1.0F + now * 0.08F);
            f.refresh();
        }
        if (ticks % 3 == 0) {
            for (int i = 0; i < feathers; i++) f.glow(p.getEyePosition().add(side(i, feathers).scale(1.2)).add(0, -0.1, 0), 0.25F);
        }
        return true;
    }

    /** Hacia dónde va la pluma {@code i}: abiertas en abanico, un poco más juntas cuantas más hay. */
    private Vec3 side(int i, int of) {
        double spread = 22, a = of == 1 ? 0 : -spread / 2 + spread * i / (of - 1);
        return Vec3.directionFromRotation(p.getXRot(), p.getYRot() + (float) a);
    }

    @Override
    protected void release(int slot, int ticks) {
        LivingEntity goal = f.someone(18);
        for (int i = 0; i < feathers; i++) {
            Shot.from(f, p.getEyePosition().add(0, -0.25, 0), side(i, feathers).scale(1.6)).look("dart", 0.9F).life(18)
                    .toward(() -> Phoenix.aimAt(goal), 0.12).onHit((e, t) -> f.hurt(e, 1.0)).fire();
        }
        f.sound("entity.phantom.flap", 1.2F, 1.5F);
        feathers = 0;
    }

    // ── Juicio ────────────────────────────────────────────────────────────────

    private final class Rule implements Job {
        final Law law;
        final Vec3 at;
        final double radius;
        @Nullable final LivingEntity bound;
        boolean over;
        int age;

        Rule(Law law, Vec3 at, double radius, @Nullable LivingEntity bound) {
            this.law = law;
            this.at = at;
            this.radius = radius;
            this.bound = bound;
        }

        @Override
        public boolean tick(int t) {
            age = t;
            if (over) return false;
            if (t % 6 == 0) draw();
            if (t < GRACE) return true;
            boolean in = p.position().distanceTo(at) <= radius;
            if (law == Law.STEP && in && p.onGround() || law == Law.LEAVE && !in) return lapse();
            for (LivingEntity e : subjects()) {
                boolean inside = e.position().distanceTo(at) <= radius;
                if (law == Law.STEP && inside && e.onGround() || law == Law.LEAVE && !inside) {
                    sentence(e, 6.0);
                    return false;
                }
            }
            return t < RULE_TICKS;
        }

        /** A quién obliga. */
        private List<LivingEntity> subjects() {
            if (bound != null) return bound.isAlive() ? List.of(bound) : List.of();
            return f.near(at, radius + 1).stream().filter(Aim::hostile).toList();
        }

        private void draw() {
            if (law != Law.HIT) f.ring(at, radius, (int) (radius * 7), 0.4F);
            if (bound != null && bound.isAlive()) f.glow(bound.getEyePosition().add(0, 0.8, 0), 0.6F);
        }

        /** La ha roto quien la puso: se acaba sin más. */
        private boolean lapse() {
            f.say("own_rule");
            f.sound("block.glass.break", 0.8F, 0.6F);
            return false;
        }

        @Override
        public void close() {
            over = true;
            rules.remove(this);
            f.refresh();
        }
    }

    /** El golpe de la regla rota, y un momento en el que se olvida de quien la puso. */
    private void sentence(LivingEntity e, double base) {
        judging = true;
        f.hurt(e, base);
        judging = false;
        NenControl.bind(e, 20);
        if (e instanceof Mob mob && !Fusion.isBoss(e)) mob.setTarget(null);
        Vec3 top = e.position().add(0, 4, 0);
        f.line(top, e.position(), 0.6F);
        show(ParticleTypes.FLASH, e.getBoundingBox().getCenter(), 1, 0, 0);
        f.sound("block.bell.use", e.position(), 1.2F, 0.6F);
    }

    /** Mirando a alguien, «no me pegues»; agachándose, «no te alejes»; mirando al suelo, «no pises aquí». */
    private boolean judge() {
        LivingEntity seen = f.target(18);
        Rule rule;
        if (p.isShiftKeyDown()) {
            LivingEntity e = seen != null ? seen : f.someone(12);
            if (e == null) {
                f.say("nobody");
                return false;
            }
            rule = new Rule(Law.LEAVE, e.position().lerp(p.position(), 0.5), Math.max(5, e.distanceTo(p) / 2 + 2.5), e);
        } else if (seen != null) {
            rule = new Rule(Law.HIT, seen.position(), 0, seen);
        } else {
            rule = new Rule(Law.STEP, Aim.ground(p, 16), 2.6, null);
        }
        while (rules.size() >= MOST_RULES) f.stop(rules.getFirst());
        rules.add(rule);
        f.run(rule);
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable("fusion.myhunterxh.law." + rule.law.name().toLowerCase(java.util.Locale.ROOT)).withColor(color()), true);
        f.sound("block.bell.resonate", 1.0F, 1.0F);
        return true;
    }

    /** Le ha pegado: si había una regla que lo prohibía, la paga. */
    @Override
    protected void hurt(DamageSource source, float amount) {
        for (Rule r : List.copyOf(rules)) {
            if (r.law != Law.HIT || r.over || r.bound != source.getEntity() || r.age < 1) continue;
            sentence(r.bound, 6.0);
            f.stop(r);
        }
    }

    /** Si pega él a quien ha prohibido pegar, la regla se acaba. */
    @Override
    protected void struck(LivingEntity target) {
        if (judging) return;
        for (Rule r : List.copyOf(rules)) {
            if (r.law != Law.HIT || r.over || r.bound != target || r.age < GRACE) continue;
            r.lapse();
            f.stop(r);
        }
    }

    /** Picado desde lo alto. */
    @Override
    protected void leap() {
        f.restLeap(50);
        Vec3 way = look();
        f.sound("entity.phantom.swoop", 1.0F, 1.2F);
        f.run(t -> {
            f.launch(new Vec3(way.x * 1.3, Math.min(-0.9, way.y * 1.8), way.z * 1.3));
            f.sparks(p.position().add(0, 1, 0), 2, 0.3);
            List<LivingEntity> hit = f.near(p.position(), 2.0);
            if (hit.isEmpty() && !p.onGround()) return t < 30;
            for (LivingEntity e : hit) {
                f.hurt(e, 2.2);
                f.pushFrom(e, p.position(), 0.8, 0.4);
            }
            f.launch(new Vec3(way.x * 0.3, hit.isEmpty() ? 0 : 0.5, way.z * 0.3));
            f.wave(p.position(), 2.5F);
            return false;
        });
    }

    // ── Remate: todas las reglas a la vez ─────────────────────────────────────

    @Override
    protected int finish() {
        LivingEntity main = f.someone(18);
        List<LivingEntity> who = new ArrayList<>(f.near(p.position(), 10).stream().filter(Aim::hostile).toList());
        if (main != null && !who.contains(main)) who.add(main);
        if (who.isEmpty()) {
            f.say("nobody");
            return 0;
        }
        int blows = 1 + rules.size();
        for (Rule r : List.copyOf(rules)) f.stop(r);
        f.sound("block.bell.resonate", 1.6F, 0.6F);
        f.repeat(14, t -> who.forEach(e -> f.glow(e.getEyePosition().add(0, 3 - t * 0.12, 0), 0.8F)));
        for (int i = 0; i < blows; i++) f.after(14 + i * 9, () -> who.stream().filter(LivingEntity::isAlive).forEach(e -> sentence(e, 7.5)));
        return 16 + blows * 9;
    }

    @Override
    protected int count(int slot) { return slot == 2 ? feathers : slot == Pair.POWER ? rules.size() : 0; }
}
