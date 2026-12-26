package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.hatsu.CastAnim;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.clash.Clashes;
import com.myhunterxh.hatsu.clash.Clashing;
import com.myhunterxh.hatsu.clash.Rhythm;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.in.InHandler;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.Sparring;
import com.myhunterxh.nen.technique.Stances;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** El choque de Hatsus entre personas y contra un rival. Contra los siete jefes lo juega {@link ClashCheck}, en sus arenas. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ClashTests {

    private static final String FLOOR = "test_floor", BALL = "nen_ball";

    private ClashTests() {}

    // ── Las reglas, sin mundo ─────────────────────────────────────────────────

    /** Al compás se aciertan todos, machacar no sirve y quien no pulsa de verdad acierta los que tiene que acertar. */
    @GameTest(template = FLOOR)
    public static void theRhythmIsFair(GameTestHelper helper) {
        for (int every : new int[] {NenConfig.COMMON.clashEvery.get(), NenConfig.COMMON.clashFast.get(), 1}) {
            Rhythm good = new Rhythm(Rhythm.LEAD, every, 5), late = new Rhythm(Rhythm.LEAD, every, 5), mashed = new Rhythm(Rhythm.LEAD, every, 5), off = new Rhythm(Rhythm.LEAD, every, 5);
            for (int t = 0; t <= good.end() + 5; t++) {
                int beat = good.nearest(t);
                if (t == good.at(beat)) good.press(t);
                if (t == late.at(beat) + Rhythm.MARGIN) late.press(t);
                if (t % 2 == 0) mashed.press(t);
                if (!off.isOnBeat(t)) off.press(t);
            }
            if (good.score() != 5 || late.score() != 5) helper.fail("Cada " + every + " ticks, al compás da " + good.score() + " y apurando " + late.score());
            if (mashed.score() > 2 || off.score() != 0) helper.fail("Cada " + every + " ticks, machacando da " + mashed.score() + " y a destiempo " + off.score());
        }
        for (int beats = 1; beats <= 12; beats++) {
            for (int of = 0; of <= beats; of++) {
                int n = 0;
                for (int b = 1; b <= beats; b++) if (Rhythm.falls(b, of, beats)) n++;
                if (n != of) helper.fail("De " + beats + " compases tenía que acertar " + of + " y acierta " + n);
            }
        }
        helper.succeed();
    }

    /** Una técnica nueva que se cargue o se conjure tiene que decir si choca. */
    @GameTest(template = FLOOR)
    public static void everyChargedOneIsDecided(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (HatsuTechnique tech : HatsuRegistry.all()) {
            boolean waits = tech.castMode() == HatsuCastMode.CHARGE || tech.castMode() == HatsuCastMode.CAST_TIME;
            if (waits && !Clashing.isDecided(tech)) wrong.add(tech.id() + " no está en Clashing");
            if (!waits && Clashing.reach(tech) > 0) wrong.add(tech.id() + " choca y ni se carga ni se conjura");
        }
        for (String id : Clashing.clashing()) if (HatsuRegistry.get(id) == null) wrong.add(id + " no existe");
        if (!wrong.isEmpty()) helper.fail(String.join("; ", wrong));
        helper.succeed();
    }

    // ── Dos personas ──────────────────────────────────────────────────────────

    /** Dos frente a frente, y el reloj del choque que tengan entre manos. */
    private static final class Duel {
        final GameTestHelper helper;
        final ServerLevel level;
        final HatsuTechnique tech = Objects.requireNonNull(HatsuRegistry.get(BALL));
        final ServerPlayer a, b;
        final Vec3 spot;
        /** Los cráteres dejarían a uno en un agujero, y desde ahí ni se ven. */
        private final boolean breaks = NenConfig.COMMON.impactBlockDamage.get();

        Duel(GameTestHelper helper) {
            this.helper = helper;
            NenConfig.COMMON.impactBlockDamage.set(false);
            level = helper.getLevel();
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
            level.getServer().setPvpAllowed(true);
            spot = helper.absoluteVec(new Vec3(3.5, 2, 0.5));
            a = join();
            b = join();
            face();
        }

        private ServerPlayer join() {
            ServerPlayer p = MockPlayers.connect(level);
            p.setGameMode(GameType.SURVIVAL);
            MockPlayers.ready(p);
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.setNenUnlocked(true);
            cap.setNenType(NenType.EMITTER);
            cap.setHunterXP(NenProgression.xpForLevel(40));
            NenProgression.recalculate(cap);
            cap.setNenActivated(true);
            cap.learnHatsu(BALL);
            return p;
        }

        /** Los dos en su sitio, mirándose, enteros y descansados. */
        void face() {
            a.setPos(spot);
            b.setPos(spot.add(0, 0, 6));
            for (ServerPlayer p : List.of(a, b)) {
                INenCapability cap = NenCapabilityProvider.get(p);
                cap.getHatsuCooldowns().clear();
                cap.setCurrentAura(cap.getMaxAura());
                Stances.enter(p, cap, NenTechnique.TEN);
                p.setDeltaMovement(Vec3.ZERO);
                p.setHealth(p.getMaxHealth());
                p.getFoodData().setFoodLevel(10); // con hambre no se cura solo
                p.invulnerableTime = 0;
                p.lookAt(EntityAnchorArgument.Anchor.EYES, (p == a ? b : a).getEyePosition());
                Clashes.rested(p);
            }
        }

        /** Con vida de sobra: una bola cargada mata de un golpe a quien no la tenga, y con quien se muere no se choca otra vez. */
        Duel tough() {
            for (ServerPlayer p : List.of(a, b)) Objects.requireNonNull(p.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(1_000);
            face();
            return this;
        }

        /** Sin conexión real nadie les hace avanzar. */
        void tick() { for (ServerPlayer p : List.of(a, b)) if (isIn(p)) p.doTick(); }

        private static boolean isIn(ServerPlayer p) { return p.server.getPlayerList().getPlayers().contains(p); }

        void charge() {
            CastAnim.beginCharge(a, tech);
            CastAnim.beginCharge(b, tech);
        }

        List<NenProjectile> balls() { return level.getEntitiesOfClass(NenProjectile.class, a.getBoundingBox().inflate(24)); }
        void check(boolean ok, String text) {
            if (ok) return;
            NenConfig.COMMON.impactBlockDamage.set(breaks);
            helper.fail(text);
        }

        void free(ServerPlayer p, String who) {
            check(!Clashes.holds(p) && !p.hasEffect(ModEffects.BOUND), who + " se queda trabado");
        }

        void done() {
            balls().forEach(NenProjectile::discard);
            NenConfig.COMMON.impactBlockDamage.set(breaks);
            for (ServerPlayer p : List.of(a, b)) if (isIn(p)) p.server.getPlayerList().remove(p);
            helper.succeed();
        }
    }

    private static Rhythm pace() { return new Rhythm(Rhythm.LEAD, NenConfig.COMMON.clashEvery.get(), NenConfig.COMMON.clashBeats.get()); }

    /**
     * Uno suelta con el otro cargando enfrente: pagan los dos, nadie los toca mientras dura y a quien pierde le llega lo del otro. Primero
     * gana quien suelta, y luego quien estaba cargando. Si nadie acierta más, no le llega nada a nadie.
     */
    @GameTest(template = FLOOR, batch = "choque_personas", timeoutTicks = 900)
    public static void twoPeopleClash(GameTestHelper helper) {
        Duel d = new Duel(helper).tough();
        Rhythm pace = pace();
        int max = d.tech.maxChargeTicks(), last = pace.end() + 60, round = max + 4 + last;
        int[] clock = {0};
        helper.onEachTick(() -> {
            d.tick();
            int at = clock[0] % round, n = clock[0] / round, t = at - max - 4;
            clock[0]++;
            if (at == 0) {
                d.balls().forEach(NenProjectile::discard);
                if (n == 3) {
                    d.done();
                    return;
                }
                d.face();
                d.charge();
            }
            if (t == 0) {
                HatsuTests.press(d.a, d.tech, true);
                d.check(Clashes.holds(d.a) && Clashes.holds(d.b), "Suelta con el otro cargando enfrente y no chocan");
                for (ServerPlayer p : List.of(d.a, d.b)) {
                    INenCapability cap = NenCapabilityProvider.get(p);
                    d.check(cap.getCurrentAura() < cap.getMaxAura() && cap.getHatsuCooldown(BALL) > 0, "Chocar no cuesta lo que lanzar");
                }
                d.a.hurt(d.a.damageSources().generic(), 8);
                d.check(d.a.getHealth() == d.a.getMaxHealth(), "Trabado se le puede pegar");
                d.check(d.balls().size() == 1, "Entre los dos hay " + d.balls().size() + " esferas");
            }
            if (t <= 0) return;
            // Su reloj va por detrás: cuenta cuándo lo dice él, no cuándo llega.
            if (t == pace.at(pace.nearest(t))) {
                if (n != 1) Clashes.press(d.a, t);
                if (n != 0) Clashes.press(d.b, t);
            }
            if (t == pace.at(1) - Rhythm.MARGIN - 6) d.check(d.a.hasEffect(ModEffects.BOUND) && d.b.hasEffect(ModEffects.BOUND), "Trabados pueden irse andando");
            if (t < last - 1) return;
            d.free(d.a, "Quien suelta");
            d.free(d.b, "Quien cargaba");
            float lostA = d.a.getMaxHealth() - d.a.getHealth(), lostB = d.b.getMaxHealth() - d.b.getHealth();
            MyHunterXH.LOGGER.info("CHOQUE entre dos personas, ronda {}: quien suelta pierde {} de vida y el otro {}, de {}", n + 1, lostA, lostB, d.a.getMaxHealth());
            if (n == 0) d.check(lostA == 0 && lostB > 0, "Gana quien suelta y pierden " + lostA + " y " + lostB);
            if (n == 1) d.check(lostA > 0 && lostB == 0, "Gana quien cargaba y pierden " + lostA + " y " + lostB);
            if (n == 2) d.check(lostA == 0 && lostB == 0, "Empatan y pierden " + lostA + " y " + lostB);
            d.check(d.balls().isEmpty(), "Quedan esferas por ahí");
        });
    }

    /** Cuándo no se choca: a media carga, de espaldas, descansando, escondido con In, con quien no carga y si se apaga en los ajustes. */
    @GameTest(template = FLOOR, batch = "choque_no", timeoutTicks = 900)
    public static void itOnlyHappensWhenItShould(GameTestHelper helper) {
        Duel d = new Duel(helper).tough();
        INenCapability cap = NenCapabilityProvider.get(d.a);
        String[] why = {"poca carga", "de espaldas", "sin descansar", "escondido", "el otro no carga", "apagado", "y ahora sí"};
        int max = d.tech.maxChargeTicks(), round = max + 24;
        int[] clock = {0};
        helper.onEachTick(() -> {
            d.tick();
            int at = clock[0] % round, n = clock[0] / round;
            clock[0]++;
            if (at == 0) {
                d.balls().forEach(NenProjectile::discard);
                d.face();
                if (n != 0 && n != 4) d.charge();
                if (n == 4) CastAnim.beginCharge(d.a, d.tech);
                if (n == 3) {
                    cap.setHatsuCooldown(InHandler.REST, 0);
                    d.check(InHandler.toggle(d.a, cap), "No se prepara el In");
                }
                NenConfig.COMMON.clashPlayers.set(n != 5);
            }
            if (n == 0 && at == max - 10) d.charge();
            if (at != max + 2) return;
            if (n == 1) d.a.lookAt(EntityAnchorArgument.Anchor.EYES, d.a.getEyePosition().add(0, 0, -5));
            if (n == 2) Clashes.tire(d.a);
            HatsuTests.press(d.a, d.tech, true);
            boolean clashed = Clashes.holds(d.a);
            d.check(clashed == (n == why.length - 1), why[n] + (clashed ? ": choca" : ": no choca"));
            CastAnim.cancelCharge(d.b);
            if (n < why.length - 1) return;
            // Y quien se va en mitad de uno no deja al otro trabado.
            d.b.server.getPlayerList().remove(d.b);
            d.free(d.a, "Quien se queda solo");
            d.check(d.balls().isEmpty(), "Queda la esfera sin nadie");
            d.done();
        });
    }

    // ── Un rival ──────────────────────────────────────────────────────────────

    /** El rival del Coliseo que carga: sin chocar pega solo a quien siga dentro; chocando, quien gana lo deja sin el suyo y quien pierde se lleva una parte. */
    @GameTest(template = FLOOR, batch = "choque_rival", timeoutTicks = 1_600)
    public static void aRivalCanBeMet(GameTestHelper helper) {
        Duel d = new Duel(helper);
        d.b.server.getPlayerList().remove(d.b);
        int often = NenConfig.COMMON.clashRivalEvery.get(), charge = d.tech.maxChargeTicks();
        NenConfig.COMMON.clashRivalEvery.set(1);
        MentorEntity rival = Objects.requireNonNull(ModEntities.GON.get().spawn(d.level, BlockPos.containing(d.spot.add(0, 0, 4)), MobSpawnType.EVENT));
        // Con aguante: si cae de un golpe se acaba el combate y se cura, y no se ve lo que ha perdido.
        d.check(rival.startArenaBout(d.a, 12, 0.3, true), "No empieza el combate");
        Rhythm pace = pace();
        // Fuera, dentro, gana, pierde.
        int[] n = {0}, t = {-1}, clock = {0};
        boolean[] was = {false};
        float[] had = {0};
        helper.onEachTick(() -> {
            d.tick();
            clock[0]++;
            boolean out = n[0] == 0;
            if (!was[0]) d.a.setHealth(d.a.getMaxHealth());
            if (clock[0] > 380) helper.fail("En la ronda " + n[0] + " no pasa nada en 19 segundos");
            if (!was[0] && rival.isCharging()) {
                was[0] = true;
                t[0] = 0;
                // Dentro, a tres bloques y hacia el centro de la sala: por el borde caería por debajo del círculo.
                d.a.setPos(rival.position().add(0, 0, out ? -9 : rival.getZ() > d.spot.z + 3 ? -3 : 3));
                d.a.setDeltaMovement(Vec3.ZERO);
                d.a.setHealth(d.a.getMaxHealth());
                d.a.invulnerableTime = 0;
                had[0] = d.a.getHealth();
                NenCapabilityProvider.get(d.a).getHatsuCooldowns().clear();
                NenCapabilityProvider.get(d.a).setCurrentAura(NenCapabilityProvider.get(d.a).getMaxAura());
                Clashes.rested(d.a);
                rival.setHealth(rival.getMaxHealth());
                if (n[0] >= 2) CastAnim.beginCharge(d.a, d.tech);
                return;
            }
            if (!was[0]) return;
            t[0]++;
            d.a.lookAt(EntityAnchorArgument.Anchor.EYES, rival.getEyePosition());
            if (n[0] < 2) {
                if (rival.isCharging()) return;
                float lost = had[0] - d.a.getHealth();
                MyHunterXH.LOGGER.info("CHOQUE rival que carga, {}: quita {} de {}", out ? "desde fuera" : "sin apartarse", lost, d.a.getMaxHealth());
                d.check(out ? lost == 0 : lost > 0, (out ? "Desde fuera quita " : "Dentro quita ") + lost + ", a " + d.a.position().subtract(rival.position()));
            } else {
                int beat = t[0] - charge / 2 - 6;
                if (beat == 0) {
                    HatsuTests.press(d.a, d.tech, true);
                    d.check(Clashes.holds(d.a) && Clashes.holds(rival), "No choca con el rival que está cargando");
                }
                if (beat <= 0) return;
                if (n[0] == 2 && beat == pace.at(pace.nearest(beat))) Clashes.press(d.a, beat);
                if (beat < pace.end() + (n[0] == 2 ? 40 : 14)) return;
                float lost = had[0] - d.a.getHealth(), his = rival.getMaxHealth() - rival.getHealth();
                MyHunterXH.LOGGER.info("CHOQUE con un rival, {}: quien juega pierde {} de {} y el rival {} de {}", n[0] == 2 ? "gana" : "pierde", lost, d.a.getMaxHealth(), his, rival.getMaxHealth());
                d.check(rival.isAlive() && rival.isSparring(), "Se acaba el combate a medias");
                d.check(n[0] == 2 ? his > 0 : lost > 0 && lost < d.a.getMaxHealth() * 0.6F, "Al chocar pierden " + lost + " y " + his);
                d.free(d.a, "Quien choca con un rival");
                d.check(!Clashes.holds(rival), "El rival se queda trabado");
            }
            if (++n[0] < 4) {
                was[0] = false;
                clock[0] = 0;
                rival.removeAllEffects();
                rival.spill();
                d.a.setPos(d.spot);
                rival.setPos(d.spot.add(0, 0, 4));
                return;
            }
            NenConfig.COMMON.clashRivalEvery.set(often);
            Sparring.remove(d.a.getUUID());
            rival.discard();
            d.done();
        });
    }
}
