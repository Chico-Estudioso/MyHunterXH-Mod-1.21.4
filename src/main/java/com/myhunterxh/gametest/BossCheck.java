package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.boss.fight.BossBrain.State;
import com.myhunterxh.boss.fight.Move;
import com.myhunterxh.card.Cards;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.Stances;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Pelea de verdad con los siete jefes. Primero se queda quieto delante de cada ataque para medir cuánto quita; después juega
 * el combate entero como una persona: tarda en reaccionar, corre lo que corre un jugador y pega con espada en Ten. Así se ve
 * si se puede ganar, cuánto dura y qué sale en {@code BALANCE.md} §6.
 */
final class BossCheck {

    interface Expect { void that(boolean ok, String text); }

    /** Nivel con el que llega cada jugador a cada jefe siguiendo la historia. */
    private static final int[] LEVELS = {39, 42, 45, 47, 49, 52, 55};
    private static final int EMPOWERED_LEVEL = 75;
    /** Ticks que tarda en reaccionar a un aviso (0,35 s) y bloques por tick corriendo. */
    private static final int REACT = 7;
    private static final double RUN = 0.27;
    /** Ticks como mucho por combate: cinco minutos. */
    private static final int LIMIT = 6_000;

    private static Supplier<ServerPlayer> who;
    private static Expect expect;

    // Combate en curso
    private static Vec3 home;
    private static Vec3 knock = Vec3.ZERO;
    private static int ticks, moveAt, moveTicks, tries;
    private static float lost, worst, total;
    private static int hits, swings, staggers, lives;
    private static State before;
    private static List<Move> moves = List.of();

    private BossCheck() {}

    static void plan(List<BooleanSupplier> steps, Supplier<ServerPlayer> player, Expect check) {
        who = player;
        expect = check;
        List<BossDef> defs = Bosses.ordered();
        for (int i = 0; i < defs.size(); i++) {
            BossDef def = defs.get(i);
            int level = LEVELS[i];
            steps.add(once(() -> { dress(level, false); begin(def, BossMode.NORMAL); }));
            steps.add(() -> stand(def));
            steps.add(once(() -> stances(def, BossMode.NORMAL)));
            steps.add(once(() -> BossArena.forfeit(p())));
            steps.add(wait(5));
            steps.add(once(() -> back(def, false)));
            steps.add(once(() -> { dress(level, false); begin(def, BossMode.NORMAL); }));
            steps.add(() -> fight(def, BossMode.NORMAL));
            steps.add(wait(70));
            steps.add(once(() -> back(def, true)));
        }
        for (BossDef def : defs) {
            steps.add(once(() -> { dress(EMPOWERED_LEVEL, true); begin(def, BossMode.EMPOWERED); }));
            steps.add(() -> fight(def, BossMode.EMPOWERED));
            steps.add(wait(70));
        }
    }

    private static BooleanSupplier once(Runnable action) {
        return () -> { action.run(); return true; };
    }

    private static BooleanSupplier wait(int n) {
        int[] left = {n};
        return () -> {
            settle();
            return left[0]-- <= 0;
        };
    }

    private static ServerPlayer p() { return who.get(); }

    /** Lo que hace el juego de verdad cuando el cliente avisa de que ya ha cargado. */
    private static void settle() {
        p().hasChangedDimension();
        p().setClientLoaded(true);
    }

    private static void dress(int level, boolean netherite) {
        ServerPlayer p = p();
        p.server.setDifficulty(Difficulty.NORMAL, true); // en Fácil quitarían la mitad
        p.setGameMode(GameType.SURVIVAL);
        p.setInvulnerable(false);
        p.removeAllEffects();
        p.getInventory().clearContent();
        Item[] gear = netherite
                ? new Item[] {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.NETHERITE_SWORD}
                : new Item[] {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.DIAMOND_SWORD};
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        for (int i = 0; i < gear.length; i++) p.setItemSlot(slots[i], new ItemStack(gear[i]));
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setHunterXP(NenProgression.xpForLevel(level));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        cap.setNenActivated(true);
        Stances.enter(p, cap, NenTechnique.TEN);
        HunterAttributes.apply(p, cap);
        p.setHealth(p.getMaxHealth());
    }

    private static void begin(BossDef def, BossMode mode) {
        ServerPlayer p = p();
        home = p.position();
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.getDefeatedBosses().clear();
        expect.that(BossArena.start(p, def, mode), def.id() + ": el combate no empieza");
        settle();
        p.serverLevel().getChunkSource().move(p);
        knock = Vec3.ZERO;
        ticks = moveAt = moveTicks = tries = hits = swings = staggers = lives = 0;
        lost = worst = total = 0;
        before = State.INTRO;
        BossBrain brain = brain();
        moves = brain == null ? List.of() : List.copyOf(brain.kit.moves());
    }

    private static BossBrain brain() { return BossArena.brainOf(p().getUUID()); }

