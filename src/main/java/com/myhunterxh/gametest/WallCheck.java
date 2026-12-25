package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ContinentBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.GatePlan;
import com.myhunterxh.dimension.continent.LostPlan;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.PalacePlan;
import com.myhunterxh.expedition.ActFour;
import com.myhunterxh.expedition.Currents;
import com.myhunterxh.expedition.Districts;
import com.myhunterxh.expedition.Expedition;
import com.myhunterxh.expedition.ExpeditionAccess;
import com.myhunterxh.expedition.ExpeditionState;
import com.myhunterxh.expedition.Tally;
import com.myhunterxh.expedition.WallCall;
import com.myhunterxh.expedition.WallDoors;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.innate.InnateAbility;
import com.myhunterxh.nen.innate.InnateBuild;
import com.myhunterxh.nen.technique.Stances;
import com.myhunterxh.story.StoryChoices;
import com.myhunterxh.story.StoryDialogue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

import static com.myhunterxh.gametest.ExpeditionCheck.cap;
import static com.myhunterxh.gametest.ExpeditionCheck.expect;
import static com.myhunterxh.gametest.ExpeditionCheck.hold;
import static com.myhunterxh.gametest.ExpeditionCheck.load;
import static com.myhunterxh.gametest.ExpeditionCheck.once;
import static com.myhunterxh.gametest.ExpeditionCheck.p;
import static com.myhunterxh.gametest.ExpeditionCheck.place;
import static com.myhunterxh.gametest.ExpeditionCheck.stand;
import static com.myhunterxh.gametest.ExpeditionCheck.state;
import static com.myhunterxh.gametest.ExpeditionCheck.until;

/**
 * El cuarto acto jugado en un servidor de verdad, a continuación del tercero: la Llamada de cada puerta, sus tres presiones, los recuerdos, las
 * corrientes, las tres guaridas, la pregunta de Beyra y el cuarto renacer.
 */
final class WallCheck {

    private static final int LEVEL = 80;
    /** Ticks que se mira que aguantar bien no duele. */
    private static final int GOOD = 1_600;

    private WallCheck() {}

    static void plan(List<BooleanSupplier> steps) {
        steps.add(once(WallCheck::prepare));
        for (Realm realm : Realm.outer()) {
            door(steps, realm);
            district(steps, realm);
            ExpeditionCheck.lair(steps, realm);
        }
        count(steps);
        palace(steps);
    }

    private static void prepare() {
        hold(false);
        StoryDialogue.clear(p());
        cap().innate().setBuild(new InnateBuild(InnateAbility.DEVORADOR, new int[]{2, 1, 0}, Set.of(), ElementAffinity.NONE));
        BossCheck.dress(LEVEL, true);
        BossCheck.settle();
        Bosses.ordered().forEach(b -> cap().markBossDefeated(b.id()));
        state().see(ExpeditionState.SEEN_WALL);
        expect.accept(Districts.needsName(cap()) && ActFour.isAwaited(cap()), "Muralla: tras el tercer renacer no empieza el cuarto acto");
        expect.accept(!com.myhunterxh.prestige.Offering.isWaiting(cap()), "Muralla: el Primero pide además una pieza de caza");
    }

    // ── La Llamada ────────────────────────────────────────────────────────────

