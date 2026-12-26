package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.boss.fight.BossKit;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.hatsu.CastAnim;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.clash.Clashes;
import com.myhunterxh.hatsu.clash.Rhythm;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * El choque contra los siete jefes, en su arena y a su nivel: cada ataque que choca se gana, se pierde y se empata. Mira que nada se quede
 * trabado y deja una línea {@code CHOQUE} por cada uno, con lo que se llevan los dos.
 */
final class ClashCheck {

    private enum Way { GANA, PIERDE, EMPATA }

    private static final String BALL = "nen_ball";

    private static Supplier<ServerPlayer> who;
    private static BossCheck.Expect expect;
    private static Rhythm pace;
    private static int t, presses, waited;
    private static double had;
    private static float health;

    private ClashCheck() {}

    private static ServerPlayer p() { return who.get(); }
    private static BossBrain brain() { return BossArena.brainOf(p().getUUID()); }

    static void plan(List<BooleanSupplier> steps, Supplier<ServerPlayer> player, BossCheck.Expect check) {
        who = player;
        expect = check;
        for (BossDef def : Bosses.ordered()) {
            steps.add(BossCheck.once(() -> {
                BossCheck.dress(BossCheck.level(def, BossMode.NORMAL), false);
                NenCapabilityProvider.get(p()).learnHatsu(BALL);
                BossCheck.begin(def, BossMode.NORMAL);
            }));
            steps.add(BossCheck::ready);
            for (String move : BossKit.of(def.id()).clashes()) {
                for (Way way : Way.values()) one(steps, def, move, way, false);
                if (move.equals("bull_charge")) one(steps, def, move, Way.GANA, true);
            }
            steps.add(BossCheck.once(() -> BossArena.forfeit(p())));
            steps.add(BossCheck.wait(6));
        }
    }

    /** @param on espera a que el ataque ya haya caído y siga en marcha */
    private static void one(List<BooleanSupplier> steps, BossDef def, String move, Way way, boolean on) {
        String name = def.id() + " " + move + (on ? " en marcha" : "");
        steps.add(() -> {
            // Que se presente y acabe lo que esté haciendo.
            BossBrain b = brain();
            BossCheck.settle();
            still();
            return b == null || b.state() == BossBrain.State.IDLE;
        });
        steps.add(BossCheck.once(() -> {
            BossBrain b = brain();
            if (b == null) return;
            ServerPlayer p = p();
            HatsuTechnique tech = HatsuRegistry.get(BALL);
            b.boss.setHealth(b.boss.getMaxHealth());
            b.stagger(tech.maxChargeTicks() + 40); // mientras se carga, que no haga nada
            CastAnim.beginCharge(p, tech);
        }));
        steps.add(BossCheck.wait(42));
        steps.add(BossCheck.once(() -> {
            BossBrain b = brain();
            if (b == null) return;
            ServerPlayer p = p();
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.getHatsuCooldowns().clear();
            cap.setCurrentAura(cap.getMaxAura());
            Clashes.rested(p);
            Vec3 c = b.arena.center();
            b.boss.setPos(c.add(0, 0, -4.5));
            p.setPos(c.add(0, 0, 4.5));
            expect.that(b.force(move), name + ": no existe");
            t = presses = waited = 0;
            health = 0;
        }));
        steps.add(() -> play(name, way, on));
    }

    private static void still() {
        ServerPlayer p = p();
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = false;
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
    }

    private static boolean play(String name, Way way, boolean on) {
        ServerPlayer p = p();
        BossBrain b = brain();
        if (b == null) {
            expect.that(false, name + ": el combate se corta");
            return true;
        }
        if (t == 0) {
            p.lookAt(EntityAnchorArgument.Anchor.EYES, b.boss.getBoundingBox().getCenter());
            if (!b.canMeet() || on && b.state() != BossBrain.State.ACTIVE) {
                still();
                if (++waited < 80) return false;
                expect.that(false, name + ": nunca se puede chocar");
                return true;
            }
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
            had = b.damageTaken();
            pace = new Rhythm(Rhythm.LEAD, (b.isPressing() ? NenConfig.COMMON.clashFast : NenConfig.COMMON.clashEvery).get(), NenConfig.COMMON.clashBeats.get());
            HatsuTests.press(p, HatsuRegistry.get(BALL), true);
            boolean held = Clashes.holds(p) && Clashes.holds(b.boss);
            expect.that(held, name + ": no chocan");
            if (!held) return true;
            p.hurt(p.damageSources().generic(), 6);
            b.boss.hurt(p.damageSources().playerAttack(p), 6);
            expect.that(p.getHealth() == p.getMaxHealth() && b.damageTaken() == had, name + ": trabados se les puede pegar");
        }
        t++;
        if (Clashes.holds(p)) {
            // Con la carga entera ya se sale con uno.
            int theirs = NenConfig.COMMON.clashBoss.get() + (b.isRelentless() ? 1 : 0), most = way == Way.GANA ? pace.beats() : way == Way.EMPATA ? theirs - 1 : 0;
            if (t == pace.at(pace.nearest(t)) && presses < most) {
                presses++;
                Clashes.press(p, t);
            }
            expect.that(t < pace.end() + 30, name + ": el choque no se acaba");
            return t >= pace.end() + 30;
        }
        // Lo que se lleva en cuanto se decide, sin lo que venga luego.
        if (health == 0) {
            health = p.getMaxHealth() - p.getHealth();
            expect.that(!p.hasEffect(ModEffects.BOUND), name + ": se queda sin poder moverse");
            expect.that(way == Way.PIERDE ? health > 0 : health == 0, name + ", " + way + ": pierde " + health + " de vida");
            expect.that(health < p.getMaxHealth() * 0.45F, name + ": perder quita el " + percent(health / p.getMaxHealth()) + " %");
            expect.that(way != Way.GANA || b.state() == BossBrain.State.STAGGER, name + ": al ganar, el jefe queda en " + b.state());
            expect.that(way == Way.GANA || b.state() == BossBrain.State.RECOVER, name + ", " + way + ": el jefe queda en " + b.state());
            health = Math.max(health, 0.001F);
            waited = 0;
        }
        still();
        if (++waited < 30) return false;
        double took = b.damageTaken() - had;
        expect.that(way == Way.GANA ? took > 0 : took == 0, name + ", " + way + ": al jefe le quita " + percent(took) + " %");
        MyHunterXH.LOGGER.info("CHOQUE {}: {}, quien juega pierde el {} % y el jefe el {} %", name, way, percent(health / p.getMaxHealth()), percent(took));
        return true;
    }

    private static String percent(double part) { return String.format(Locale.ROOT, "%.1f", 100 * part); }
}