    /** Lo que ha perdido desde la última vez, y otra vez a tope para que no muera midiendo. */
    private static float bleed() {
        ServerPlayer p = p();
        float now = p.getMaxHealth() - p.getHealth();
        p.setHealth(p.getMaxHealth());
        if (now > 0.01F) {
            hits++;
            worst = Math.max(worst, now);
        }
        lost += now;
        total += now;
        return now;
    }

    // ── Quieto ────────────────────────────────────────────────────────────────

    /** Cada ataque, uno a uno, contra alguien que no se mueve. */
    private static boolean stand(BossDef def) {
        BossBrain b = brain();
        if (b == null) {
            expect.that(false, def.id() + ": el combate se corta solo");
            return true;
        }
        ServerPlayer p = p();
        p.setDeltaMovement(Vec3.ZERO);
        p.getFoodData().setFoodLevel(20);
        if (ticks++ < 3 || moveAt >= moves.size()) return moveAt >= moves.size();
        Move m = moves.get(moveAt);
        if (moveTicks == 0) {
            lost = worst = 0;
            hits = 0;
            double d = Math.min(9.0, Math.max(m.min + 1.0, Math.min(3.0, m.max)));
            Vec3 c = b.arena.center();
            b.boss.setHealth(b.boss.getMaxHealth());
            b.boss.setPos(c.add(0, 0, -d / 2));
            p.setPos(c.add(0, 0, d / 2));
            p.invulnerableTime = 0;
            b.face(b.yawToPlayer());
            expect.that(b.force(m.id), def.id() + ": no existe " + m.id);
        }
        bleed();
        moveTicks++;
        boolean ended = b.current() == m && (b.state() == State.IDLE || b.state() == State.STAGGER);
        if (!ended && moveTicks < 260) return false;
        expect.that(ended, def.id() + ": " + m.id + " no termina");
        MyHunterXH.LOGGER.info("JEFE {} {} quieto: {} golpes, el mayor {} %, en total {} %", def.id(), m.id, hits, percent(worst), percent(lost));
        expect.that(worst < p.getMaxHealth() * 0.62F, def.id() + ": " + m.id + " quita de un golpe " + percent(worst) + " %");
        // El amago pega por delante o por detrás: puede tocar el lado bueno.
        if (hits == 0 && ++tries < 6 && !HARMLESS.contains(m.id)) {
            moveTicks = 0;
            return false;
        }
        expect.that(hits > 0 || HARMLESS.contains(m.id), def.id() + ": " + m.id + " no le da a quien está quieto");
        moveAt++;
        moveTicks = tries = 0;
        return false;
    }

    /** Los que no hacen daño por sí mismos. */
    private static final List<String> HARMLESS = List.of("read_stance", "doctor_blythe", "puppets", "decoys");

    private static String percent(float amount) {
        return String.format(Locale.ROOT, "%.0f", 100 * amount / p().getMaxHealth());
    }

    /** El mismo golpe fuerte en cada postura. */
    private static void stances(BossDef def, BossMode mode) {
        ServerPlayer p = p();
        INenCapability cap = NenCapabilityProvider.get(p);
        BossBrain b = brain();
        if (b == null) return;
        float[] took = new float[3];
        NenTechnique[] stance = {NenTechnique.KEN, NenTechnique.TEN, NenTechnique.REN};
        for (int i = 0; i < 3; i++) {
            Stances.enter(p, cap, stance[i]);
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
            b.hit(2.0, true);
            took[i] = p.getMaxHealth() - p.getHealth();
        }
        Stances.enter(p, cap, NenTechnique.TEN);
        p.setHealth(p.getMaxHealth());
        MyHunterXH.LOGGER.info("JEFE {} golpe fuerte: Ken {} %, Ten {} %, Ren {} %, con {} de vida", def.id(),
                percent(took[0]), percent(took[1]), percent(took[2]), (int) p.getMaxHealth());
        expect.that(took[0] > 0 && took[0] < took[1] && took[1] <= took[2] + 0.01F, def.id() + ": Ken no aguanta más que Ten");
        expect.that(took[1] < p.getMaxHealth() * 0.6F, def.id() + ": un golpe fuerte quita " + percent(took[1]) + " %");
    }

    private static void back(BossDef def, boolean won) {
        ServerPlayer p = p();
        INenCapability cap = NenCapabilityProvider.get(p);
        expect.that(!BossArena.isInFight(p.getUUID()), def.id() + ": el combate no se cierra");
        expect.that(p.position().distanceTo(home) < 2, def.id() + ": no vuelve a donde estaba");
        expect.that(p.getHealth() >= p.getMaxHealth() - 0.01F || won, def.id() + ": perder no cura");
        expect.that(cap.hasDefeatedBoss(def.id()) == won, def.id() + ": la victoria no se guarda bien");
        if (!won) expect.that(cap.getCardCount(Cards.bossCardId(def.id())) > 0, def.id() + ": al perder no se devuelve la carta");
    }

