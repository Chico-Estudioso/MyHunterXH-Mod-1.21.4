package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.expedition.Vow;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.fusion.Fusion;
import com.myhunterxh.fusion.FusionState;
import com.myhunterxh.fusion.Fusions;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.fusion.Skill;
import com.myhunterxh.fusion.Stillness;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.Innate;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.Stances;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Las nueve parejas usadas como las usa un jugador, contra enemigos de verdad: que cada ataque haga lo que dice su ficha y que una
 * fusión entera no pegue más que quien no se funde y usa las dos mejores técnicas del mod. Deja una línea {@code PAREJA} por cada cosa,
 * con el daño en puntos: 1 punto es lo que quita un golpe de base 1, así que las cifras valen a cualquier nivel.
 */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FusionTests {

    private static final String FLOOR = "test_floor";
    private static final int LEVEL = 40;

    private FusionTests() {}

    // ── Escenario ─────────────────────────────────────────────────────────────

    private static final class Stage {
        final ServerPlayer p;
        final INenCapability cap;
        final ServerLevel level;
        final Vec3 spot;
        Mob a, b;
        Entity thing;
        float health;
        /** Lo que quita un golpe de base 1. */
        float point = 1;
        float lostA, lostB, healed, hurt, pulled, lifted, sunk;
        private float lastA, lastB, lastHealth;
        final Map<String, Integer> onA = new TreeMap<>(), onB = new TreeMap<>();
        final TreeSet<String> saw = new TreeSet<>();

        Stage(GameTestHelper helper) {
            level = helper.getLevel();
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
            p = MockPlayers.connect(level);
            p.setGameMode(GameType.SURVIVAL);
            p.setClientLoaded(true);
            cap = NenCapabilityProvider.get(p);
            cap.setNenUnlocked(true);
            cap.setNenType(NenType.TRANSMUTER);
            cap.setHunterXP(NenProgression.xpForLevel(LEVEL));
            NenProgression.recalculate(cap);
            cap.setNenActivated(true);
            spot = helper.absoluteVec(new Vec3(3.5, 1, 1.5));
        }

        Vec3 at(double x, double y, double z) { return spot.add(x, y, z); }

        void look(Vec3 at) { p.lookAt(EntityAnchorArgument.Anchor.EYES, at); }
        void look(Entity e) { look(e.getBoundingBox().getCenter()); }

        Mob foe(Vec3 at) {
            Mob mob = Objects.requireNonNull(EntityType.HUSK.create(level, EntitySpawnReason.EVENT));
            mob.setPos(at);
            level.addFreshEntity(mob);
            mob.setNoAi(true);
            mob.setOnGround(true);
            mob.setPersistenceRequired();
            Objects.requireNonNull(mob.getAttribute(Attributes.ARMOR)).setBaseValue(0);
            health(mob, 1000);
            return mob;
        }

        void health(Mob mob, double health) {
            Objects.requireNonNull(mob.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(health);
            mob.setHealth((float) health);
            mob.setAbsorptionAmount(0);
        }

        static void refill(Mob mob) {
            if (!mob.isAlive() || mob.getMaxHealth() < 500 || Stillness.holds(mob)) return;
            Objects.requireNonNull(mob.getAttribute(Attributes.MAX_ABSORPTION)).setBaseValue(2000);
            mob.setHealth(mob.getMaxHealth());
            mob.setAbsorptionAmount(2000);
        }

        static float life(LivingEntity e) { return e.getHealth() + e.getAbsorptionAmount(); }

        void clear() {
            for (Entity e : level.getEntities(p, p.getBoundingBox().inflate(48), e -> !(e instanceof Player))) e.discard();
        }

        /** Todo a cero, y fundido si hay pareja: dos enemigos delante, el primero a tres bloques. */
        Fusion reset(Pair pair, int harmony) {
            Fusions.separate(p);
            clear();
            p.setShiftKeyDown(false);
            p.teleportTo(spot.x, spot.y, spot.z);
            p.setDeltaMovement(Vec3.ZERO);
            p.setOnGround(true);
            p.removeAllEffects();
            p.getInventory().clearContent();
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(10);
            cap.setCurrentAura(cap.getMaxAura());
            Stances.enter(p, cap, NenTechnique.TEN);
            a = foe(at(0, 0, 3));
            b = foe(at(1.5, 0, 2.6));
            look(a);
            onA.clear();
            onB.clear();
            saw.clear();
            thing = null;
            Fusion f = null;
            if (pair != null) {
                cap.fusion().setPair(pair);
                cap.fusion().setHarmony(pair, harmony);
                cap.fusion().setWait(0);
                Fusions.toggle(p);
                f = Fusions.of(p);
                if (f != null) {
                    refill(a);
                    float had = life(a);
                    f.hurt(a, 1);
                    point = had - life(a);
                }
            } else {
                cap.fusion().setPair(null);
            }
            lostA = lostB = healed = hurt = pulled = lifted = sunk = 0;
            mark();
            return f;
        }

        void mark() {
            refill(a);
            refill(b);
            lastA = life(a);
            lastB = life(b);
            lastHealth = p.getHealth();
        }

        void observe() {
            lostA += Math.max(0, lastA - life(a));
            lostB += Math.max(0, lastB - life(b));
            float health = p.getHealth() - lastHealth;
            if (health > 0) healed += health; else hurt -= health;
            Vec3 v = a.getDeltaMovement();
            pulled = Math.max(pulled, (float) v.horizontalDistance());
            lifted = Math.max(lifted, (float) v.y);
            sunk = Math.max(sunk, (float) -v.y);
            note(a, onA);
            note(b, onB);
            mark();
        }

        private static void note(LivingEntity e, Map<String, Integer> to) {
            for (MobEffectInstance i : e.getActiveEffects()) {
                String id = i.getEffect().getRegisteredName();
                to.merge(id.substring(id.indexOf(':') + 1), i.getAmplifier() + 1, Math::max);
            }
        }

        void press(int what) { Fusions.handle(p, what, true); }
        void release(int what) { Fusions.handle(p, what, false); }

        /** Un golpe del enemigo a quien está fundido. */
        void bite(float amount) {
            p.invulnerableTime = 0;
            p.hurtServer(level, p.damageSources().mobAttack(a), amount);
        }

        Arrow arrow(Vec3 from, Vec3 velocity) {
            Arrow arrow = new Arrow(level, from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
            arrow.setOwner(a);
            arrow.setPos(from);
            arrow.setDeltaMovement(velocity);
            level.addFreshEntity(arrow);
            return arrow;
        }

        double pointsA() { return lostA / point; }
        double pointsB() { return lostB / point; }

        String hits(double least) { return pointsA() >= least ? "" : " daña " + one(pointsA()) + " y no " + least + ";"; }
        String hitsBoth(double least) { return hits(least) + (lostB > 0 ? "" : " no alcanza al de al lado;"); }
        String check(boolean ok, String what) { return ok ? "" : " " + what + ";"; }

        /** «efecto» o «efecto:nivel», que es el mínimo. */
        String has(String... effects) {
            StringBuilder out = new StringBuilder();
            for (String e : effects) {
                String[] part = e.split(":");
                if (onA.getOrDefault(part[0], 0) < (part.length > 1 ? Integer.parseInt(part[1]) : 1)) out.append(" le falta ").append(e).append(";");
            }
            return out.toString();
        }

        String sees(String... things) {
            StringBuilder out = new StringBuilder();
            for (String t : things) if (!saw.contains(t)) out.append(" no se ve «").append(t).append("»;");
            return out.toString();
        }
    }

    private static String one(double v) { return String.format(Locale.ROOT, "%.1f", v); }

    // ── Cada ataque ───────────────────────────────────────────────────────────

    /** Lo que se hace en cada tick y lo que tiene que haber pasado al final. {@code name} empieza por el ataque que prueba. */
    private record Trial(Pair pair, String name, int ticks, BiConsumer<Stage, Integer> during, Function<Stage, String> after) {}

    private static final List<Trial> TRIALS = new ArrayList<>();

    private static void trial(Pair pair, String name, int ticks, BiConsumer<Stage, Integer> during, Function<Stage, String> after) {
        TRIALS.add(new Trial(pair, name, ticks, during, after));
    }

    /** Una pulsación al empezar y mirar. */
    private static BiConsumer<Stage, Integer> tap(int slot) { return (s, t) -> { if (t == 2) s.press(slot); }; }

    /** Mantenida esos ticks. */
    private static BiConsumer<Stage, Integer> hold(int slot, int ticks) {
        return (s, t) -> {
            if (t == 2) s.press(slot);
            if (t == 2 + ticks) s.release(slot);
        };
    }

    static {
        // Fénix
        trial(Pair.FENIX, "corona", 70, (s, t) -> { if (t == 2 || t >= 10 && t <= 34 && t % 8 == 2) s.press(0); }, s -> s.hits(5.5) + s.check(s.lostB > 0, "el aro no alcanza al de al lado"));
        trial(Pair.FENIX, "lazo", 60, tap(1), s -> s.hits(3) + s.has("bound") + s.check(s.lifted > 0.1, "no lo levanta"));
        trial(Pair.FENIX, "chispas", 60, tap(2), s -> s.hits(4.5) + s.check(s.pulled > 0.1, "no empuja"));
        trial(Pair.FENIX, "rescoldo", 30, FusionTests::ember, s -> s.sees("bloque", "mascota", "espada") + s.check(s.healed >= s.p.getMaxHealth() * 0.2F, "cura " + s.healed));
        trial(Pair.FENIX, "brasas", 120, (s, t) -> {
            if (t == 2) s.p.teleportTo(s.a.getX(), s.a.getY(), s.a.getZ() - 1);
            if (t == 12) s.p.teleportTo(s.spot.x, s.spot.y, s.spot.z);
            if (t == 16) s.press(Pair.FINISH);
        }, s -> s.hits(16) + s.check(Fusions.of(s.p) == null, "el remate no acaba con la fusión"));

        // Kukulkán
        trial(Pair.KUKULKAN, "torbellino", 60, tap(0), s -> s.hits(4) + s.has("slowness"));
        trial(Pair.KUKULKAN, "caida", 110, (s, t) -> {
            s.look(s.a);
            if (t == 2 || t >= 8 && t % 6 == 2) s.press(1);
        }, s -> s.hits(5.5));
        trial(Pair.KUKULKAN, "cortina", 100, (s, t) -> {
            if (t == 2) s.press(2);
            if (t == 30) s.thing = s.arrow(s.at(0, 1.5, 5), new Vec3(0, 0, -0.6)); // más allá está la pared de la sala
            if (t == 45 && s.thing.isRemoved()) s.saw.add("flecha");
        }, s -> s.hits(4) + s.has("bleeding") + s.sees("flecha") + s.check(s.hurt == 0, "la flecha pasa"));
        trial(Pair.KUKULKAN, "trueque", 20, (s, t) -> {
            Vec3 mine = s.p.position(), its = s.a.position();
            if (t != 2) return;
            s.press(Pair.POWER);
            if (s.p.position().distanceTo(its) < 0.5 && s.a.position().distanceTo(mine) < 0.5) s.saw.add("cambio");
        }, s -> s.sees("cambio"));
        trial(Pair.KUKULKAN, "trueque de un proyectil", 40, (s, t) -> {
            if (t == 2) {
                s.a.setPos(s.at(0, 0, 5));
                s.look(s.at(0, 1.6, 5));
                s.thing = s.arrow(s.at(0, 1.6, 3), new Vec3(0, 0, -0.6));
                s.press(Pair.POWER);
            }
        }, s -> s.check(s.lostA > 0, "la flecha no le da a quien la tiró") + s.check(s.hurt == 0, "la flecha le da a quien la cambia"));
        trial(Pair.KUKULKAN, "retorno", 90, (s, t) -> {
            if (t < 12 && t % 4 == 0) s.arrow(s.at(0, 2, 5), new Vec3(0, 0.4, 1));
            if (t == 14) s.press(Pair.FINISH);
        }, s -> s.hits(14));

        // Kraken
        trial(Pair.KRAKEN, "arpon", 20, tap(0), s -> s.hits(3) + s.check(s.pulled > 0.1, "no lo trae"));
        trial(Pair.KRAKEN, "bajo_la_arena", 40, tap(1), s -> s.hits(4) + s.check(s.lifted > 0.5, "no lo lanza"));
        trial(Pair.KRAKEN, "emboscada", 50, (s, t) -> {
            s.look(s.at(0, 0, 2.6));
            if (t == 2) s.press(2);
        }, s -> s.hits(4.2) + s.has("bound"));
        trial(Pair.KRAKEN, "ocho_manos", 235, (s, t) -> {
            if (t == 0) s.a.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            if (t == 2) s.press(Pair.POWER);
            if (t == 60 && s.a.getMainHandItem().isEmpty()) s.saw.add("sin arma");
            if (t == 234 && s.a.getMainHandItem().is(Items.IRON_SWORD)) s.saw.add("devuelta");
        }, s -> s.hits(4.5) + s.has("exposed") + s.sees("sin arma", "devuelta"));
        trial(Pair.KRAKEN, "las_ocho", 70, tap(Pair.FINISH), s -> s.hits(16));

        // Bloop
        trial(Pair.BLOOP, "tragar", 50, hold(0, 28), s -> s.hits(6) + s.check(s.pulled > 0.2, "no lo aspira"));
        trial(Pair.BLOOP, "desde_abajo", 50, (s, t) -> {
            if (t == 2) s.press(1);
            if (t == 12) s.bite(6);
        }, s -> s.hits(6) + s.check(s.hurt == 0, "le dan bajo tierra") + s.check(s.lifted > 0.5, "no lo lanza"));
        trial(Pair.BLOOP, "eco", 60, (s, t) -> {
            if (t == 2) s.press(2);
            s.a.setPos(s.at(0, 0, 3 + 0.05 * (t % 20)));
        }, s -> s.has("glowing") + s.check(!s.onB.containsKey("glowing"), "ve a quien no se mueve"));
        trial(Pair.BLOOP, "silencio", 60, (s, t) -> {
            Fusion f = Fusions.of(s.p);
            if (t == 2) s.press(Pair.POWER);
            if (t != 30 || f == null) return;
            if (NenControl.isSilenced(s.a)) s.saw.add("mudo");
            s.press(1);
            if (!f.isUntouchable()) s.saw.add("también él");
        }, s -> s.sees("mudo", "también él"));
        trial(Pair.BLOOP, "sonido_guardado", 50, (s, t) -> {
            if (t == 2 || t == 6 || t == 10) s.bite(1);
            if (t == 14) s.press(Pair.FINISH);
        }, s -> s.hitsBoth(14));

        // Dragón
        trial(Pair.DRAGON, "llamarada", 60, hold(0, 40), s -> s.hits(6) + s.check(s.a.isOnFire(), "no arde"));
        trial(Pair.DRAGON, "lluvia", 90, tap(1), s -> s.hits(6));
        trial(Pair.DRAGON, "fuego_enterrado", 60, tap(2), s -> s.hits(5.5) + s.check(s.lifted > 0.4, "no lo lanza"));
        trial(Pair.DRAGON, "tesoro", 20, tap(Pair.POWER), s -> s.hits(1.2) + s.has("bound") + s.check(s.sunk > 1, "no pesa"));
        trial(Pair.DRAGON, "tesoro como una pluma", 20, (s, t) -> {
            s.p.setShiftKeyDown(true);
            if (t == 2) s.press(Pair.POWER);
        }, s -> s.has("slow_falling") + s.check(s.lifted > 1, "no sale volando"));
        trial(Pair.DRAGON, "aliento", 90, (s, t) -> {
            if (t == 2) s.press(Pair.POWER);
            if (t == 10) s.press(Pair.FINISH);
        }, s -> s.hits(15));

        // Grifo
        trial(Pair.GRIFO, "embestida", 40, tap(0), s -> s.hits(2.4) + s.has("bleeding"));
        trial(Pair.GRIFO, "zarpazo", 25, tap(1), s -> s.hits(4.5) + s.check(s.lifted > 0.6, "no lo levanta"));
        trial(Pair.GRIFO, "abanico", 70, hold(2, 38), s -> s.check(s.pointsA() + s.pointsB() >= 6, "las plumas quitan " + one(s.pointsA() + s.pointsB())));
        trial(Pair.GRIFO, "juicio: no me pegues", 60, (s, t) -> {
            if (t == 2) s.press(Pair.POWER);
            if (t == 30) s.bite(1);
        }, s -> s.hits(5.5) + s.has("bound"));
        trial(Pair.GRIFO, "juicio: no pises aquí", 60, (s, t) -> {
            if (t == 0) {
                s.a.setPos(s.at(0, 0, 8));
                s.b.setPos(s.at(2.8, 0, 0)); // que no la pise antes que nadie
            }
            if (t == 2) {
                s.look(s.at(0, 0, 4.4));
                s.press(Pair.POWER);
            }
            if (t == 30) s.a.setPos(s.at(0, 0, 4.4));
            s.a.setOnGround(true);
        }, s -> s.hits(5.5));
        trial(Pair.GRIFO, "juicio: no te alejes", 60, (s, t) -> {
            if (t < 10) s.p.setShiftKeyDown(true);
            if (t == 2) s.press(Pair.POWER);
            if (t == 30) s.a.setPos(s.at(0, 0, 14));
        }, s -> s.hits(5.5));
        trial(Pair.GRIFO, "sentencia", 60, (s, t) -> {
            if (t == 2) s.press(Pair.POWER);
            if (t == 10) s.press(Pair.FINISH);
        }, s -> s.hits(14));

        // Cerbero
        trial(Pair.CERBERO, "rastro", 40, (s, t) -> {
            if (t == 2) s.press(0);
            if (t == 20) s.press(Fusions.STRIKE);
        }, s -> s.has("glowing", "bleeding:2"));
        trial(Pair.CERBERO, "aullido", 20, (s, t) -> {
            if (t == 0) s.a.setTarget(s.b);
            if (t == 2) s.press(1);
            if (t == 6 && s.a.getTarget() == s.p) s.saw.add("va a por él");
        }, s -> s.has("exposed") + s.sees("va a por él"));
        trial(Pair.CERBERO, "dentellada", 50, hold(2, 20), s -> s.hits(6) + s.has("bleeding"));
        trial(Pair.CERBERO, "tres_caminos", 60, (s, t) -> {
            if (t == 2) s.press(Pair.POWER);
            if (t == 6) s.press(2);
            if (t == 26) s.release(2);
        }, s -> s.hits(6) + s.has("exposed", "bleeding") + s.check(s.onA.containsKey("glowing") || s.onB.containsKey("glowing"), "no huele a nadie"));
        trial(Pair.CERBERO, "tres_bocas", 50, tap(Pair.FINISH), s -> s.hitsBoth(18));

        // Hidra
        trial(Pair.HIDRA, "colmillos", 40, tap(0), s -> s.hits(3.3) + s.has("exposed"));
        trial(Pair.HIDRA, "reguero", 140, (s, t) -> {
            if (t == 1) s.look(s.at(0, 0, 3));
            if (t == 2) s.press(1);
        }, s -> s.hits(4) + s.has("melting:5", "slowness"));
        trial(Pair.HIDRA, "cabeza_suelta", 80, tap(2), s -> s.hits(4) + s.has("melting"));
        trial(Pair.HIDRA, "cabeza_suelta quieta", 80, (s, t) -> { if (t == 2 || t == 4) s.press(2); }, s -> s.hits(3));
        trial(Pair.HIDRA, "otra_cabeza", 60, (s, t) -> {
            if (t == 2 || t == 14) s.bite(1);
            if (t == 20 || t == 45) s.press(Pair.POWER);
        }, s -> s.hits(2));
        trial(Pair.HIDRA, "todas_las_cabezas", 60, (s, t) -> {
            if (t == 2) s.bite(1);
            if (t == 6) s.press(Pair.FINISH);
        }, s -> s.hits(11));

        // Pegaso
        trial(Pair.PEGASO, "adelanto", 60, (s, t) -> {
            if (t < 30) s.a.setPos(s.at(-2 + 0.08 * t, 0, 3));
            if (t == 20 || t == 30) {
                double was = s.a.getX();
                s.press(0);
                if (t == 30 && s.a.getX() - was > 0.8) s.saw.add("ya está allí");
            }
        }, s -> s.sees("ya está allí") + s.check(s.onA.containsKey("bound") || s.onA.containsKey("slowness"), "no lo aturde"));
        trial(Pair.PEGASO, "pluma_de_luz", 40, tap(1), s -> s.hits(8));
        trial(Pair.PEGASO, "sin_cuerpo", 40, (s, t) -> {
            if (t == 2) s.press(2);
            if (t == 10) s.bite(6);
            if (t == 12) s.press(Fusions.STRIKE);
        }, s -> s.check(s.hurt == 0, "le dan") + s.check(s.lostA == 0, "puede pegar"));
        trial(Pair.PEGASO, "un_paso_atras", 100, (s, t) -> {
            if (t == 65) {
                s.health = s.p.getHealth();
                s.p.teleportTo(s.spot.x - 2.5, s.spot.y, s.spot.z);
                s.bite(20);
            }
            if (t == 80) {
                s.press(Pair.POWER);
                if (s.p.position().distanceTo(s.spot) < 1) s.saw.add("en su sitio");
                if (s.p.getHealth() >= s.health - 0.01F) s.saw.add("con su vida");
            }
        }, s -> s.sees("en su sitio", "con su vida"));
        trial(Pair.PEGASO, "tres_segundos", 100, (s, t) -> {
            if (t == 2) s.press(Pair.FINISH);
            if (t == 40) {
                if (Stillness.holds(s.a) && Stillness.holds(s.b)) s.saw.add("parados");
                s.press(Fusions.STRIKE);
            }
            if (t == 60 && s.lostA == 0) s.saw.add("aún no duele");
        }, s -> s.hitsBoth(10) + s.sees("parados", "aún no duele") + s.check(!Stillness.holds(s.a), "se queda parado"));
        trial(Pair.PEGASO, "tres_segundos cortado", 40, (s, t) -> {
            if (t == 2) s.press(Pair.FINISH);
            if (t == 10) s.bite(1);
            if (t > 10 && Stillness.holds(s.a)) s.saw.add("parados");
        }, s -> s.check(s.saw.isEmpty(), "se para igual") + s.check(Fusions.of(s.p) != null, "se acaba la fusión"));

        // De todas
        trial(Pair.CERBERO, "golpes", 40, (s, t) -> { if (t >= 2 && t % 9 == 2 && t < 28) s.press(Fusions.STRIKE); }, s -> s.hits(3));
        trial(Pair.CERBERO, "rafaga", 60, (s, t) -> { if (t == 2) s.press(Fusions.RUSH); }, s -> s.hits(5.5) + s.check(s.pulled > 0.8, "no lo lanza al final"));
        trial(Pair.CERBERO, "rafaga: solo remata el último", 60, (s, t) -> {
            if (t == 0) s.health(s.a, 30);
            if (t == 2) s.press(Fusions.RUSH);
            if (t == 34 && s.a.isAlive()) s.saw.add("aguanta");
            if (t == 50 && !s.a.isAlive()) s.saw.add("cae");
        }, s -> s.sees("aguanta", "cae"));
        trial(Pair.CERBERO, "devolver un balón", 30, (s, t) -> {
            if (t == 2 || t == 14) NenProjectile.bossShot(s.a, s.p.getEyePosition().add(s.p.getLookAngle().scale(2)), Vec3.ZERO, 1, 0xFFFFFF)
                    .returnable(who -> s.saw.add(t == 2 ? "de un golpe" : "con la ráfaga"));
            if (t == 3) s.press(Fusions.STRIKE);
            if (t == 5) s.press(Fusions.RUSH);
        }, s -> s.sees("de un golpe", "con la ráfaga"));
        trial(Pair.CERBERO, "rafaga cortada", 60, (s, t) -> {
            if (t == 2) s.press(Fusions.RUSH);
            if (t == 20) s.bite(s.p.getMaxHealth() * 0.6F);
        }, s -> s.check(s.pointsA() < 3, "un golpe fuerte no la corta: " + one(s.pointsA())));
        trial(Pair.CERBERO, "pesado", 40, hold(Fusions.HEAVY, 22), s -> s.hits(4.5) + s.check(s.pulled > 1, "no lo manda lejos"));
        trial(Pair.CERBERO, "agarrar", 60, (s, t) -> {
            if (t == 0) loose(s.a);
            if (t == 2 || t == 20) s.press(Pair.GRAB);
            if (t == 12) {
                s.look(s.b);
                if (s.a.position().distanceTo(s.p.position()) < 3) s.saw.add("en la mano");
            }
        }, s -> s.hits(2.5) + s.sees("en la mano"));
        trial(Pair.CERBERO, "agarrar un bloque", 60, (s, t) -> {
            BlockPos at = BlockPos.containing(s.at(-2, 0, 1));
            if (t == 0) {
                NenConfig.COMMON.impactBlockDamage.set(true);
                s.level.setBlockAndUpdate(at, Blocks.COBBLESTONE.defaultBlockState());
            }
            if (t == 2) {
                s.look(Vec3.atCenterOf(at));
                s.press(Pair.GRAB);
                if (s.level.getBlockState(at).isAir()) s.saw.add("arrancado");
            }
            if (t == 12) s.look(s.a);
            if (t == 16) s.press(Pair.GRAB);
            if (t == 59) NenConfig.COMMON.impactBlockDamage.set(false);
        }, s -> s.hits(2.5) + s.sees("arrancado"));
    }

    /** Se mueve si lo empujan, pero no hace nada por su cuenta. */
    private static void loose(Mob mob) {
        mob.setNoAi(false);
        mob.goalSelector.removeAllGoals(g -> true);
        mob.targetSelector.removeAllGoals(g -> true);
    }

    /** Un bloque roto, una mascota caída, media vida y una espada gastada: todo tiene que volver. */
    private static void ember(Stage s, int t) {
        BlockPos at = BlockPos.containing(s.at(-2, 0, 1));
        if (t == 0) {
            s.level.setBlockAndUpdate(at, Blocks.OAK_PLANKS.defaultBlockState());
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            sword.setDamageValue(200);
            s.p.getInventory().setItem(s.p.getInventory().selected, sword);
            Wolf pet = Objects.requireNonNull(EntityType.WOLF.create(s.level, EntitySpawnReason.EVENT));
            pet.setPos(s.at(-1, 0, 0));
            s.level.addFreshEntity(pet);
            pet.tame(s.p);
            s.thing = pet;
        }
        if (t == 4) {
            s.p.gameMode.destroyBlock(at);
            ((Wolf) s.thing).hurtServer(s.level, s.p.damageSources().mobAttack(s.a), 1000);
            s.p.setHealth(s.p.getMaxHealth() * 0.4F);
            s.mark();
        }
        if (t == 8 && s.level.getBlockState(at).isAir()) s.press(Pair.POWER);
        if (t == 9 && s.level.getBlockState(at).is(Blocks.OAK_PLANKS)) s.saw.add("bloque");
        if (t == 12) {
            if (s.level.getEntitiesOfClass(Wolf.class, s.p.getBoundingBox().inflate(8), w -> w.isAlive() && s.p.getUUID().equals(w.getOwnerUUID())).size() == 1) s.saw.add("mascota");
            if (s.p.getMainHandItem().getDamageValue() < 199) s.saw.add("espada");
        }
        if (t == 20) s.level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
    }

    @GameTest(template = FLOOR, batch = "fusion", timeoutTicks = 20_000)
    public static void everySkillWorks(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Pair pair : Pair.values()) {
            for (Skill skill : pair.skills) {
                if (TRIALS.stream().noneMatch(t -> t.pair == pair && t.name.startsWith(skill.id()))) wrong.add(skill.id() + " no tiene prueba");
            }
        }
        boolean breaks = NenConfig.COMMON.impactBlockDamage.get();
        NenConfig.COMMON.impactBlockDamage.set(false);
        Stage s = new Stage(helper);
        int[] now = {0, 0};
        int failures = Fusions.failures();
        helper.onEachTick(() -> {
            if (now[0] >= TRIALS.size()) {
                NenConfig.COMMON.impactBlockDamage.set(breaks);
                check(wrong, Fusions.failures() == failures, "alguna fusión falla, mira el registro");
                finish(helper, s, wrong);
                return;
            }
            Trial trial = TRIALS.get(now[0]);
            int t = now[1]++;
            if (t == 0 && s.reset(trial.pair, 100) == null) wrong.add(trial.name + ": no se funde");
            trial.during.accept(s, t);
            s.p.doTick(); // sin conexión real nadie le hace avanzar
            s.observe();
            if (t < trial.ticks) return;
            String missing = trial.after.apply(s);
            MyHunterXH.LOGGER.info("PAREJA {} {} | daño {} y {} puntos | empuja {}, sube {} | cura {}, recibe {} | {} | al lado {} | {}{}", trial.pair.id, trial.name,
                    one(s.pointsA()), one(s.pointsB()), one(s.pulled), one(s.lifted), one(s.healed), one(s.hurt), s.onA, s.onB, s.saw, missing.isEmpty() ? "" : " | FALLA:" + missing);
            if (!missing.isEmpty()) wrong.add(trial.pair.id + " " + trial.name + ":" + missing);
            now[0]++;
            now[1] = 0;
        });
    }

    private static void finish(GameTestHelper helper, Stage s, List<String> wrong) {
        Fusions.separate(s.p);
        s.clear();
        s.p.server.getPlayerList().remove(s.p);
        if (!wrong.isEmpty()) helper.fail(String.join(" | ", wrong));
        helper.succeed();
    }

    // ── Una fusión entera ─────────────────────────────────────────────────────

    /** Lo que hace alguien que se conoce la pareja, tick a tick y sin fallar nada. Vale para cualquier sitio donde haya un enemigo delante. */
    static final class Hands {
        private final ServerPlayer p;
        private int busy, heavy = -1, beat, since;

        /** Usa también, una vez cada cosa, lo que no hace daño: solo para ver que no rompe nada. */
        private final boolean everything;

        Hands(ServerPlayer p, boolean everything) {
            this.p = p;
            this.everything = everything;
        }

        /** Falso si no está fundido. */
        boolean play(double distance) {
            Fusion f = Fusions.of(p);
            if (f == null) return false;
            since++;
            if (f.isFinishing()) {
                if (f.pair == Pair.PEGASO) pound();
                return true;
            }
            if (heavy >= 0) {
                if (++heavy < 21) return true;
                Fusions.handle(p, Fusions.HEAVY, false);
                heavy = -1;
                return true;
            }
            if (busy > 0) {
                busy--;
                return true;
            }
            if (f.isHolding() || f.isUntouchable()) return true;
            if (f.left() <= 100) {
                Fusions.handle(p, Pair.FINISH, true);
                if (f.isFinishing()) {
                    doing = "remate";
                    return true;
                }
            }
            for (int slot : ORDER) if (worth(f, slot, distance) && use(f, slot)) return true;
            if (distance > 4) return true;
            if (rushAt <= since) {
                doing = "rafaga";
                Fusions.handle(p, Fusions.RUSH, true);
                rushAt = since + 145;
                busy = 42;
            } else if (heavyAt <= since) {
                doing = "pesado";
                Fusions.handle(p, Fusions.HEAVY, true);
                heavyAt = since + 82;
                heavy = 0;
            } else {
                pound();
            }
            return true;
        }

        private static final int[] ORDER = {Pair.POWER, 0, 1, 2};
        /** Lo que llega lejos. */
        private static final java.util.Set<String> FAR = java.util.Set.of("lazo", "chispas", "torbellino", "arpon", "lluvia", "fuego_enterrado", "embestida", "abanico",
                "colmillos", "cabeza_suelta", "pluma_de_luz", "rastro", "adelanto");
        private int rushAt, heavyAt, twice = -1, twiceAt;
        /** Lo último que ha soltado, y cuánto ha quitado y cuántas veces ha salido cada cosa. */
        String doing = "nada";
        private String was = "";
        private double had;
        private final Map<String, double[]> from = new TreeMap<>();

        /** Apunta lo quitado hasta ahora a lo último que ha soltado. */
        void credit(double total) {
            double[] n = from.computeIfAbsent(doing, k -> new double[2]);
            n[0] += total - had;
            had = total;
            if (!doing.equals(was)) n[1]++;
            was = doing;
        }

        /** De dónde ha salido el daño: parte del total, y veces que lo ha soltado. */
        String sources() {
            StringBuilder out = new StringBuilder();
            from.forEach((what, n) -> { if (n[0] > 0) out.append(what).append(' ').append(Math.round(100 * n[0] / Math.max(0.01, had))).append(" % en ").append((int) n[1]).append(" · "); });
            return out.toString();
        }

        private void pound() {
            if (beat++ % 9 != 0) return;
            doing = "golpes";
            Fusions.handle(p, Fusions.STRIKE, true);
        }

        /** Lo que no serviría de nada ahora mismo. */
        private boolean worth(Fusion f, int slot, double distance) {
            String id = f.pair.skill(slot).id();
            if (f.isResting(slot) || distance > (FAR.contains(id) ? 14 : 6)) return false;
            return switch (id) {
                // No atacan, o solo si hay algo que devolver, que arreglar o de lo que escapar.
                case "rescoldo", "eco", "silencio", "sin_cuerpo", "un_paso_atras", "trueque" -> everything && since / 5 == 60 + slot * 40;
                case "rastro" -> since % 200 < 5;
                case "otra_cabeza" -> f.count(slot) > 0;
                case "corona" -> twice != 0 || since >= twiceAt;
                case "cortina" -> twice != 2 || since >= twiceAt;
                case "cabeza_suelta" -> twice != 2 || since >= twiceAt;
                case "adelanto" -> twice != 0 || since >= twiceAt;
                default -> true;
            };
        }

        private boolean use(Fusion f, int slot) {
            String id = f.pair.skill(slot).id();
            boolean again = false;
            switch (id) {
                case "caida" -> p.setOnGround(false); // en la prueba nadie salta de verdad
                case "corona", "adelanto" -> again = true;
                case "cortina" -> {
                    twice = slot;
                    twiceAt = since + 150;
                }
                default -> {}
            }
            if (!id.equals("rastro")) doing = id;
            Fusions.handle(p, slot, true);
            if (again) {
                twice = slot;
                twiceAt = since + 5;
            }
            busy = id.equals("cabeza_suelta") || id.equals("corona") || id.equals("caida") ? 3 : 5;
            if (id.equals("cabeza_suelta")) {
                twice = slot;
                twiceAt = since + 90;
            }
            return true;
        }
    }

    private static final int WHOLE = 1_200;

    /** Una fusión entera de cada pareja y, al lado, el mismo minuto sin fundirse: las dos mejores técnicas y la espada. */
    @GameTest(template = FLOOR, batch = "fusion_entera", timeoutTicks = 30_000)
    public static void aWholeFusionKnowsItsPlace(GameTestHelper helper) {
        boolean breaks = NenConfig.COMMON.impactBlockDamage.get();
        NenConfig.COMMON.impactBlockDamage.set(false);
        int failures = Fusions.failures();
        Stage s = new Stage(helper);
        List<String> wrong = new ArrayList<>();
        Map<Pair, Double> dealt = new TreeMap<>();
        Hands[] hands = {null};
        double[] apart = new double[4];
        int[] now = {0, 0};
        helper.onEachTick(() -> {
            int index = now[0], t = now[1]++;
            if (index > Pair.values().length) {
                NenConfig.COMMON.impactBlockDamage.set(breaks);
                double most = apart[0];
                dealt.forEach((pair, n) -> {
                    MyHunterXH.LOGGER.info("PAREJA {} entera: {} puntos en un minuto, {} % de lo que hace sin fundirse", pair.id, one(n), Math.round(100 * n / most));
                    if (n > most) wrong.add(pair.id + " quita " + one(n) + ", más que las dos mejores técnicas y la espada (" + one(most) + ")");
                    if (n < most * 0.65) wrong.add(pair.id + " se queda en " + one(n) + " de " + one(most));
                });
                check(wrong, Fusions.failures() == failures, "alguna fusión falla, mira el registro");
                finish(helper, s, wrong);
                return;
            }
            Pair pair = index == 0 ? null : Pair.values()[index - 1];
            if (t == 0) {
                s.reset(pair, 100);
                if (pair == null) {
                    s.p.getInventory().setItem(s.p.getInventory().selected, new ItemStack(Items.DIAMOND_SWORD));
                    for (String id : BEST) s.cap.learnHatsu(id);
                    s.cap.getHatsuCooldowns().clear();
                }
                hands[0] = new Hands(s.p, false);
            }
            // Siempre delante y a tres pasos, y recibiendo un golpe flojo cada dos segundos.
            s.p.setHealth(s.p.getMaxHealth());
            if (s.p.onGround() && Math.abs(s.p.position().distanceTo(s.a.position()) - 2.6) > 1.1) s.p.teleportTo(s.spot.x, s.spot.y, s.spot.z);
            s.a.setPos(s.at(0, 0, 3));
            s.look(s.a);
            if (t % 40 == 20) s.bite(1);
            if (pair == null) unfused(s, apart);
            else hands[0].play(s.p.distanceTo(s.a));
            s.p.doTick();
            s.observe();
            if (pair != null) hands[0].credit(s.lostA);
            if (t < WHOLE + 60) return;
            if (pair == null) {
                apart[0] = s.lostA / unit(s);
                MyHunterXH.LOGGER.info("PAREJA ninguna: {} puntos en un minuto con {} y la espada, {} de aura; {} de esos puntos son de la espada, en {} golpes", one(apart[0]), BEST, one(apart[1]),
                        one(apart[2] / s.point), (int) apart[3]);
            } else {
                dealt.put(pair, s.pointsA());
                MyHunterXH.LOGGER.info("PAREJA {} entera, por partes: {}", pair.id, hands[0].sources());
                if (Fusions.of(s.p) != null) wrong.add(pair.id + " sigue fundido al acabarse el minuto");
            }
            now[0]++;
            now[1] = 0;
        });
    }

    private static final List<String> BEST = List.of("double_orb", "gravity_well");

    private static void unfused(Stage s, double[] apart) {
        float aura = s.cap.getCurrentAura();
        for (String id : BEST) {
            if (s.cap.getHatsuCooldown(id) <= 0) HatsuTests.press(s.p, Objects.requireNonNull(HatsuRegistry.get(id)), false);
        }
        apart[1] += Math.max(0, aura - s.cap.getCurrentAura());
        if (s.p.getAttackStrengthScale(0.5F) >= 0.95F && s.p.distanceTo(s.a) < 3.2) {
            s.a.invulnerableTime = 0;
            float had = Stage.life(s.a);
            s.p.attack(s.a);
            s.p.resetAttackStrengthTicker();
            apart[2] += had - Stage.life(s.a);
            apart[3]++;
        }
    }

    /** Lo que vale un punto, medido fundido con cualquiera. */
    private static float unit(Stage s) {
        float lost = s.lostA;
        s.reset(Pair.FENIX, 100);
        s.lostA = lost;
        return s.point;
    }

    // ── Reglas comunes ────────────────────────────────────────────────────────

    /** Cuánta armonía pide cada cosa, qué se duerme mientras, y que si te tumban os separéis en vez de morir. */
    @GameTest(template = FLOOR, batch = "fusion_reglas", timeoutTicks = 400)
    public static void fusionFollowsItsRules(GameTestHelper helper) {
        Stage s = new Stage(helper);
        List<String> wrong = new ArrayList<>();
        NenConfig cfg = NenConfig.COMMON;
        FusionState state = s.cap.fusion();
        check(wrong, s.reset(Pair.HIDRA, cfg.fusionHarmony.get() - 1) == null, "se funde sin armonía");
        check(wrong, "harmony".equals(Fusions.refusal(s.p)), "no dice que falta armonía");
        Fusion f = s.reset(Pair.HIDRA, cfg.fusionHarmony.get());
        check(wrong, f != null && f.left() == 20 * cfg.fusionSeconds.get(), "con poca armonía no dura lo que toca");
        s.press(2);
        s.press(Pair.FINISH);
        check(wrong, f != null && !f.isResting(2) && !f.isFinishing(), "abre casillas que piden más armonía");
        check(wrong, Vow.sleeps(s.cap, Objects.requireNonNull(HatsuRegistry.get("double_orb"))), "los Hatsus no se duermen");
        check(wrong, "fusion.myhunterxh.innate_asleep".equals(Innate.blocked(s.p, s.cap)), "la habilidad nata sigue despierta");

        f = s.reset(Pair.HIDRA, 100);
        check(wrong, f != null && f.left() == 20 * cfg.fusionLongSeconds.get(), "con toda la armonía no dura más");
        s.bite(100_000);
        check(wrong, s.p.isAlive() && Math.abs(s.p.getHealth() - s.p.getMaxHealth() * cfg.fusionSeparateHealth.get()) < 0.5, "tumbado fundido se queda con " + s.p.getHealth());
        check(wrong, Fusions.of(s.p) == null && state.waitTicks() == 20 * cfg.fusionWait.get(), "tumbado no se separa o no espera");
        check(wrong, "wait".equals(Fusions.refusal(s.p)), "se puede volver a fundir enseguida");
        check(wrong, !Vow.sleeps(s.cap, Objects.requireNonNull(HatsuRegistry.get("double_orb"))), "los Hatsus siguen dormidos al separarse");
        Fusions.toggle(s.p);
        check(wrong, Fusions.of(s.p) == null, "se salta la espera");

        // La elección, la armonía y la espera se guardan; estar fundido, no.
        FusionState copy = new FusionState();
        copy.load(state.save());
        check(wrong, copy.pair() == Pair.HIDRA && copy.harmony() == 100 && copy.waitTicks() == state.waitTicks() && !copy.isFused(), "no se guarda bien");

        // Los estados.
        s.reset(Pair.HIDRA, 100);
        s.health(s.a, 100);
        s.a.setHealth(50);
        s.a.addEffect(new MobEffectInstance(ModEffects.BLEEDING, 100, 2));
        s.a.heal(10);
        check(wrong, s.a.getHealth() == 50, "quien se desangra del todo se cura");
        finish(helper, s, wrong);
    }

    private static void check(List<String> wrong, boolean ok, String what) { if (!ok) wrong.add(what); }

    /** Todo lo que sale en la barra y en la ficha tiene su dibujo y sus textos. */
    @GameTest(template = FLOOR, batch = "fusion_reglas")
    public static void everySkillHasItsIconAndTexts(GameTestHelper helper) {
        TreeSet<String> missing = new TreeSet<>();
        List<Skill> all = new ArrayList<>(List.of(Pair.HANDS, new Skill("rafaga", 0, 0)));
        for (Pair pair : Pair.values()) {
            all.addAll(pair.skills);
            if (FusionTests.class.getResource("/assets/" + MyHunterXH.MOD_ID + "/textures/gui/fusion/mover_" + pair.id + ".png") == null) missing.add("mover_" + pair.id + ".png");
            for (String key : List.of(pair.key(), pair.moveKey(), pair.moveKey() + ".desc")) if (!Language.getInstance().has(key)) missing.add(key);
        }
        for (Skill skill : all) {
            if (FusionTests.class.getResource("/assets/" + MyHunterXH.MOD_ID + "/textures/gui/fusion/" + skill.id() + ".png") == null) missing.add(skill.id() + ".png");
            for (String key : List.of(skill.key(), skill.descKey())) if (!Language.getInstance().has(key)) missing.add(key);
        }
        if (!missing.isEmpty()) helper.fail("Faltan: " + missing);
        helper.succeed();
    }
}
