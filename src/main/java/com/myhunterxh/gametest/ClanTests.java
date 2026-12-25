package com.myhunterxh.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.company.Building;
import com.myhunterxh.company.BuildingKind;
import com.myhunterxh.company.Candidate;
import com.myhunterxh.company.Clan;
import com.myhunterxh.company.ClanActions;
import com.myhunterxh.company.ClanDebug;
import com.myhunterxh.company.Clans;
import com.myhunterxh.company.Dispatch;
import com.myhunterxh.company.Dojo;
import com.myhunterxh.company.Errand;
import com.myhunterxh.company.Job;
import com.myhunterxh.company.Member;
import com.myhunterxh.company.Mission;
import com.myhunterxh.company.Nature;
import com.myhunterxh.company.Plan;
import com.myhunterxh.company.Plans;
import com.myhunterxh.company.Recruiting;
import com.myhunterxh.company.Stock;
import com.myhunterxh.company.Topic;
import com.myhunterxh.entity.ClanMemberEntity;
import com.myhunterxh.mentor.lesson.LessonKind;
import com.myhunterxh.mentor.lesson.Lessons;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HunterAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * El clan: fundarlo, que lo que se construye quede como en el plano y se llegue andando a cada puesto, y una partida entera jugada por un
 * bot ({@link #economy}), que deja una línea {@code CLAN} cada diez días. De ahí salen los números de {@code BALANCE.md}.
 */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ClanTests {

    private static final String FLOOR = "test_floor";

    private ClanTests() {}

    // ── Reglas ────────────────────────────────────────────────────────────────

    /** Cada plano tiene su puesto de trabajo, sitio para toda la gente que cabe, y cada nivel conserva los puestos del anterior. */
    @GameTest(template = FLOOR)
    public static void plansHoldEveryone(GameTestHelper helper) {
        for (BuildingKind kind : BuildingKind.values()) for (int level = 1; level <= BuildingKind.LEVELS; level++) {
            Plan plan = Plans.of(kind, level);
            if (plan.core() == null || plan.core().isAir()) helper.fail(kind + " " + level + " no tiene puesto de trabajo");
            int places = kind.places(level);
            boolean rests = kind == BuildingKind.CASA;
            int spots = rests ? plan.rests.size() : kind == BuildingKind.DOJO ? plan.stations.size() - 3 + level : plan.stations.size();
            if (spots < places) helper.fail(kind + " " + level + ": " + places + " plazas y " + spots + " sitios");
        }
        helper.succeed();
    }

    /** Todos los textos que puede pedir el clan existen en los dos idiomas. */
    @GameTest(template = FLOOR)
    public static void textsExist(GameTestHelper helper) {
        List<String> keys = new ArrayList<>();
        for (Job j : Job.values()) keys.addAll(List.of("job." + j.id, "job." + j.id + ".what"));
        for (BuildingKind k : BuildingKind.values()) keys.addAll(List.of("building." + k.id, "building." + k.id + ".what"));
        for (Nature n : Nature.values()) keys.add("nature." + n.id);
        for (Topic t : Topic.values()) keys.addAll(List.of("topic." + t.id, "topic." + t.id + ".hint", "reply.backed." + t.id, "reply.doubt." + t.id));
        for (Stock s : Stock.values()) keys.add("stock." + s.name().toLowerCase(java.util.Locale.ROOT));
        for (Dojo.Trial t : Dojo.Trial.values()) keys.add("trial." + t.name().toLowerCase(java.util.Locale.ROOT));
        for (Errand e : Errand.values()) {
            if (e.realm == null) keys.add("errand." + e.id);
            keys.addAll(List.of("errand." + e.id + ".what", "report.won." + e.id, "report.failed." + e.id));
        }
        for (String lang : new String[] {"es_es", "en_us"}) {
            try (var in = ClanTests.class.getResourceAsStream("/assets/myhunterxh/lang/" + lang + ".json")) {
                JsonObject all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (String k : keys) if (!all.has("clan.myhunterxh." + k)) helper.fail(lang + ": falta clan.myhunterxh." + k);
            } catch (java.io.IOException e) {
                helper.fail(lang + ": " + e);
            }
        }
        helper.succeed();
    }

    /** Lo que se guarda vuelve igual. */
    @GameTest(template = FLOOR)
    public static void savesWhole(GameTestHelper helper) {
        Clan clan = paper(3);
        ClanDebug.pass(clan, 3, RandomSource.create(5));
        Clan back = Clan.load(clan.save());
        if (!back.save().equals(clan.save())) helper.fail("El clan cambia al guardarse:\n" + clan.save() + "\n" + back.save());
        helper.succeed();
    }

    /** Sin comida se trabaja la mitad; sin dinero, nada. Y nadie se muere de hambre. */
    @GameTest(template = FLOOR)
    public static void hungerAndWages(GameTestHelper helper) {
        Clan clan = paper(2);
        Member miner = clan.members.stream().filter(m -> m.job == Job.MINERO).findFirst().orElseThrow();
        double fed = clan.output(miner);
        clan.members.forEach(m -> { if (m.job == Job.LABRIEGO) m.job = Job.NINGUNO; });
        clan.ark.clear();
        ClanDebug.pass(clan, 3, RandomSource.create(1));
        if (!clan.hungry || clan.output(miner) > fed * 0.6) helper.fail("Con hambre rinde " + clan.output(miner) + " y sin ella " + fed);
        clan.jenny = 0;
        clan.ark.clear();
        clan.members.forEach(m -> { if (m.job == Job.MERCADER) m.job = Job.NINGUNO; });
        ClanDebug.pass(clan, 1, RandomSource.create(1));
        if (!clan.unpaid || clan.works(miner)) helper.fail("Sin cobrar se sigue trabajando");
        clan.jenny = 10_000;
        ClanDebug.pass(clan, 1, RandomSource.create(1));
        if (clan.unpaid || !clan.works(miner)) helper.fail("Con dinero otra vez, nadie vuelve al trabajo");
        helper.succeed();
    }

    /** Un clan sobre el papel, sin mundo: todos los edificios a ese nivel y diez personas. */
    private static Clan paper(int level) {
        Clan clan = new Clan(UUID.randomUUID(), "Papel");
        clan.banner = BlockPos.ZERO;
        clan.fame = Clan.fameFor(8);
        for (BuildingKind kind : BuildingKind.values()) for (int i = 0; i < (kind == BuildingKind.CASA ? 5 : 1); i++) stand(clan, kind, level);
        clan.members.addAll(ClanDebug.people(clan, 10, RandomSource.create(9)));
        Job[] jobs = {Job.CONSTRUCTOR, Job.LABRIEGO, Job.LABRIEGO, Job.LENADOR, Job.MINERO, Job.MINERO, Job.HERRERO, Job.MERCADER, Job.INSTRUCTOR, Job.ALUMNO};
        for (int i = 0; i < jobs.length; i++) clan.assign(clan.members.get(i), jobs[i]);
        return clan;
    }

    private static Building stand(Clan clan, BuildingKind kind, int level) {
        Building b = new Building(clan.nextId(), kind, BlockPos.ZERO, net.minecraft.world.level.block.Rotation.NONE);
        b.begin(level);
        b.finish();
        clan.buildings.add(b);
        clan.settle();
        return b;
    }

    // ── En el mundo ───────────────────────────────────────────────────────────

    /** Fundar pide lo que tiene que pedir; el pueblo entero queda como en los planos y se llega andando a todas partes. */
    @GameTest(template = FLOOR, timeoutTicks = 1200)
    public static void townStands(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = MockPlayers.connect(level);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.ENHANCER);
        BlockPos far = new BlockPos(6_000, 0, 6_000);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) level.setChunkForced((far.getX() >> 4) + x, (far.getZ() >> 4) + z, true);
        helper.runAfterDelay(40, () -> {
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, far);
            p.teleportTo(at.getX() + 2.5, at.getY(), at.getZ() + 2.5);
            level.setBlockAndUpdate(at, ModBlocks.CLAN_BANNER.get().defaultBlockState());
            Clans clans = Clans.of(level.getServer());
            cap.innate().setRebirths(1);
            cap.addJenny(NenConfig.COMMON.clanCost.get());
            ClanActions.act(p, "found|Prueba", at);
            if (clans.owned(p) != null) helper.fail("Se funda con un solo renacer");
            cap.innate().setRebirths(2);
            cap.addJenny(-1);
            ClanActions.act(p, "found|Prueba", at);
            if (clans.owned(p) != null) helper.fail("Se funda sin dinero");
            cap.addJenny(1);
            ClanActions.act(p, "found|Prueba", at);
            Clan clan = clans.owned(p);
            if (clan == null) {
                helper.fail("No se puede fundar con dos renaceres y el dinero");
                return;
            }
            if (cap.getJenny() != 0) helper.fail("Fundarlo no se cobra bien: quedan " + cap.getJenny());
            if (clan.members.size() != 2 || clan.members.stream().noneMatch(m -> m.job == Job.CONSTRUCTOR)) helper.fail("No vienen dos personas, una de ellas constructora");
            if (level.getBlockState(at).getDestroyProgress(p, level, at) != 0) helper.fail("El estandarte de un clan se puede romper");

            List<String> faults = new ArrayList<>();
            for (int l = 1; l <= BuildingKind.LEVELS; l++) {
                for (Building b : List.copyOf(clan.buildings)) for (BlockPos pos : BlockPos.betweenClosed(b.origin, b.origin.offset(b.sizeX() - 1, 20, b.sizeZ() - 1))) {
                    level.setBlock(pos, pos.getY() == b.origin.getY() ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
                }
                clan.buildings.clear();
                ClanDebug.town(level, clan, l);
                for (BuildingKind kind : BuildingKind.values()) if (clan.count(kind) < kind.most) faults.add("nivel " + l + ": no cabe " + kind);
                for (Building b : clan.buildings) {
                    ClanDebug.faults(level, b).stream().limit(6).forEach(f -> faults.add(b.kind + " " + b.level + ": " + f));
                    for (BlockPos spot : ClanDebug.spots(b)) if (!ClanDebug.reaches(level, clan, clan.members.get(0), spot)) faults.add(b.kind + " " + b.level + ": no se llega a " + spot.subtract(b.origin) + " girado " + b.turn);
                }
            }
            faults.forEach(f -> MyHunterXH.LOGGER.error("CLAN ERROR: {}", f));
            if (!faults.isEmpty()) helper.fail(faults.size() + " fallos en el pueblo; el primero: " + faults.get(0));
            level.setDayTime(3_000);
            seen(helper, p, clan, at);
        });
    }

    /** La gente se ve, trabaja donde toca, y se le puede dar clase. */
    private static void seen(GameTestHelper helper, ServerPlayer p, Clan clan, BlockPos at) {
        ServerLevel level = helper.getLevel();
        INenCapability cap = NenCapabilityProvider.get(p);
        for (int i = 1; i < 12; i++) helper.runAfterDelay(i * 10L, p::doTick);
        helper.runAfterDelay(120, () -> {
            List<ClanMemberEntity> all = level.getEntitiesOfClass(ClanMemberEntity.class, new AABB(at).inflate(60));
            if (all.size() != clan.members.size()) helper.fail("Son " + clan.members.size() + " y se ven " + all.size() + ": " + ClanDebug.missing(level, clan, all));
            Member pupil = clan.members.stream().filter(m -> m.job == Job.INSTRUCTOR).findFirst().orElseThrow();
            Building dojo = clan.first(BuildingKind.DOJO);
            BlockPos yard = dojo.at(dojo.kind.width / 2, 1, 3);
            p.teleportTo(yard.getX() + 0.5, yard.getY(), yard.getZ() + 0.5);
            ClanActions.act(p, "teach|" + pupil.id + "|FUERZA", BlockPos.ZERO);
            if (Lessons.of(p) != null) helper.fail("Se enseña lo que no se sabe");
            cap.setAttributeEffort(HunterAttribute.FUERZA, HunterAttributes.effortFor(40)); // entrenando de verdad son varios días
            ClanActions.act(p, "teach|" + pupil.id + "|FUERZA", BlockPos.ZERO);
            if (Lessons.of(p) == null) helper.fail("La clase del dojo no empieza: " + Dojo.refusal(clan, pupil, HunterAttribute.FUERZA, cap));
            Lessons.cancel(p);
            Dojo.taught(p, pupil.id, LessonKind.GOLPES, 3);
            if (pupil.mastery[0] != 1) helper.fail("Una clase de oro no llega para la primera maestría");
            if (Dojo.refusal(clan, pupil, HunterAttribute.FUERZA, cap) == null) helper.fail("Se le puede dar clase dos veces el mismo día");
            Member student = clan.members.stream().filter(m -> m.job == Job.ALUMNO).findFirst().orElseThrow();
            int before = student.get(HunterAttribute.FUERZA);
            ClanDebug.pass(clan, 1, level.random);
            if (before < 25 && student.get(HunterAttribute.FUERZA) <= before) helper.fail("El dojo no enseña nada");

            // Romper el puesto de trabajo para el edificio.
            Building forge = clan.first(BuildingKind.FRAGUA);
            Plan plan = Plans.of(forge.kind, forge.level);
            level.removeBlock(forge.at(plan.coreX, plan.coreY, plan.coreZ), false);
            helper.runAfterDelay(200, () -> {
                if (!forge.broken) helper.fail("Sin su yunque de forja, la fragua sigue abierta");
                ClanActions.act(p, "move", BlockPos.ZERO);
                if (clan.banner != null && p.distanceToSqr(at.getCenter()) < 24 * 24) helper.fail("No se puede mudar");
                ClanDebug.forget(p);
                level.getServer().getPlayerList().remove(p);
                for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, false);
                helper.succeed();
            });
        });
    }

    // ── Una partida entera ────────────────────────────────────────────────────

    /**
     * Sesenta días (veinte horas de juego) de alguien que se pasa por el clan cada diez minutos. Una vez sin poner un Jenny suyo, y otras
     * poniendo algo cada uno de los diez primeros días.
     */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void economy(GameTestHelper helper) {
        for (int gift : new int[] {0, 3_000, 8_000}) for (int seed = 1; seed <= 2; seed++) {
            RandomSource random = RandomSource.create(seed * 77L);
            Clan clan = ClanDebug.start(random);
            clan.rebirths = 2;
            for (Errand e : Errand.values()) if (e.realm != null) clan.routes.add(e.realm.id);
            Purse purse = new Purse();
            for (int day = 1; day <= 60; day++) {
                if (day <= 10) purse.given += clan.earn(gift);
                for (int half = 0; half < 2; half++) {
                    manage(clan, purse, random);
                    int before = clan.jenny;
                    for (int s = 0; s < Clan.DAY / 2; s++) clan.second(random);
                    purse.income += clan.jenny - before;
                }
                if (day % 10 != 0) continue;
                MyHunterXH.LOGGER.info("CLAN {}/{} día {}: nivel {} (fama {}), {} personas, caja {}, {} al día (jornales {}), gastado en obras {}, puesto {} Jenny y {} bloques, encargos {}, estrellas {}, media {}, edificios {}{}",
                        gift, seed, day, clan.level(), clan.fame, clan.members.size(), clan.jenny, purse.income / 10, clan.wages(), purse.built, purse.given, purse.lent, clan.missionsWon,
                        clan.members.stream().map(m -> m.stars).sorted(Comparator.reverseOrder()).toList(),
                        clan.members.stream().mapToInt(Member::power).sum() / clan.members.size(),
                        clan.buildings.stream().map(b -> b.kind.id.substring(0, 3) + b.level).toList(), clan.hungry ? " HAMBRE" : clan.unpaid ? " SIN COBRAR" : "");
                purse.income = 0;
                if (day == 20 && gift > 3_000 && clan.level() < 3) helper.fail("A los veinte días el clan no pasa de nivel " + clan.level());
                if (day == 60 && gift > 3_000 && clan.members.stream().noneMatch(m -> m.stars >= 3)) helper.fail("En sesenta días nadie llega a ★3");
            }
        }
        helper.succeed();
    }

    private static final class Purse { long income, lent, given, built; }

    /** Un alumno al que todavía le pueden enseñar algo. */
    private static boolean learning(Clan clan, Member m) {
        if (m.job != Job.ALUMNO) return false;
        for (HunterAttribute a : HunterAttribute.values()) if (m.get(a) < Member.cap(Dojo.best(clan, a))) return true;
        return false;
    }

    /** Lo que haría quien juega al pasarse por allí. */
    private static void manage(Clan clan, Purse purse, RandomSource random) {
        // Contratar: hablar de lo que buscan y de lo que haya.
        for (Candidate c : List.copyOf(clan.board)) {
            for (Topic t : c.likes) if (!c.told.contains(t) && c.talks < Recruiting.TALKS) Recruiting.pitch(clan, c, t);
            if (clan.jenny > 5 * clan.wages()) Recruiting.join(clan, c);
        }
        // Repartir oficios: primero comer, luego construir y llenar el dojo.
        Job[] order = {Job.CONSTRUCTOR, Job.LABRIEGO, Job.INSTRUCTOR, Job.ALUMNO, Job.ALUMNO, Job.MERCADER, Job.LENADOR, Job.MINERO, Job.LABRIEGO, Job.HERRERO, Job.INSTRUCTOR, Job.ALUMNO, Job.ALUMNO, Job.MINERO, Job.MERCADER};
        List<Member> free = new ArrayList<>(clan.members);
        free.removeIf(m -> m.away != 0);
        free.sort(Comparator.comparing((Member m) -> m.job == Job.NINGUNO));
        for (Job j : order) {
            if (clan.places(j) <= clan.taken(j) || free.stream().noneMatch(m -> m.job == Job.NINGUNO)) continue;
            Member m = free.stream().filter(x -> x.job == Job.NINGUNO).findFirst().orElseThrow();
            clan.assign(m, j);
        }
        // Obras: lo más barato que se pueda pagar, con los materiales puestos de fuera solo el primer día.
        BuildingKind[] plan = {BuildingKind.SEDE, BuildingKind.CASA, BuildingKind.HUERTO, BuildingKind.DOJO, BuildingKind.MINA, BuildingKind.MERCADO, BuildingKind.CASA, BuildingKind.ASERRADERO,
                BuildingKind.FRAGUA, BuildingKind.CASA, BuildingKind.EMBARCADERO, BuildingKind.ENFERMERIA, BuildingKind.CASA, BuildingKind.CASA};
        List<BuildingKind> later = List.of(BuildingKind.DOJO, BuildingKind.SEDE, BuildingKind.MINA, BuildingKind.MERCADO, BuildingKind.FRAGUA, BuildingKind.CASA, BuildingKind.HUERTO, BuildingKind.EMBARCADERO);
        int[] want = new int[BuildingKind.values().length];
        for (BuildingKind kind : plan) { // por orden: si no llega para lo siguiente, se ahorra
            if (clan.count(kind) >= ++want[kind.ordinal()] || ClanActions.refusal(clan, kind) != null) continue;
            if (!pay(clan, kind.cost(1), purse, 0)) break;
            stand(clan, kind, 1);
            clan.addFame(15);
        }
        List<Building> old = new ArrayList<>(clan.buildings);
        old.sort(Comparator.comparingInt((Building b) -> b.level * 3 + (later.contains(b.kind) ? later.indexOf(b.kind) : 9)));
        for (Building b : old) {
            if (ClanActions.refusal(clan, b) != null) continue;
            if (!pay(clan, ClanActions.next(b), purse, 1_500)) break;
            b.begin(b.level + 1);
            b.finish();
            clan.addFame(15 * (1 << b.level - 1));
            clan.settle();
            break;
        }
        // Una clase al día por instructor, repartiéndose los atributos, con plata de media.
        List<Member> teachers = clan.members.stream().filter(m -> m.job == Job.INSTRUCTOR).toList();
        for (Member m : teachers) {
            if (!m.ready() || m.classDay == clan.day()) continue;
            int mine = teachers.indexOf(m), pick = -1;
            for (int i = 0; i < m.mastery.length; i++) {
                if (m.mastery[i] < Member.MASTERY && (pick < 0 || m.mastery[i] + (i % teachers.size() == mine ? 0 : 9) < m.mastery[pick] + (pick % teachers.size() == mine ? 0 : 9))) pick = i;
            }
            if (pick >= 0) Dojo.learn(clan, m, pick, 2);
        }
        for (Member m : List.copyOf(clan.members)) {
            int odds = 100;
            if (m.stars < 5) for (Dojo.Trial t : Dojo.Trial.values()) odds = odds * Dojo.chance(m, t, m.stars + 1) / 100;
            if (odds > 45 && m.stars < 5 && m.ready() && clan.jenny > Dojo.fee(m.stars + 1) + 6 * clan.wages()) Dojo.present(clan, m);
        }
        // Encargos: con la menos gente posible que lo saque seis veces de cada diez. A quien le quede algo por aprender se le deja en el dojo.
        for (Mission m : List.copyOf(clan.offers)) {
            for (int size = 1; size <= Dispatch.TEAM; size++) {
                List<Member> team = clan.members.stream().filter(who -> who.ready() && who.job != Job.LABRIEGO && who.job != Job.MERCADER && !learning(clan, who))
                        .sorted(Comparator.comparingInt((Member who) -> -who.get(m.errand.first) - who.get(m.errand.second))).limit(size).toList();
                if (Dispatch.refusal(clan, m, team) != null || Dispatch.chance(m.errand, team) < 60) continue;
                Dispatch.send(clan, m, team);
                break;
            }
        }
    }

    /** Paga del Arca; el dinero que falte no se perdona, los materiales sí se ponen de fuera (y se apuntan). */
    private static boolean pay(Clan clan, BuildingKind.Cost cost, Purse purse, int keep) {
        if (cost.jenny() > 0 && clan.jenny < cost.jenny() + keep + 4 * clan.wages()) return false;
        clan.jenny -= cost.jenny();
        purse.built += cost.jenny();
        purse.lent += cost.wood() - clan.take(Items.OAK_LOG, cost.wood()) + cost.stone() - clan.take(Items.COBBLESTONE, cost.stone()) + cost.iron() - clan.take(Items.IRON_INGOT, cost.iron());
        return true;
    }
}