    // ── Jugando ───────────────────────────────────────────────────────────────

    /** El combate entero. Si se le acaba la vida, cuenta una vida gastada y sigue. */
    private static boolean fight(BossDef def, BossMode mode) {
        ServerPlayer p = p();
        BossBrain b = brain();
        ticks++;
        if (b == null || !b.boss.isAlive() || ticks >= LIMIT) {
            float left = b == null ? 0 : b.health();
            MyHunterXH.LOGGER.info("JEFE {} {} jugado a nivel {}: {} s, {} golpes suyos, {} recibidos, vidas {}, aturdido {} veces, le queda {} %, fase {}",
                    def.id(), mode, NenCapabilityProvider.get(p).getHunterLevel(), ticks / 20, swings, hits,
                    String.format(Locale.ROOT, "%.2f", total / p.getMaxHealth()), staggers, (int) (left * 100), b == null ? 0 : b.phase());
            expect.that(ticks < LIMIT, def.id() + " " + mode + ": no se le gana en cinco minutos");
            if (b != null && b.boss.isAlive()) b.boss.kill(b.level);
            return true;
        }
        p.getFoodData().setFoodLevel(20);
        bleed();
        if (b.state() == State.STAGGER && before != State.STAGGER) staggers++;
        before = b.state();
        walk(p, b);
        strike(p, b);
        return false;
    }

    /** Se aparta de lo marcado y, si no hay nada, se arrima al jefe. */
    private static void walk(ServerPlayer p, BossBrain b) {
        if (p.hurtMarked) {
            knock = p.getDeltaMovement().multiply(1, 0, 1);
            p.hurtMarked = false;
        }
        p.setDeltaMovement(Vec3.ZERO);
        Vec3 at = p.position(), step = Vec3.ZERO;
        double run = RUN * p.getSpeed() / 0.1F;
        if (danger(b, at)) {
            Vec3 best = null;
            for (double r = 0.5; r <= 9 && best == null; r += 0.5) {
                for (int i = 0; i < 16; i++) {
                    double a = Math.PI / 8 * i;
                    Vec3 to = at.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                    if (b.arena.clamp(to, 0.8).distanceTo(to) < 0.01 && !danger(b, to) && fits(p, to)) { best = to; break; }
                }
            }
            if (best != null) step = best.subtract(at);
        } else {
            Vec3 to = b.boss.position().subtract(at).multiply(1, 0, 1);
            if (to.length() > 2.4) step = to.subtract(to.normalize().scale(2.2));
            if (danger(b, at.add(cut(step, run * 3)))) step = Vec3.ZERO;
        }
        Vec3 next = b.arena.clamp(at.add(cut(step, run)).add(knock), 0.8);
        knock = knock.length() < 0.05 ? Vec3.ZERO : knock.scale(0.8);
        if (!fits(p, next)) {
            // Rodea lo que haya en medio.
            for (int turn : new int[] {50, -50, 90, -90}) {
                Vec3 side = b.arena.clamp(at.add(cut(step, run).yRot((float) Math.toRadians(turn))), 0.8);
                if (fits(p, side)) { next = side; break; }
            }
            if (!fits(p, next)) next = at;
        }
        p.setPos(next.x, b.arena.floor(), next.z);
    }

    private static Vec3 cut(Vec3 v, double max) {
        return v.length() <= max ? v : v.normalize().scale(max);
    }

    private static boolean fits(ServerPlayer p, Vec3 at) {
        return p.serverLevel().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at.x, p.getY(), at.z).deflate(0.05));
    }

    /** ¿Ve ya ahí una zona marcada? Con un pie de margen, como quien no se fía. */
    private static boolean danger(BossBrain b, Vec3 at) {
        for (BossBrain.Threat t : b.threats()) {
            if (b.age() - t.since() < REACT) continue;
            for (int i = 0; i < 5; i++) {
                double a = Math.PI / 2 * i, r = i == 4 ? 0 : 0.35;
                if (t.area().contains(new Vec3(at.x + Math.cos(a) * r, b.arena.floor(), at.z + Math.sin(a) * r))) return true;
            }
        }
        return false;
    }

    private static void strike(ServerPlayer p, BossBrain b) {
        for (Entity e : List.copyOf(b.spawned())) {
            if (e instanceof NenProjectile ball && ball.isReturnable() && ball.getOwner() == b.boss && ball.distanceTo(p) < 3.2) {
                p.attack(ball);
                return;
            }
        }
        if (p.getAttackStrengthScale(0.5F) < 0.95F) return;
        Entity target = b.distance() < 3.2 ? b.boss : null;
        for (Entity e : List.copyOf(b.spawned())) {
            if (target == null && !(e instanceof NenProjectile) && e.distanceTo(p) < 3.2) target = e;
        }
        if (target == null) return;
        p.attack(target);
        p.resetAttackStrengthTicker();
        if (target == b.boss) swings++;
    }
}
