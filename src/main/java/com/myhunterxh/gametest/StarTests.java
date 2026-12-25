package com.myhunterxh.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.config.Pace;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas.Umbrella;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.hunt.Trick;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.Rebirth;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.StarTrials;
import com.myhunterxh.prestige.Offering;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Las pruebas de estrella: qué piden en cada vida, que nunca paren la experiencia y que siempre se puedan cumplir. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StarTests {

    private static final String FLOOR = "test_floor";

    private StarTests() {}

    /** Alguien que juega de verdad, con la experiencia de esa estrella y esas vidas a la espalda. */
    private static NenCapability hunter(HunterRank star, int rebirths) {
        NenCapability cap = new NenCapability();
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.ENHANCER);
        cap.innate().setRebirths(rebirths);
        cap.stars().setEnrolled(true);
        xp(cap, star.getXpThreshold());
        return cap;
    }

    private static void xp(INenCapability cap, int xp) {
        cap.setHunterXP(xp);
        NenProgression.recalculate(cap);
    }

    private static StarTrials.Task task(INenCapability cap, HunterRank star, StarTrials.Kind kind) {
        return StarTrials.tasks(cap, star).stream().filter(t -> t.kind() == kind).findFirst().orElseThrow();
    }

    /** Aprende las {@code n} primeras técnicas de esa rama y las usa en combate. */
    private static void practise(INenCapability cap, Umbrella u, int n, int uses) {
        for (int i = 0; i < n; i++) {
            String id = u.nodes().get(i).techniqueId();
            cap.learnHatsu(id);
            cap.stars().practise(id, uses);
        }
    }

    private static void hunt(INenCapability cap, int species) {
        PreyBook.all().stream().limit(species).forEach(p -> cap.stars().hunted(p.id(), Grade.D));
    }

    /** La experiencia y el nivel suben siempre; la estrella espera a que se cumplan las cuatro cosas, y falta cualquiera y espera. */
    @GameTest(template = FLOOR)
    public static void theStarWaitsAndTheLevelDoesNot(GameTestHelper helper) {
        NenCapability cap = hunter(HunterRank.STAR_1, 0);
        if (cap.getHunterRank() != HunterRank.STAR_1 || StarTrials.isWaiting(cap)) helper.fail("La primera estrella pide algo más que experiencia: " + cap.getHunterRank());
        xp(cap, HunterRank.STAR_3.getXpThreshold() + 100);
        if (cap.getHunterRank() != HunterRank.STAR_1 || !StarTrials.isWaiting(cap)) helper.fail("Sin la prueba se llega a " + cap.getHunterRank());
        if (cap.getHunterLevel() < 39) helper.fail("El nivel se queda parado en " + cap.getHunterLevel());

        // Con la experiencia justa no se perdona nada.
        xp(cap, HunterRank.STAR_2.getXpThreshold());
        NenConfig c = NenConfig.COMMON;
        Umbrella u = HatsuUmbrellas.all().iterator().next();
        List<Runnable> two = List.of(() -> cap.stars().note(2, Pace.NORMAL), () -> hunt(cap, c.trialSpecies2.get()),
                () -> practise(cap, u, 2, c.trialUses2.get()), () -> cap.setArenaFloor(c.trialFloor2.get()));
        for (Runnable step : two) {
            if (StarTrials.isMet(cap, HunterRank.STAR_2)) helper.fail("La prueba de la segunda estrella se da por buena a medias");
            step.run();
        }
        if (!StarTrials.isMet(cap, HunterRank.STAR_2)) helper.fail("Con todo hecho falta algo: " + StarTrials.summary(cap, HunterRank.STAR_2));
        cap.stars().pass(HunterRank.STAR_2);
        NenProgression.recalculate(cap);
        if (cap.getHunterRank() != HunterRank.STAR_2 || StarTrials.next(cap) != HunterRank.STAR_3) helper.fail("Superada la prueba, el rango es " + cap.getHunterRank());

        xp(cap, HunterRank.STAR_3.getXpThreshold());
        List<Runnable> three = List.of(() -> { for (int i = 0; i < c.trialTricks.get(); i++) cap.hunt().learn(Trick.values()[i]); }, () -> hunt(cap, c.trialSpecies3.get()),
                () -> practise(cap, u, 3, c.trialUses3.get()), () -> cap.setArenaFloor(c.trialFloor3.get()));
        for (Runnable step : three) {
            if (StarTrials.isMet(cap, HunterRank.STAR_3)) helper.fail("La prueba de la tercera estrella se da por buena a medias");
            step.run();
        }
        if (!StarTrials.isMet(cap, HunterRank.STAR_3)) helper.fail("Con todo hecho falta algo: " + StarTrials.summary(cap, HunterRank.STAR_3));
        cap.stars().pass(HunterRank.STAR_3);
        NenProgression.recalculate(cap);
        if (cap.getHunterRank() != HunterRank.STAR_3 || StarTrials.next(cap) != null) helper.fail("Tras las dos pruebas el rango es " + cap.getHunterRank());
        helper.succeed();
    }

    /** A quien le sobra experiencia se le perdonan cosas, una por cada cuarto de más. El clan, nunca. */
    @GameTest(template = FLOOR)
    public static void theTrialYields(GameTestHelper helper) {
        NenCapability cap = hunter(HunterRank.STAR_2, 0);
        int want = HunterRank.STAR_2.getXpThreshold();
        double part = NenConfig.COMMON.trialYield.get();
        xp(cap, want * 10);
        if (StarTrials.isMet(cap, HunterRank.STAR_2)) helper.fail("Se perdona fundar el clan");
        cap.stars().note(2, Pace.NORMAL);
        if (!StarTrials.isMet(cap, HunterRank.STAR_2)) helper.fail("Con diez veces la experiencia y el clan fundado, la prueba no cede");
        for (int i = 0; i <= 3; i++) {
            xp(cap, (int) Math.ceil(want * (1 + part * i)));
            if (StarTrials.spare(cap, HunterRank.STAR_2) != i) helper.fail("Con " + cap.getHunterXP() + " XP se perdonan " + StarTrials.spare(cap, HunterRank.STAR_2) + " y no " + i);
            if (StarTrials.nextSpare(cap, HunterRank.STAR_2) <= cap.getHunterXP()) helper.fail("La siguiente se perdona con menos de lo que ya hay");
            if (StarTrials.isMet(cap, HunterRank.STAR_2) != (i == 3)) helper.fail("Faltan tres cosas, se perdonan " + i + " y la prueba dice " + StarTrials.isMet(cap, HunterRank.STAR_2));
        }
        xp(cap, want - 1);
        if (StarTrials.spare(cap, HunterRank.STAR_2) != 0) helper.fail("Sin la experiencia de la estrella ya se perdona algo");
        helper.succeed();
    }

    /** La segunda vida pide una sola prueba, sin clan y con menos de todo; desde la tercera, ninguna. Y para renacer otra vez basta con cuatro estrellas. */
    @GameTest(template = FLOOR)
    public static void laterLivesAreShorter(GameTestHelper helper) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.ENHANCER);
        cap.innate().setRebirths(1);
        cap.stars().setEnrolled(true);
        xp(cap, HunterRank.STAR_3.getXpThreshold());
        if (cap.getHunterRank() != HunterRank.STAR_2) helper.fail("En la segunda vida, sin la prueba, el rango es " + cap.getHunterRank());
        List<StarTrials.Task> tasks = StarTrials.tasks(cap, HunterRank.STAR_3);
        if (tasks.size() != 3 || tasks.stream().anyMatch(t -> t.kind() == StarTrials.Kind.CLAN)) helper.fail("La segunda vida pide " + tasks);

        NenConfig c = NenConfig.COMMON;
        Prey easy = PreyBook.byId("minecraft:cow"), alpha = PreyBook.all().stream().filter(Prey::big).findFirst().orElseThrow();
        Prey hard = PreyBook.all().stream().filter(x -> !x.big() && x.level() >= c.trialHardLevel.get()).findFirst().orElseThrow();
        cap.stars().hunted(easy.id(), Grade.B);
        if (task(cap, HunterRank.STAR_3, StarTrials.Kind.HUNT).goal().met()) helper.fail("Una vaca vale como presa difícil");
        cap.stars().hunted(hard.id(), Grade.C);
        cap.stars().hunted(alpha.id(), Grade.C);
        if (task(cap, HunterRank.STAR_3, StarTrials.Kind.HUNT).goal().met()) helper.fail("Vale una pieza C");
        cap.stars().hunted(alpha.id(), Grade.B);
        if (!task(cap, HunterRank.STAR_3, StarTrials.Kind.HUNT).goal().met()) helper.fail("Una alfa con una pieza B no vale");
        practise(cap, HatsuUmbrellas.all().iterator().next(), 1, c.trialUses2.get());
        cap.setArenaFloor(c.trialFloorAgain.get());
        if (!StarTrials.check(p, cap) || cap.getHunterRank() != HunterRank.STAR_3) helper.fail("Con todo hecho no se da la estrella: " + StarTrials.summary(cap, HunterRank.STAR_3));
        if (p.getInventory().countItem(ModItems.GACHA_TOKEN.get()) != 3) helper.fail("La prueba no da sus fichas");
        StarTrials.check(p, cap);
        if (p.getInventory().countItem(ModItems.GACHA_TOKEN.get()) != 3) helper.fail("La prueba paga dos veces");
        cap.stars().setEnrolled(false);
        p.server.getPlayerList().remove(p);

        for (int lives = 2; lives <= 5; lives++) {
            NenCapability old = hunter(HunterRank.STAR_3, lives);
            if (old.getHunterRank() != HunterRank.STAR_3 || StarTrials.next(old) != null) helper.fail("Tras " + lives + " renaceres todavía hay pruebas");
        }
        if (Offering.rank(hunter(HunterRank.HUNTER, 1)) != HunterRank.STAR_4 || Offering.rank(hunter(HunterRank.HUNTER, 2)) != HunterRank.STAR_5) helper.fail("El segundo renacer no pide cuatro estrellas, o el tercero no pide cinco");
        helper.succeed();
    }

    /** Quien ya tenía la estrella la conserva, lo hecho en esta vida se guarda, y renacer lo deja a cero sin quitar lo aprendido de Mauro. */
    @GameTest(template = FLOOR)
    public static void savedAndReborn(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        NenCapability old = hunter(HunterRank.STAR_3, 0);
        old.stars().setEnrolled(false);
        old.learnHatsu("nen_ball");
        for (int i = 0; i < 25; i++) old.incrementAbilityUsage("nen_ball");
        StarTrials.enroll(old);
        NenProgression.recalculate(old);
        if (old.getHunterRank() != HunterRank.STAR_3 || StarTrials.next(old) != null) helper.fail("Una partida de antes pierde su estrella: " + old.getHunterRank());
        if (old.stars().practice("nen_ball") != 25) helper.fail("No se le cuenta lo practicado: " + old.stars().practice("nen_ball"));

        NenCapability cap = hunter(HunterRank.STAR_2, 0);
        cap.stars().note(2, Pace.LENTO);
        cap.stars().pass(HunterRank.STAR_2);
        cap.hunt().learn(Trick.PULSO);
        cap.hunt().did(Trick.Feat.CLEAN);
        practise(cap, HatsuUmbrellas.all().iterator().next(), 1, 7);
        hunt(cap, 3);
        cap.coliseum().visit();
        NenCapability back = new NenCapability();
        back.deserializeNBT(registries, cap.serializeNBT(registries));
        if (!back.stars().save().equals(cap.stars().save()) || !back.hunt().save().equals(cap.hunt().save()) || !back.coliseum().hasVisited()) helper.fail("Las pruebas no se guardan enteras");

        NenCapability born = new NenCapability();
        born.deserializeNBT(registries, Rebirth.reborn(cap.serializeNBT(registries), "", 0.5, registries));
        if (!born.stars().isEnrolled() || born.stars().hasPassed(HunterRank.STAR_2) || !born.stars().prey().isEmpty()) helper.fail("Al renacer no se empieza de cero: " + born.stars().save());
        if (!born.hunt().knows(Trick.PULSO) || born.hunt().feat(Trick.Feat.CLEAN) != 1) helper.fail("Al renacer se olvida lo que enseñó Mauro");
        if (!born.coliseum().hasVisited()) helper.fail("Al renacer hay que volver a andar hasta el Coliseo");
        helper.succeed();
    }

    /** Ninguna prueba pide algo a lo que esa misma prueba cierra el paso, y ninguna técnica es una mala elección. */
    @GameTest(template = FLOOR)
    public static void nothingLocksItself(GameTestHelper helper) {
        NenConfig c = NenConfig.COMMON;
        for (Umbrella u : HatsuUmbrellas.all()) {
            if (u.rank() != MentorRank.PRINCIPIANTE) continue;
            for (int stars = 1; stars <= 2; stars++) {
                HunterRank held = HunterRank.values()[HunterRank.STAR_1.ordinal() + stars - 1];
                long open = u.nodes().stream().map(n -> HatsuRegistry.get(n.techniqueId())).filter(t -> t != null && t.rank().canTrain(held)).count();
                if (open < stars + 1) helper.fail("De " + u.mentorId() + " solo se pueden aprender " + open + " con " + held);
            }
        }
        for (HatsuTechnique t : HatsuRegistry.all()) {
            for (int uses : new int[] {c.trialUses2.get(), c.trialUses3.get()}) {
                int ask = StarTrials.uses(t.id(), uses);
                double minutes = ask * t.cooldownTicks() / 1200.0;
                if (ask < 1 || ask > uses) helper.fail(t.id() + " pide " + ask + " usos");
                if (minutes > 25) helper.fail(t.id() + " necesita " + minutes + " minutos solo de recarga");
            }
        }
        long hard = PreyBook.all().stream().filter(p -> p.big() || p.level() >= c.trialHardLevel.get()).count();
        if (hard < 5) helper.fail("Solo hay " + hard + " presas difíciles");
        helper.succeed();
    }

    /** El ritmo cambia la experiencia y lo que se pide, y nunca pide cero. */
    @GameTest(template = FLOOR)
    public static void paceChangesBothThings(GameTestHelper helper) {
        Pace before = Pace.current();
        try {
            int[] got = new int[Pace.values().length], asked = new int[got.length];
            for (Pace pace : Pace.values()) {
                NenConfig.COMMON.pace.set(pace);
                NenCapability cap = hunter(HunterRank.HUNTER, 0);
                got[pace.ordinal()] = cap.addHunterXP(1_000);
                if (cap.getHunterXP() != got[pace.ordinal()]) helper.fail("Dice que da " + got[pace.ordinal()] + " y da " + cap.getHunterXP());
                cap.stars().note(0, pace);
                hunt(cap, 40);
                String amount = task(cap, HunterRank.STAR_2, StarTrials.Kind.HUNT).goal().amount();
                asked[pace.ordinal()] = Integer.parseInt(amount.substring(amount.indexOf('/') + 1));
            }
            if (got[0] >= got[1] || got[1] >= got[2] || got[1] != 1_000) helper.fail("La experiencia no cambia con el ritmo: " + java.util.Arrays.toString(got));
            if (asked[0] <= asked[1] || asked[1] <= asked[2] || asked[2] < 1) helper.fail("Las pruebas no cambian con el ritmo: " + java.util.Arrays.toString(asked));
        } finally {
            NenConfig.COMMON.pace.set(before);
        }
        helper.succeed();
    }

    /** Todo lo que se compone a trozos tiene su texto en los dos idiomas. */
    @GameTest(template = FLOOR)
    public static void textsExist(GameTestHelper helper) {
        List<String> keys = new ArrayList<>();
        for (StarTrials.Kind k : StarTrials.Kind.values()) {
            String id = k.name().toLowerCase(Locale.ROOT);
            keys.addAll(List.of("trial.myhunterxh.short." + id, "trial.myhunterxh.how." + id, "trial.myhunterxh.how." + id + ".again"));
        }
        for (Trick t : Trick.values()) keys.addAll(List.of("trick.myhunterxh." + t.id(), "trick.myhunterxh." + t.id() + ".gives", "trick.myhunterxh.feat." + t.feat.id()));
        for (Pace p : Pace.values()) keys.add("pace.myhunterxh." + p.id());
        for (String lang : new String[] {"es_es", "en_us"}) {
            try (var in = StarTests.class.getResourceAsStream("/assets/myhunterxh/lang/" + lang + ".json")) {
                JsonObject all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (String k : keys) if (!all.has(k)) helper.fail(lang + ": falta " + k);
            } catch (java.io.IOException e) {
                helper.fail(lang + ": " + e);
            }
        }
        helper.succeed();
    }
}
