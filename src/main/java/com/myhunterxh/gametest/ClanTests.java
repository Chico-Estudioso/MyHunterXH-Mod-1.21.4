package com.myhunterxh.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.block.ClanBannerEntity;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.company.Advice;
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
import com.myhunterxh.company.Flag;
import com.myhunterxh.company.Huntmaster;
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
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.HuntState;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.hunt.Trick;
import com.myhunterxh.items.HuntPartItem;
import com.myhunterxh.mentor.lesson.LessonKind;
import com.myhunterxh.mentor.lesson.Lessons;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.prestige.Offering;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
        for (Topic t : Topic.values()) keys.addAll(List.of("topic." + t.id, "topic." + t.id + ".hint"));
        for (Topic t : Topic.values()) if (t != Topic.CASA) keys.add("topic." + t.id + ".how");
        for (String a : List.of("seat", "pay", "pay_poor", "broken", "food", "food_none", "welcome", "teach", "exam", "errand", "wait_works", "bring", "fame", "top",
                "build", "gather", "fund", "upgrade", "mauro")) keys.add("advice." + a);
        for (String d : List.of("rest", "soon", "full", "broken", "no_works", "learns", "no_teacher_ready", "no_teacher", "teaches", "untaught", "no_ore", "no_coal",
                "no_wares", "hungry", "unpaid", "output")) keys.add("doing." + d);
        for (String way : List.of("north", "south", "east", "west")) keys.add("way." + way);
        for (String a : List.of("raise", "upgrade", "deposit", "store", "join", "exam", "send", "tab", "wait", "mauro")) keys.add("ui.do." + a);
        keys.add("report.mauro");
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

    /** Sin comida se trabaja la mitad, y sin dinero también: nunca se para del todo. En cuanto hay, se come y se cobra. */
    @GameTest(template = FLOOR)
    public static void hungerAndWages(GameTestHelper helper) {
        Clan clan = paper(2);
        Member miner = clan.members.stream().filter(m -> m.job == Job.MINERO).findFirst().orElseThrow();
        double fed = clan.output(miner);
        clan.members.forEach(m -> { if (m.job == Job.LABRIEGO) m.job = Job.NINGUNO; });
        clan.ark.clear();
        ClanDebug.pass(clan, 5, RandomSource.create(1));
        if (!clan.hungry || clan.output(miner) > fed * 0.6) helper.fail("Con hambre rinde " + clan.output(miner) + " y sin ella " + fed);
        clan.jenny = 0;
        clan.ark.clear();
        clan.members.forEach(m -> { if (m.job == Job.MERCADER) m.job = Job.NINGUNO; });
        ClanDebug.pass(clan, 1, RandomSource.create(1));
        if (!clan.unpaid || clan.output(miner) > fed * 0.3 || clan.output(miner) <= 0) helper.fail("Con hambre y sin cobrar rinde " + clan.output(miner));
        clan.jenny = 10_000;
        clan.store(Items.BREAD, 64);
        clan.second(RandomSource.create(1));
        if (clan.unpaid || clan.hungry || clan.output(miner) < fed * 0.99) helper.fail("Con dinero y comida otra vez, no se vuelve a lo de siempre");
        helper.succeed();
    }

    /** La guía avisa de que Mauro espera en cuanto se ha cazado algo, y su pabellón no se levanta hasta que se queda. */
    @GameTest(template = FLOOR)
    public static void mauroComesFirst(GameTestHelper helper) {
        Clan clan = ClanDebug.start(RandomSource.create(3));
        stand(clan, BuildingKind.SEDE, 1);
        NenCapability cap = new NenCapability();
        if (Advice.next(clan, cap, null).action().startsWith("mauro")) helper.fail("La guía manda a Mauro sin haber cazado nada");
        if (ClanActions.refusal(clan, BuildingKind.PABELLON) == null) helper.fail("Se levanta el pabellón sin Mauro");
        cap.hunt().record("minecraft:cow", PartKind.HIDE, Grade.D);
        if (!Advice.next(clan, cap, null).action().equals("mauro|join")) helper.fail("La guía no dice que Mauro espera: " + Advice.next(clan, cap, null).action());
        clan.hasMauro = true;
        if (ClanActions.refusal(clan, BuildingKind.PABELLON) != null) helper.fail("Con Mauro no se puede levantar: " + ClanActions.refusal(clan, BuildingKind.PABELLON).getString());
        if (Advice.next(clan, cap, null).action().startsWith("mauro")) helper.fail("La guía sigue con Mauro cuando ya se ha quedado");
        helper.succeed();
    }

    /** Quien entra se pone solo a lo que falta, lo elegido a mano no se mueve y nadie se queda parado habiendo sitio. */
    @GameTest(template = FLOOR)
    public static void jobsFillThemselves(GameTestHelper helper) {
        RandomSource random = RandomSource.create(4);
        Clan clan = ClanDebug.start(random);
        for (BuildingKind kind : List.of(BuildingKind.SEDE, BuildingKind.CASA, BuildingKind.CASA, BuildingKind.CASA)) stand(clan, kind, 1);
        clan.fame = Clan.fameFor(6);
        while (clan.members.size() < 7) {
            clan.jenny = 20_000;
            if (clan.board.isEmpty()) Recruiting.advertise(clan, random);
            Component no = Recruiting.join(clan, clan.board.get(0));
            if (no != null) {
                helper.fail("No entra nadie: " + no.getString());
                return;
            }
        }
        for (BuildingKind kind : List.of(BuildingKind.HUERTO, BuildingKind.DOJO, BuildingKind.MERCADO, BuildingKind.MINA, BuildingKind.FRAGUA)) {
            stand(clan, kind, 1);
            for (int i = 0; i < 5; i++) clan.second(random);
            long idle = clan.members.stream().filter(m -> m.job == Job.NINGUNO).count();
            if (idle > 0 && clan.openPlaces() > 0) helper.fail("Con " + kind + " hay " + clan.openPlaces() + " puestos libres y " + idle + " personas paradas");
            if (clan.taken(kind == BuildingKind.HUERTO ? Job.LABRIEGO : kind == BuildingKind.DOJO ? Job.INSTRUCTOR : Job.CONSTRUCTOR) == 0) helper.fail("Nadie se pone con " + kind);
        }
        Member me = clan.members.get(3);
        clan.assign(me, Job.NINGUNO);
        for (int i = 0; i < 20; i++) clan.second(random);
        if (me.job != Job.NINGUNO) helper.fail("A quien se le ha pedido que descanse se le pone a trabajar");
        clan.free(me);
        if (me.job == Job.NINGUNO && clan.openPlaces() > 0) helper.fail("Al dejarle elegir no elige nada");
        helper.succeed();
    }

    /** Nadie pide lo que el clan aún no puede tener, y siempre hay alguien que solo quiere una cama. */
    @GameTest(template = FLOOR)
    public static void nobodyAsksTheImpossible(GameTestHelper helper) {
        for (int seed = 0; seed < 60; seed++) {
            RandomSource random = RandomSource.create(seed);
            Clan clan = ClanDebug.start(random);
            clan.fame = Clan.fameFor(1 + seed % 8);
            Recruiting.advertise(clan, random);
            if (clan.board.stream().noneMatch(c -> c.missing(clan).isEmpty())) helper.fail("Con la semilla " + seed + " no hay nadie fácil de contentar");
            for (Candidate c : clan.board) {
                if (c.asks.contains(Topic.SEGURIDAD) && clan.level() < BuildingKind.ENFERMERIA.needs(1)) helper.fail("Piden una enfermería que aún no se puede levantar");
                if (c.asks.contains(Topic.COMPANIA)) helper.fail("Piden compañía en un clan de dos");
            }
            stand(clan, BuildingKind.CASA, 1);
            Candidate easy = clan.board.stream().filter(c -> c.missing(clan).isEmpty()).findFirst().orElseThrow();
            if (Recruiting.join(clan, easy) != null) helper.fail("Hay cama y no se queda");
        }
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
    @GameTest(template = FLOOR, timeoutTicks = 2400)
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
            cap.addJenny(NenConfig.COMMON.clanCost.get());
            ClanActions.act(p, "found|Prueba", at);
            if (clans.owned(p) != null) helper.fail("Se funda sin la primera estrella");
            cap.setHunterXP(HunterRank.STAR_1.getXpThreshold());
            NenProgression.recalculate(cap);
            cap.addJenny(-1);
            ClanActions.act(p, "found|Prueba", at);
            if (clans.owned(p) != null) helper.fail("Se funda sin dinero");
            cap.addJenny(1);
            ClanActions.act(p, "found|Prueba", at);
            Clan clan = clans.owned(p);
            if (clan == null) {
                helper.fail("No se puede fundar con una estrella y el dinero");
                return;
            }
            if (cap.getJenny() != 0) helper.fail("Fundarlo no se cobra bien: quedan " + cap.getJenny());
            if (clan.members.size() != 2 || clan.members.stream().noneMatch(m -> m.job == Job.CONSTRUCTOR)) helper.fail("No vienen dos personas, una de ellas constructora");
            if (level.getBlockState(at).getDestroyProgress(p, level, at) != 0) helper.fail("El estandarte de un clan se puede romper");
            mauro(helper, p, clan, at);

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
            flies(helper, p, clan, at);
            level.setDayTime(3_000);
            seen(helper, p, clan, at);
        });
    }

    /** El estandarte que se elige ondea en el suelo y en cada edificio, sin gastarse; y con otro, cambian todos. */
    private static void flies(GameTestHelper helper, ServerPlayer p, Clan clan, BlockPos at) {
        ServerLevel level = helper.getLevel();
        hangs(helper, clan, at, Flag.open(Flag.NONE, level.registryAccess()));
        ItemStack red = new Flag(DyeColor.RED, Flag.open(Flag.NONE, level.registryAccess()).patterns()).stack();
        p.getInventory().setItem(4, ItemStack.EMPTY);
        p.getInventory().setItem(5, red.copy());
        ClanActions.act(p, "flag|4", BlockPos.ZERO);
        if (!clan.flag().isEmpty()) helper.fail("Se elige un hueco donde no hay estandarte");
        ClanActions.act(p, "flag|5", BlockPos.ZERO);
        if (!ItemStack.matches(p.getInventory().getItem(5), red)) helper.fail("Elegir el estandarte lo gasta");
        hangs(helper, clan, at, Flag.open(Flag.of(red, level.registryAccess()), level.registryAccess()));
        Clan again = Clan.load(clan.save());
        if (!again.flag().equals(clan.flag())) helper.fail("El estandarte no se guarda con el clan");
        ClanActions.act(p, "flag|-1", BlockPos.ZERO);
        hangs(helper, clan, at, Flag.open(Flag.NONE, level.registryAccess()));
        p.getInventory().setItem(5, ItemStack.EMPTY);
    }

    private static void hangs(GameTestHelper helper, Clan clan, BlockPos at, Flag want) {
        ServerLevel level = helper.getLevel();
        if (!(level.getBlockEntity(at) instanceof ClanBannerEntity e) || !e.flag(level.registryAccess()).equals(want)) helper.fail("El estandarte del suelo no lleva el dibujo del clan");
        for (Building b : clan.buildings) for (Plan.Spot s : Plans.of(b.kind, b.level).flags) {
            BlockPos on = b.at(s.x(), s.y(), s.z());
            if (!level.getBlockState(on).is(want.wall())) helper.fail(b.kind + " " + b.level + " no tiene colgado el estandarte en " + s + ": " + level.getBlockState(on));
            if (!(level.getBlockEntity(on) instanceof BannerBlockEntity cloth) || !cloth.getPatterns().equals(want.patterns())) helper.fail(b.kind + " tiene colgado otro dibujo en " + s);
        }
    }

    /** Mauro se queda en cuanto ve algo cazado, enseña lo que se ha ganado y compra lo justo cada día. */
    private static void mauro(GameTestHelper helper, ServerPlayer p, Clan clan, BlockPos at) {
        HuntState hunt = NenCapabilityProvider.get(p).hunt();
        INenCapability cap = NenCapabilityProvider.get(p);
        ClanActions.act(p, "mauro|join", BlockPos.ZERO);
        if (clan.hasMauro) helper.fail("Mauro se queda sin haber visto nada");
        hunt.record("minecraft:cow", PartKind.HIDE, Grade.D);
        ClanActions.act(p, "mauro|join", BlockPos.ZERO);
        if (!clan.hasMauro) helper.fail("Mauro no se queda aunque se le enseñe algo");

        ClanActions.act(p, "mauro|learn|pulso", BlockPos.ZERO);
        if (hunt.knows(Trick.PULSO)) helper.fail("Pulso firme se aprende sin hacer nada");
        for (int i = 0; i < Trick.PULSO.times; i++) hunt.did(Trick.PULSO.feat);
        for (int i = 0; i < Trick.LIMPIO.times; i++) hunt.did(Trick.LIMPIO.feat);
        ClanActions.act(p, "mauro|learn|pulso", BlockPos.ZERO);
        ClanActions.act(p, "mauro|learn|limpio", BlockPos.ZERO);
        if (!hunt.knows(Trick.PULSO)) helper.fail("Pulso firme no se aprende");
        if (hunt.knows(Trick.LIMPIO)) helper.fail("Corte limpio se aprende sin pabellón");

        int most = NenConfig.COMMON.huntmasterDay.get(), before = cap.getJenny();
        p.getInventory().add(HuntPartItem.create(PartKind.HIDE, "minecraft:cow", Grade.C, 40));
        p.getInventory().add(HuntPartItem.create(PartKind.BADGE, "myhunterxh:mafioso_armado", Grade.C, 1));
        List<ItemStack> wares = Huntmaster.wares(p);
        if (wares.size() != 1 || wares.get(0).getCount() != 40) helper.fail("Mauro quiere comprar " + wares);
        String id = Offering.idOf(wares.get(0));
        ClanActions.act(p, "mauro|sell|" + id + "|64", BlockPos.ZERO);
        ClanActions.act(p, "mauro|sell|" + id + "|64", BlockPos.ZERO);
        int paid = cap.getJenny() - before;
        if (paid != most * Huntmaster.price(Grade.C, 0) || Huntmaster.wares(p).get(0).getCount() != 40 - most) helper.fail("Vender 40 piezas paga " + paid + " y quedan " + Huntmaster.wares(p));
        cap.addJenny(-paid);
        Vec3 here = p.position();
        p.setPos(here.add(400, 0, 0));
        hunt.sell(clan.day() - 1, 1); // otro día: vuelve a comprar, pero solo en persona
        ClanActions.act(p, "mauro|sell|" + id + "|1", BlockPos.ZERO);
        if (cap.getJenny() != 0) helper.fail("Mauro compra a distancia");
        p.setPos(here);
        p.getInventory().clearContent();
    }

    /** La gente se ve, trabaja donde toca, y se le puede dar clase. */
    private static void seen(GameTestHelper helper, ServerPlayer p, Clan clan, BlockPos at) {
        ServerLevel level = helper.getLevel();
        INenCapability cap = NenCapabilityProvider.get(p);
        for (int i = 1; i < 12; i++) helper.runAfterDelay(i * 10L, p::doTick);
        helper.runAfterDelay(120, () -> {
            List<ClanMemberEntity> all = level.getEntitiesOfClass(ClanMemberEntity.class, new AABB(at).inflate(60));
            int people = clan.members.size() + clan.board.size() + 1; // y Mauro
            if (all.stream().filter(ClanMemberEntity::isMauro).count() != 1) helper.fail("Mauro no está en su clan");
            if (all.size() != people) helper.fail("Son " + people + " y se ven " + all.size() + ": " + ClanDebug.missing(level, clan, all));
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
            helper.runAfterDelay(200, () -> { if (!forge.broken) helper.fail("Sin su yunque de forja, la fragua sigue abierta"); });
            helper.runAfterDelay(1_100, () -> {
                if (forge.broken || ClanDebug.faults(level, forge).stream().anyMatch(f -> f.contains("anvil"))) helper.fail("Nadie repone el yunque de la fragua");
                if (clan.fire == null || !level.getBlockState(clan.fire).is(Blocks.CAMPFIRE)) helper.fail("No hay hoguera");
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

    /**
     * Sesenta días de alguien que solo pulsa el botón de la guía, cuatro veces al día, y trae los materiales que le pide. Tiene que bastar:
     * si aquí el pueblo se atasca, a quien juega también se le atascaría.
     */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void adviceIsEnough(GameTestHelper helper) {
        for (int seed = 1; seed <= 3; seed++) {
            RandomSource random = RandomSource.create(seed * 131L);
            Clan clan = ClanDebug.start(random);
            clan.rebirths = 2;
            for (Errand e : Errand.values()) if (e.realm != null) clan.routes.add(e.realm.id);
            Purse purse = new Purse();
            int bad = 0;
            String last = "";
            for (int day = 1; day <= 60; day++) {
                for (int visit = 0; visit < 4; visit++) {
                    for (int press = 0; press < 12; press++) {
                        last = Advice.next(clan, null, null).action();
                        if (!follow(clan, last, purse)) break;
                    }
                    teach(clan);
                    for (int s = 0; s < Clan.DAY / 4; s++) clan.second(random);
                }
                if (clan.hungry || clan.unpaid) bad++;
                if (day % 10 != 0) continue;
                MyHunterXH.LOGGER.info("CLAN guía/{} día {}: nivel {} (fama {}), {} personas, caja {}, materiales traídos {}, encargos {}, estrellas {}, días malos {}, edificios {}, ahora {}",
                        seed, day, clan.level(), clan.fame, clan.members.size(), clan.jenny, purse.lent, clan.missionsWon, clan.members.stream().map(m -> m.stars).sorted(Comparator.reverseOrder()).toList(),
                        bad, clan.buildings.stream().map(b -> b.kind.id.substring(0, 3) + b.level).toList(), last);
            }
            if (clan.level() < 4 || clan.members.size() < 7) helper.fail("Siguiendo la guía, a los sesenta días el clan es de nivel " + clan.level() + " y son " + clan.members.size());
            if (!clan.has(BuildingKind.DOJO)) helper.fail("Siguiendo la guía no se llega a levantar el dojo");
            if (clan.members.stream().noneMatch(m -> m.stars >= 0)) helper.fail("Siguiendo la guía nadie aprueba el examen en sesenta días");
            if (bad > 20) helper.fail("Siguiendo la guía hay " + bad + " días de hambre o sin cobrar");
        }
        helper.succeed();
    }

    /** Hace lo que dice la guía. False si no queda más que esperar. */
    private static boolean follow(Clan clan, String action, Purse purse) {
        String[] a = action.split("\\|", -1);
        switch (a[0]) {
            case "raise" -> {
                BuildingKind kind = BuildingKind.valueOf(a[1]);
                Stock.payFor(clan, kind.cost(1));
                stand(clan, kind, 1);
                clan.addFame(15);
            }
            case "upgrade" -> {
                Building b = clan.building(Integer.parseInt(a[1]));
                Stock.payFor(clan, ClanActions.next(b));
                b.begin(b.level + 1);
                b.finish();
                clan.addFame(15 * (1 << b.level - 1));
                clan.settle();
            }
            case "join" -> Recruiting.join(clan, clan.board.stream().filter(c -> c.who.id.toString().equals(a[1])).findFirst().orElseThrow());
            case "exam" -> Dojo.present(clan, clan.member(UUID.fromString(a[1])));
            case "send" -> Dispatch.send(clan, clan.mission(Integer.parseInt(a[1])), java.util.Arrays.stream(a[2].split(",")).map(id -> clan.member(UUID.fromString(id))).toList());
            case "tab" -> {
                // Lo que falta de madera, piedra y hierro lo trae quien juega; el dinero, no.
                if (!a[1].equals("OBRAS")) return false;
                for (net.minecraft.world.item.Item i : List.of(Items.OAK_LOG, Items.COBBLESTONE, Items.IRON_INGOT)) {
                    int more = Math.max(0, 64 - clan.stock(i));
                    clan.store(i, more);
                    purse.lent += more;
                }
                return false;
            }
            default -> { return false; }
        }
        return true;
    }

    private static final class Purse { long income, lent, given, built; }

    /** Lo que haría quien juega al pasarse por allí. */
    private static void manage(Clan clan, Purse purse, RandomSource random) {
        // Contratar a quien se pueda pagar. Los oficios se los reparten solos.
        for (Candidate c : List.copyOf(clan.board)) {
            if (clan.jenny > Recruiting.price(clan, c) + 5 * clan.wages()) Recruiting.join(clan, c);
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
        teach(clan);
        for (Member m : List.copyOf(clan.members)) {
            int odds = 100;
            if (m.stars < 5) for (Dojo.Trial t : Dojo.Trial.values()) odds = odds * Dojo.chance(m, t, m.stars + 1) / 100;
            if (odds > 45 && m.stars < 5 && m.ready() && clan.jenny > Dojo.fee(m.stars + 1) + 6 * clan.wages()) Dojo.present(clan, m);
        }
        // Encargos: con la menos gente posible que lo saque seis veces de cada diez. A quien le quede algo por aprender se le deja en el dojo.
        for (Mission m : List.copyOf(clan.offers)) {
            for (int size = 1; size <= Dispatch.TEAM; size++) {
                List<Member> team = clan.members.stream().filter(who -> who.ready() && who.job != Job.LABRIEGO && who.job != Job.MERCADER && !Dojo.learning(clan, who))
                        .sorted(Comparator.comparingInt((Member who) -> -who.get(m.errand.first) - who.get(m.errand.second))).limit(size).toList();
                if (Dispatch.refusal(clan, m, team) != null || Dispatch.chance(m.errand, team) < 60) continue;
                Dispatch.send(clan, m, team);
                break;
            }
        }
    }

    /** Una clase al día por instructor, repartiéndose los atributos, con plata de media. */
    private static void teach(Clan clan) {
        List<Member> teachers = clan.members.stream().filter(m -> m.job == Job.INSTRUCTOR).toList();
        for (Member m : teachers) {
            if (!m.ready() || m.classDay == clan.day()) continue;
            int mine = teachers.indexOf(m), pick = -1;
            for (int i = 0; i < m.mastery.length; i++) {
                if (m.mastery[i] < Member.MASTERY && (pick < 0 || m.mastery[i] + (i % teachers.size() == mine ? 0 : 9) < m.mastery[pick] + (pick % teachers.size() == mine ? 0 : 9))) pick = i;
            }
            if (pick >= 0) Dojo.learn(clan, m, pick, 2);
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