    private static void door(List<BooleanSupplier> steps, Realm realm) {
        ContinentSite door = Districts.door(realm), fire = Districts.beacon(realm);
        boolean[] missed = {false};
        int[] took = {0};
        steps.add(once(() -> {
            BossCheck.dress(LEVEL, true);
            StoryDialogue.clear(p());
            expect.accept(ExpeditionAccess.refusal(p(), fire.x, fire.z) != null, "Muralla: se entra en " + realm.id + " sin llamar");
            load(door);
            ExpeditionAccess.travel(p(), door);
            p().setNoGravity(true);
            BossCheck.settle();
        }));
        steps.add(until("no se genera la puerta de " + realm.id, 2_000, () -> p().serverLevel()
                .getBlockState(new BlockPos(door.x, door.floor + 12, door.z)).blocksMotion()));
        steps.add(once(() -> {
            expect.accept(WallDoors.openColumns(p().serverLevel(), realm) == 0, "Muralla: la puerta de " + realm.id + " está abierta");
            near(door);
            WallCall.touch(p(), door);
        }));
        steps.add(until("nadie contesta en la puerta de " + realm.id, 4_000, () -> WallCall.isCalling(p())));
        steps.add(until("la serie de " + realm.id + " no se puede devolver", 4_000, () -> {
            took[0]++;
            Districts.Answer want = WallCall.waitingFor(p());
            if (want == null) return state().hasDoor(realm);
            // La primera vez se contesta mal a propósito: tiene que enseñar otra serie, no abrir.
            if (!missed[0]) {
                NenTechnique worn = cap().getActiveTechnique();
                for (NenTechnique t : List.of(NenTechnique.TEN, NenTechnique.REN, NenTechnique.KEN)) {
                    if (t == worn || t.name().equals(want.name())) continue;
                    Stances.enter(p(), cap(), t);
                    missed[0] = true;
                    return false;
                }
            }
            Stances.enter(p(), cap(), NenTechnique.valueOf(want.name()));
            return state().hasDoor(realm);
        }));
        steps.add(until("la puerta de " + realm.id + " no se abre del todo", 600, () -> WallDoors.openColumns(p().serverLevel(), realm) > GatePlan.SEALED_HALF));
        steps.add(once(() -> {
            MyHunterXH.LOGGER.info("MURALLA {}: abierta en {} s de Llamada, fallando una vez", realm.id, took[0] / 20);
            Vec3 out = new Vec3(door.x - com.myhunterxh.dimension.island.IslandShape.CENTER_X, 0, door.z - com.myhunterxh.dimension.island.IslandShape.CENTER_Z).normalize();
            for (int d = -4; d <= GatePlan.SEALED_THICK + 4; d++) {
                BlockPos at = new BlockPos((int) Math.round(door.x + out.x * d), door.floor + 2, (int) Math.round(door.z + out.z * d));
                expect.accept(!p().serverLevel().getBlockState(at).blocksMotion(), "Muralla: algo tapa la puerta abierta de " + realm.id + " en " + at.toShortString());
            }
            expect.accept(ExpeditionAccess.refusal(p(), fire.x, fire.z) == null, "Muralla: con la puerta abierta no se entra en " + realm.id);
            StoryDialogue.clear(p());
            hold(false);
        }));
    }

    /** Delante de la puerta, a un par de pasos. */
    private static void near(ContinentSite door) {
        double dx = com.myhunterxh.dimension.island.IslandShape.CENTER_X - door.x, dz = com.myhunterxh.dimension.island.IslandShape.CENTER_Z - door.z, d = Math.hypot(dx, dz);
        place.at(door.x + dx / d * 6, door.floor, door.z + dz / d * 6);
    }

    // ── La hoguera, la presión y los recuerdos ────────────────────────────────

