package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ContinentBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.LairPlan;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.PalacePlan;
import com.myhunterxh.expedition.BreathEncounter;
import com.myhunterxh.expedition.BreathSeed;
import com.myhunterxh.expedition.Districts;
import com.myhunterxh.expedition.Expedition;
import com.myhunterxh.expedition.ExpeditionAccess;
import com.myhunterxh.expedition.ExpeditionEvents;
import com.myhunterxh.expedition.ExpeditionState;
import com.myhunterxh.expedition.GateDoors;
import com.myhunterxh.expedition.Offering;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.InnateAbility;
import com.myhunterxh.nen.innate.InnateBuild;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.technique.Stances;
import com.myhunterxh.prestige.Mineral;
import com.myhunterxh.story.StoryChoices;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * El tercer acto jugado en un servidor de verdad: las Puertas, el aire, la presión, los sellos, las cinco guaridas y el tercer renacer. El cuarto
 * lo juega {@link WallCheck}.
 * Cada guarida se juega dos veces: con alguien que no se mueve, que tiene que perder, y con alguien que reacciona. Parte de {@link IslandCheck}.
 */
final class ExpeditionCheck {

    /** Coloca al jugador en un punto. */
    interface Place { void at(double x, double y, double z); }

    /** Nivel con el que se llega al Continente en la tercera vuelta. */
    private static final int LEVEL = 80;
    private static final int REACT = 7;
    /** Golpes que se le perdonan a una guarida contra quien reacciona siempre a tiempo: todo aviso se tiene que poder esquivar. */
    private static final int DODGED = 2;
    private static final double RUN = 0.25;

    private static Supplier<ServerPlayer> who;
    static BiConsumer<Boolean, String> expect;
    static Place place;
    private static int ticks, hits;
    private static float low, last;
    /** Qué le ha dado a quien esquiva: cuándo, cuánto, quién y dónde estaba. */
    private static final StringBuilder BLOWS = new StringBuilder();

    private ExpeditionCheck() {}

    static BooleanSupplier once(Runnable action) {
        return () -> { action.run(); return true; };
    }

    static BooleanSupplier wait(int n) {
        int[] left = {n};
        return () -> left[0]-- <= 0;
    }

    /** Espera a que pase algo; si no pasa en {@code most} ticks, es un fallo. */
    static BooleanSupplier until(String what, int most, BooleanSupplier done) {
        int[] left = {most};
        return () -> {
            boolean ok = done.getAsBoolean();
            if (!ok && left[0]-- > 0) return false;
            expect.accept(ok, "Expedición: " + what);
            return true;
        };
    }

    /** Terreno que se retiene: los ticks van tan deprisa que se descargaría antes de que lo sostenga el jugador. */
    private static ContinentSite held;

    /** La prueba va acelerada y no espera al terreno: lo que hay alrededor de un lugar se carga antes de ir. */
    static void load(ContinentSite site) {
        hold(false);
        held = site;
        hold(true);
    }