    private static void district(List<BooleanSupplier> steps, Realm realm) {
        ContinentSite fire = Districts.beacon(realm);
        List<ContinentSite> memories = Districts.seals(realm);
        ContinentSite first = memories.getFirst();
        int[] t = {0};
        float[] before = {0}, low = {1};
        steps.add(once(() -> {
            load(fire);
            ExpeditionAccess.travel(p(), fire);
            BossCheck.settle();
        }));
        steps.add(until("no se enciende la hoguera de " + realm.id, 2_000, () -> state().hasBeacon(fire)));
        steps.add(once(() -> {
            StoryDialogue.clear(p());
            load(first);
            place.at(first.x + 0.5, first.floor + 14, first.z + 0.5); // por encima, hasta ver qué hay
            t[0] = 0;
        }));
        steps.add(until("no está el recuerdo de " + first.id, 2_000, () -> p().serverLevel()
                .getBlockState(new BlockPos(first.x, first.floor + LostPlan.MARK_Y, first.z)).is(ContinentBlocks.MEMORY_PLATE.get())));
        // Primero, aguantándola bien: no puede llegar a doler.
        steps.add(once(() -> {
            spots = around(first);
            expect.accept(spots.size() > 1, "Muralla: no hay dónde ponerse de pie junto a " + first.id);
            walk(0);
            BossCheck.dress(LEVEL, true);
            before[0] = 0;
            t[0] = 0;
        }));
        steps.add(() -> {
            endure(realm, t[0]);
            low[0] = Math.min(low[0], p().getHealth() / p().getMaxHealth());
            before[0] = Math.max(before[0], Expedition.pressure(p()));
            return ++t[0] > GOOD;
        });
        steps.add(once(() -> {
            expect.accept(before[0] < 0.6F, "Muralla: en " + realm.id + " la presión llega al " + (int) (before[0] * 100) + " % aguantándola bien");
            expect.accept(low[0] > 0.9F, "Muralla: en " + realm.id + " aguantándola bien se baja al " + (int) (low[0] * 100) + " % de vida");
            MyHunterXH.LOGGER.info("MURALLA {}: aguantándola bien, la presión llega como mucho al {} %", realm.id, (int) (before[0] * 100));
            cap().setEnActive(false);
            Stances.enter(p(), cap(), NenTechnique.TEN);
            p().setHealth(p().getMaxHealth());
            before[0] = p().getHealth();
            t[0] = 0;
        }));
        steps.add(until("en " + realm.id + " la presión no hace daño a quien la ignora", 6_000, () -> {
            t[0]++;
            p().getFoodData().setFoodLevel(10);
            before[0] = Math.max(before[0], p().getHealth());
            if (realm == Realm.TIERRA_VIVA) walk(t[0] / 10); // sin parar quieto
            return p().getHealth() < before[0] - 0.5F;
        }));
        steps.add(once(() -> {
            MyHunterXH.LOGGER.info("MURALLA {}: ignorándola, duele a los {} s y quita {} % cada vez", realm.id, t[0] / 20, ExpeditionCheck.percent(before[0] - p().getHealth()));
            p().setHealth(p().getMaxHealth());
            if (realm == Realm.MAR_COLGANTE) place.at(first.currentX() + 0.5, ContinentShape.SEA + 2, first.currentZ() + 0.5);
        }));
        if (realm == Realm.MAR_COLGANTE) {
            steps.add(until("la corriente no levanta", 60, () -> p().hasEffect(MobEffects.LEVITATION)));
            steps.add(once(() -> {
                expect.accept(Currents.at(p().position()) == first, "Muralla: la corriente sube a otra isla");
                p().removeAllEffects();
            }));
        }
        steps.add(once(() -> {
            for (int i = 0; i < Districts.MEMORIES; i++) {
                expect.accept(!Districts.isLairOpen(state(), realm), "Muralla: la guarida de " + realm.id + " se abre con " + i + " recuerdos");
                Expedition.remember(p(), memories.get(i));
            }
            expect.accept(Districts.isLairOpen(state(), realm), "Muralla: con " + Districts.MEMORIES + " recuerdos no se abre la guarida de " + realm.id);
            int jenny = cap().getJenny();
            for (ContinentSite s : memories) Expedition.remember(p(), s);
            expect.accept(cap().getJenny() == jenny + NenConfig.COMMON.memoryJenny.get(), "Muralla: encontrarlos a todos en " + realm.id + " da " + (cap().getJenny() - jenny) + " Jenny");
            // La guarida comprueba por su cuenta que sin ellos no se abre.
            state().forgetSeals(realm);
            StoryDialogue.clear(p());
            hold(false);
        }));
    }

    /** Dónde se puede estar de pie alrededor del recuerdo que se mira. */
    private static List<Vec3> spots = List.of();

    /** Un paso a un lado y otro al otro. */
    private static void walk(int turn) {
        Vec3 at = turn % 2 == 0 ? spots.getFirst() : spots.getLast();
        place.at(at.x, at.y, at.z);
    }