    static void hold(boolean on) {
        if (held == null) return;
        ServerLevel land = Objects.requireNonNull(p().server.getLevel(Porpora.DIM));
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) land.setChunkForced((held.x >> 4) + x, (held.z >> 4) + z, on);
        if (!on) held = null;
    }

    static ServerPlayer p() { return who.get(); }
    static INenCapability cap() { return NenCapabilityProvider.get(p()); }
    static ExpeditionState state() { return cap().expedition(); }

    static void stand(ContinentSite site, double dx, double dz) { place.at(site.x + 0.5 + dx, site.floor, site.z + 0.5 + dz); }

    static void plan(List<BooleanSupplier> steps, Supplier<ServerPlayer> player, BiConsumer<Boolean, String> check, Place put) {
        who = player;
        expect = check;
        place = put;
        steps.add(once(ExpeditionCheck::prepare));
        gates(steps);
        firstDistrict(steps);
        for (Realm realm : Realm.inner()) if (!realm.calamity.isEmpty()) lair(steps, realm);
        returnHome(steps);
        WallCheck.plan(steps);
    }

    // ── El aire y las Puertas ─────────────────────────────────────────────────

    private static void prepare() {
        NenConfig.COMMON.storyRetrySeconds.set(1);
        StoryDialogue.clear(p());
        INenCapability cap = cap();
        cap.innate().setRebirths(Districts.ACT_THREE);
        cap.innate().setBuild(new InnateBuild(InnateAbility.DEVORADOR, new int[]{2, 1, 0}, Set.of(), ElementAffinity.NONE));
        cap.expedition().beginLap(Districts.ACT_THREE);
        cap.expedition().setSeedFound(true);
        cap.expedition().see(ExpeditionState.SEEN_THREAT);
        BossCheck.dress(LEVEL, true);
        BossCheck.settle();
        Bosses.ordered().forEach(b -> cap.markBossDefeated(b.id()));
        expect.accept(!cap.innate().mustChoose(), "Expedición: el jugador de prueba sigue sin habilidad nata");
        ContinentSite gate = ContinentSite.GATE;
        expect.accept(ExpeditionAccess.refusal(p(), gate.x, gate.z - 60) == null, "Expedición: no se puede ni navegar hasta las Puertas");
        expect.accept(ExpeditionAccess.refusal(p(), gate.x, gate.z + 60) != null, "Expedición: se pasan las Puertas sin permiso");
        // Mar adentro, junto al Confín y sin el fruto.
        place.at(gate.x, ContinentShape.SEA + 6, gate.z - 14);
        p().setNoGravity(true);
        p().setAirSupply(p().getMaxAirSupply());
    }

    private static void gates(List<BooleanSupplier> steps) {
        float[] before = {0};
        steps.add(wait(40));
        steps.add(once(() -> {
            before[0] = p().getHealth();
            expect.accept(ExpeditionEvents.isChoking(p()), "Expedición: se respira en el Confín sin el fruto, en " + ContinentShape.realmAt(p().getX(), p().getZ()));
            expect.accept(GateDoors.openColumns(p().serverLevel()) == 0, "Expedición: las Puertas se abren sin permiso");
        }));
        steps.add(until("sin aire no se hace daño", 400, () -> p().getHealth() < before[0] - 1));
        steps.add(once(() -> {
            MyHunterXH.LOGGER.info("EXPEDICION aire: el primer golpe quita {} %", percent(before[0] - p().getHealth()));
            BreathSeed.eat(p());
            expect.accept(state().hasLungs() && !ExpeditionEvents.isChoking(p()), "Expedición: el fruto no enseña a respirar");
            p().setHealth(p().getMaxHealth());
            StoryDialogue.clear(p());
            // El Palacio: el Primero abre las Puertas y da el mapa sin tener que hablarle.
            IslandSite palace = IslandSite.PALACIO;
            p().setNoGravity(false);
            place.at(palace.x + 0.5, palace.floor + PalacePlan.HALL_FLOOR, palace.z + PalacePlan.ARENA_Z + 3.5);
        }));
        steps.add(until("el Primero no abre las Puertas", 200, () -> state().isOpen()));
        steps.add(once(() -> {
            expect.accept(p().getInventory().countItem(ModItems.CONTINENT_MAP.get()) == 1, "Expedición: no da el mapa");
            expect.accept(cap().innate().rebirths() == Districts.ACT_THREE, "Expedición: el Primero pelea en vez de hablar");
            StoryDialogue.clear(p());
            p().setNoGravity(true);
            load(ContinentSite.GATE);
            place.at(ContinentSite.GATE.x + 0.5, ContinentShape.SEA + 6, ContinentSite.GATE.z - 40);
        }));
        steps.add(until("las Puertas no se abren del todo", 400, () -> GateDoors.openColumns(p().serverLevel()) > GateDoors.LEAF));
        steps.add(once(() -> {
            int open = GateDoors.openColumns(p().serverLevel());
            MyHunterXH.LOGGER.info("EXPEDICION Puertas: {} columnas abiertas a cada lado", open);
            BlockPos way = new BlockPos(ContinentSite.GATE.x, ContinentShape.SEA + 6, ContinentSite.GATE.z);
            for (int dz = -3; dz <= 3; dz++) expect.accept(!p().serverLevel().getBlockState(way.offset(0, 0, dz)).blocksMotion(), "Expedición: algo tapa las Puertas abiertas");
            state().setOpen(false);
        }));
        steps.add(until("las Puertas no se cierran", 200, () -> GateDoors.openColumns(p().serverLevel()) == 0));
        steps.add(once(() -> {
            state().setOpen(true);
            hold(false);
        }));
    }

    // ── El Umbral ─────────────────────────────────────────────────────────────

    private static void firstDistrict(List<BooleanSupplier> steps) {
        int[] took = {0};
        steps.add(once(() -> {
            p().setNoGravity(false);
            ExpeditionAccess.travel(p(), ContinentSite.CAMP);
            BossCheck.settle();
        }));
        steps.add(until("el faro del campamento no se enciende", 200, () -> state().hasBeacon(ContinentSite.CAMP)));
        List<ContinentSite> seals = Districts.seals(Realm.UMBRAL);
        steps.add(once(() -> {
            expect.accept(ExpeditionAccess.shelter(p()) == ContinentSite.CAMP, "Expedición: al morir no se vuelve al campamento");
            expect.accept(!Districts.allowsCards(state(), Realm.UMBRAL), "Expedición: las cartas valen antes de liberar el distrito");
            StoryDialogue.clear(p());
            Stances.off(p(), cap());
            stand(seals.get(0), 0, 3);
        }));
        // Sin la técnica: el sello no se enciende y la presión acaba doliendo.
        float[] before = {0};
        steps.add(once(() -> { before[0] = p().getHealth(); took[0] = 0; }));
        steps.add(until("la presión no hace daño", 4_000, () -> {
            took[0]++;
            p().getFoodData().setFoodLevel(10); // que no se cure sola
            before[0] = Math.max(before[0], p().getHealth());
            return p().getHealth() < before[0] - 0.5F;
        }));
        steps.add(once(() -> {
            MyHunterXH.LOGGER.info("EXPEDICION presión del Umbral: duele a los {} s y quita {} % cada segundo", took[0] / 20, percent(before[0] - p().getHealth()));
            expect.accept(!state().hasSeal(seals.get(0)), "Expedición: un sello se enciende sin la técnica");
            expect.accept(Math.abs(took[0] / 20 - NenConfig.COMMON.pressureSeconds[0].get()) < 12, "Expedición: la presión se llena en " + took[0] / 20 + " s");
            p().setHealth(p().getMaxHealth());
        }));
        for (ContinentSite seal : seals) {
            steps.add(once(() -> {
                Stances.enter(p(), cap(), NenTechnique.TEN);
                stand(seal, 0, 3);
            }));
            steps.add(until("no se enciende " + seal.id, 500, () -> state().hasSeal(seal)));
        }
        steps.add(once(() -> {
            expect.accept(Districts.isFree(state(), Realm.UMBRAL) && Districts.isReached(state(), Realm.TIERRA_ROJA), "Expedición: con los tres sellos no se libera el Umbral");
            expect.accept(Districts.allowsCards(state(), Realm.UMBRAL), "Expedición: las cartas no valen en un distrito liberado");
            expect.accept(!Districts.isReached(state(), Realm.DUNAS), "Expedición: se salta un distrito");
        }));
    }

    // ── Las guaridas ──────────────────────────────────────────────────────────

    private static BreathEncounter trial() { return StoryEncounters.current(p()) instanceof BreathEncounter b ? b : null; }

    static void lair(List<BooleanSupplier> steps, Realm realm) {
        ContinentSite site = ContinentSite.of(realm, ContinentSite.Kind.LAIR);
        BlockPos platform = new BlockPos(site.x + 3, site.floor, site.z);
        steps.add(once(() -> {
            BossCheck.dress(LEVEL, true);
            StoryDialogue.clear(p());
            expect.accept(ExpeditionAccess.refusal(p(), site.x, site.z) == null, "Expedición: no se puede entrar en " + realm.id);
            load(site);
            p().setNoGravity(false); // de pie de verdad: si no hay suelo, se tiene que notar
            stand(site, 0, 9);
            ExpeditionEvents.challenge(p(), site);
            expect.accept(trial() == null, "Expedición: la guarida de " + realm.id + " se abre sin sellos");
            Districts.seals(realm).forEach(state()::light);
        }));
        steps.add(until("no se genera la guarida de " + realm.id, 2_000, () -> p().serverLevel().getBlockState(new BlockPos(site.x, site.floor + LairPlan.ALTAR_Y, site.z))
                .is(ContinentBlocks.CALAMITY_ALTAR.get())));
        steps.add(once(() -> start(realm, site)));
        steps.add(() -> play(realm, site, false));
        steps.add(once(() -> {
            expect.accept(!state().hasBreath(realm), "Expedición: a " + realm.calamity + " se le gana sin moverse");
            expect.accept(p().isAlive() && p().getHealth() > 1, "Expedición: " + realm.calamity + " mata de verdad");
            expect.accept(!p().serverLevel().getBlockState(platform).isAir(), "Expedición: la tarima de " + realm.id + " no vuelve");
        }));
        steps.add(wait(45));
        steps.add(once(() -> {
            BossCheck.dress(LEVEL, true);
            stand(site, 0, 9);
            start(realm, site);
        }));
        steps.add(() -> play(realm, site, true));
        steps.add(once(() -> {
            expect.accept(state().hasBreath(realm), "Expedición: no se puede con " + realm.calamity + " reaccionando a tiempo");
            expect.accept(p().getInventory().countItem(BreathEncounter.breath(realm)) == 1, "Expedición: " + realm.calamity + " no da su Aliento");
            state().addBreath(realm); // que un fallo no arrastre a los siguientes
            StoryDialogue.clear(p());
        }));
        // Y otra vez, despierta: se le devuelve el Aliento en su altar.
        String tint = Offering.tint(realm).id;
        steps.add(wait(45));
        steps.add(once(() -> {
            BossCheck.dress(LEVEL, true);
            stand(site, 0, 9);
            ExpeditionEvents.challenge(p(), site);
            expect.accept(trial() == null, "Expedición: " + realm.calamity + " despierta sin su Aliento");
            p().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BreathEncounter.breath(realm)));
            start(realm, site);
            expect.accept(p().getMainHandItem().isEmpty(), "Expedición: despertar a " + realm.calamity + " no gasta su Aliento");
            awake = true;
        }));
        steps.add(() -> play(realm, site, true));
        steps.add(once(() -> {
            awake = false;
            if (!cap().nameless().owns(tint)) StoryEncounters.forget(p()); // que un fallo no arrastre a los siguientes
            expect.accept(cap().nameless().owns(tint), "Expedición: no se puede con " + realm.calamity + " despierta, o no da su color");
            expect.accept(p().getInventory().countItem(Mineral.ECOLITA.item()) > 0, "Expedición: " + realm.calamity + " despierta no da minerales");
            hold(false);
        }));
    }

    /** Se está jugando contra una despierta. */
    private static boolean awake;

    private static void start(Realm realm, ContinentSite site) {
        BossCheck.settle();
        ExpeditionEvents.challenge(p(), site);
        expect.accept(trial() != null, "Expedición: el altar de " + realm.id + " no responde");
        ticks = hits = 0;
        low = last = p().getMaxHealth();
        BLOWS.setLength(0);
    }

    private static boolean play(Realm realm, ContinentSite site, boolean good) {
        BreathEncounter b = trial();
        ServerPlayer p = p();
        ticks++;
        if (b == null || ticks > 5_000) {
            if (!good && hits == 0) MyHunterXH.LOGGER.error("ISLA: se queda quieto en {}, a {} bloques del altar", p.blockPosition().toShortString(),
                    (int) Math.sqrt(p.blockPosition().distSqr(new BlockPos(site.x, site.floor, site.z))));
            boolean won = awake ? cap().nameless().owns(Offering.tint(realm).id) : state().hasBreath(realm);
            MyHunterXH.LOGGER.info("ALIENTO {} {}: {} en {} s, {} golpes, llega a tener {} % de vida", realm.calamity, awake ? "despierta" : good ? "jugando" : "quieto",
                    won ? "gana" : "pierde", ticks / 20, hits, percent(low));
            if (good && hits > 0) MyHunterXH.LOGGER.info("ALIENTO {} golpes:{}", realm.calamity, BLOWS);
            expect.accept(good || hits > 0, "Expedición: " + realm.calamity + " no le da a quien se queda quieto");
            expect.accept(!good || hits <= DODGED, "Expedición: " + realm.calamity + (awake ? " despierta" : "") + " da " + hits + " golpes a quien los esquiva todos");
            return true;
        }
        p.getFoodData().setFoodLevel(18);
        float now = p.getHealth();
        if (now < last - 0.5F) {
            hits++;
            if (good) BLOWS.append(blow(p, site, last - now));
        }
        last = now;
        low = Math.min(low, now);
        if (!b.hasBegun() || !good) return false;
        hold(b);
        move(b, realm, site);
        return false;
    }

    private static String blow(ServerPlayer p, ContinentSite site, float amount) {
        INenCapability cap = cap();
        DamageSource by = p.getLastDamageSource();
        return String.format(Locale.ROOT, " [t%d: %s %% de %s, a %.1f del centro y %.1f del suelo, %s, aura %.0f, cerca %s]", ticks, percent(amount),
                by == null ? "?" : by.getMsgId() + (by.getEntity() == null ? "" : " (" + by.getEntity().getType().toShortString() + ")"),
                Math.hypot(p.getX() - site.x - 0.5, p.getZ() - site.z - 0.5), p.getY() - site.floor,
                cap.isNenActivated() ? cap.getActiveTechnique() : "sin aura", cap.getCurrentAura(),
                p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24)).stream().map(m -> m.getType().toShortString()).toList());
    }

    private static int asked;

    /** Se pone lo que pide, con su tiempo de reacción, y si no pide nada se cubre con Ten. */
    private static void hold(BreathEncounter b) {
        INenCapability cap = cap();
        Districts.Answer want = b.asking();
        asked = want == null ? 0 : asked + 1;
        if (b.isGasUnseen() && cap.getGyoCooldownTicks() <= 0 && cap.getGyoActiveTicks() <= 0) cap.setGyoActiveTicks(200);
        if (want != null && asked < REACT * 2) return;
        if (want == Districts.Answer.CHANGE) {
            // Una vez, a la contraria: es justo lo que se pide.
            if (asked == REACT * 2) Stances.enter(p(), cap, cap.getActiveTechnique() == NenTechnique.TEN ? NenTechnique.KEN : NenTechnique.TEN);
            return;
        }
        if (want == Districts.Answer.EN) cap.setEnActive(true);
        if (want == Districts.Answer.ZETSU) cap.setEnActive(false);
        NenTechnique next = want == null || !want.isTechnique() || want == Districts.Answer.GYO || want == Districts.Answer.EN ? NenTechnique.TEN : NenTechnique.valueOf(want.name());
        if (cap.getActiveTechnique() == next) return;
        cap.setNenActivated(true);
        Stances.enter(p(), cap, next);
    }

    /** Sale de lo que duele por el camino más corto que no cruce nada a punto de caer, sin acercarse al borde. */
    private static void move(BreathEncounter b, Realm realm, ContinentSite site) {
        ServerPlayer p = p();
        Vec3 middle = new Vec3(site.x + 0.5, site.floor, site.z + 0.5), at = new Vec3(p.getX(), site.floor, p.getZ());
        if (realm == Realm.GRIETA) at = at.add(middle.subtract(at).normalize().scale(0.08)); // el tirón, que en un cliente lo suma él
        if (!b.wantsStillness() && b.isDanger(at, REACT)) {
            Vec3 best = null;
            for (int i = 0; i < 32; i++) {
                Vec3 step = new Vec3(Math.cos(i * Math.PI / 16), 0, Math.sin(i * Math.PI / 16));
                for (double d = 0.5; d < 16; d += 0.5) {
                    Vec3 to = at.add(step.scale(d));
                    if (to.distanceTo(middle) > LairPlan.CLEAR - 0.5) break;
                    if (b.isDanger(to, REACT) || !b.isSafeWalk(at, step, d, RUN, REACT) || best != null && best.distanceTo(at) <= d) continue;
                    best = to;
                    break;
                }
            }
            if (best != null) at = at.add(best.subtract(at).normalize().scale(Math.min(RUN, best.distanceTo(at))));
        }
        p.setPos(at.x, site.floor, at.z);
        p.setDeltaMovement(Vec3.ZERO);
    }

    // ── El tercer renacer ─────────────────────────────────────────────────────

    private static void returnHome(List<BooleanSupplier> steps) {
        steps.add(once(() -> {
            expect.accept(state().breaths() == Districts.BREATHS && Districts.current(state()) == null, "Expedición: quedan distritos con los cinco Alientos");
            expect.accept(ExpeditionAccess.refusal(p(), ContinentSite.of(Realm.FRAGUAS, ContinentSite.Kind.WONDER).x, ContinentSite.of(Realm.FRAGUAS, ContinentSite.Kind.WONDER).z) != null,
                    "Expedición: se cruza la Segunda Muralla");
            BossCheck.dress(LEVEL, true);
            // Viajar de un faro al puerto.
            ExpeditionAccess.travel(p(), ContinentSite.CAMP);
            Expedition.act(p(), "travel:" + Expedition.HARBOUR);
            expect.accept(IslandSite.near(p().getX(), p().getZ(), 8) == IslandSite.PUERTO, "Expedición: desde un faro no se viaja al puerto");
            IslandSite palace = IslandSite.PALACIO;
            place.at(palace.x + 0.5, palace.floor + PalacePlan.HALL_FLOOR, palace.z + PalacePlan.SEAT_Z + 5.5);
        }));
        steps.add(until("el Primero no pregunta por el tercer renacer", 1_200, () -> StoryChoices.openTicket(p()) != 0));
        steps.add(once(() -> StoryChoices.answer(p(), StoryChoices.openTicket(p()), 0)));
        steps.add(until("no se renace por tercera vez", 100, () -> cap().innate().rebirths() == Districts.ACT_THREE + 1));
        steps.add(once(() -> {
            expect.accept(state().hasLungs() && state().isOpen() && state().breaths() == Districts.BREATHS && state().hasBeacon(ContinentSite.CAMP), "Expedición: renacer borra lo del Continente");
            expect.accept(!state().isSeedArc(), "Expedición: la semilla se busca otra vez");
            for (Realm realm : Realm.inner()) {
                if (!realm.calamity.isEmpty()) expect.accept(p().getInventory().countItem(BreathEncounter.breath(realm)) == 0, "Expedición: el Primero no se queda con " + realm.calamity);
            }
            expect.accept(Porpora.isInside(p()) && !p().serverLevel().getBlockState(p().blockPosition()).is(Blocks.LAVA), "Expedición: se renace en mal sitio");
            MyHunterXH.LOGGER.info("EXPEDICION completa: tercer renacer");
        }));
    }

    static String percent(float amount) { return String.format(Locale.ROOT, "%.0f", 100 * amount / p().getMaxHealth()); }
}