    /** Los sitios con suelo debajo y sitio para la cabeza, a cinco pasos: cada recuerdo tiene lo suyo alrededor. */
    private static List<Vec3> around(ContinentSite site) {
        ServerLevel level = p().serverLevel();
        List<Vec3> found = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            for (int y = site.floor - 1; y <= site.floor + 4; y++) {
                BlockPos feet = BlockPos.containing(site.x + 0.5 + Math.cos(a) * 4.7, y, site.z + 0.5 + Math.sin(a) * 4.7);
                if (level.getBlockState(feet.below()).blocksMotion() && level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()) {
                    found.add(Vec3.atBottomCenterOf(feet));
                    break;
                }
            }
        }
        return found;
    }

    /** Lo que haría quien ha entendido el distrito. */
    private static void endure(Realm realm, int t) {
        switch (realm) {
            case FRAGUAS -> {
                if (t % 200 == 0) Stances.enter(p(), cap(), t % 400 == 0 ? NenTechnique.KEN : NenTechnique.TEN);
            }
            case MAR_COLGANTE -> cap().setEnActive(true);
            default -> {
                // Anda entre latido y latido, y se para cuando avisa.
                if (p().server.getTickCount() % 100 < 65) walk(t / 5);
            }
        }
    }

    // ── La cuenta y el Palacio ────────────────────────────────────────────────

    private static void count(List<BooleanSupplier> steps) {
        steps.add(once(() -> {
            expect.accept(state().outerBreaths() == Realm.outer().length && Districts.now(cap()) == null, "Muralla: faltan Calamidades");
            expect.accept(!ActFour.knowsName(cap()), "Muralla: se sabe el nombre sin haber hablado con Beyra");
            BossCheck.dress(LEVEL, true);
            StoryDialogue.clear(p());
            // Con la cuerda se viaja desde cualquier sitio; sin ella, no.
            ContinentSite mouth = ActFour.mouth(), camp = Districts.beacon(Realm.TIERRA_VIVA);
            ExpeditionAccess.travel(p(), mouth);
            Expedition.act(p(), "travel:" + camp.id);
            expect.accept(camp.distance(p().getX(), p().getZ()) > 60, "Muralla: se viaja sin la cuerda y sin estar en un fuego");
            p().getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.KNOTTED_CORD.get()));
            Expedition.act(p(), "travel:" + camp.id);
            expect.accept(camp.distance(p().getX(), p().getZ()) < 30, "Muralla: con la cuerda no se viaja");
            ExpeditionAccess.travel(p(), mouth);
            BossCheck.settle();
        }));
        steps.add(until("Beyra no pregunta qué hacer con la cuenta", 6_000, () -> StoryChoices.openTicket(p()) != 0));
        steps.add(once(() -> {
            StoryChoices.answer(p(), StoryChoices.openTicket(p()), 0);
            expect.accept(state().tally() == Tally.MINE && cap().nameless().owns(Tally.MINE.honor.id), "Muralla: la respuesta a Beyra no da su título");
            StoryDialogue.clear(p());
        }));
    }

    private static void palace(List<BooleanSupplier> steps) {
        steps.add(once(() -> {
            BossCheck.dress(LEVEL, true);
            IslandSite palace = IslandSite.PALACIO;
            place.at(palace.x + 0.5, palace.floor + PalacePlan.HALL_FLOOR, palace.z + PalacePlan.SEAT_Z + 5.5);
        }));
        steps.add(until("el Primero no escucha su nombre", 2_000, () -> StoryChoices.openTicket(p()) != 0));
        steps.add(once(() -> StoryChoices.answer(p(), StoryChoices.openTicket(p()), 0)));
        steps.add(until("no se renace por cuarta vez", 100, () -> cap().innate().rebirths() == Districts.ACT_FOUR + 1));
        steps.add(once(() -> {
            expect.accept(state().hasDoor(Realm.TIERRA_VIVA) && state().outerBreaths() == Realm.outer().length && ActFour.knowsName(cap()), "Muralla: renacer borra lo del cuarto acto");
            expect.accept(ActFour.host(cap()).equals("Iven"), "Muralla: se sigue llamando el Primero");
            expect.accept(Porpora.isInside(p()), "Muralla: se renace en mal sitio");
            MyHunterXH.LOGGER.info("MURALLA completa: cuarto renacer");
        }));
    }
}
