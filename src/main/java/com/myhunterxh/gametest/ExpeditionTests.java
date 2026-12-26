package com.myhunterxh.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ContinentBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.expedition.BreathSaplingBlock;
import com.myhunterxh.expedition.BreathSeed;
import com.myhunterxh.expedition.Districts;
import com.myhunterxh.expedition.Expedition;
import com.myhunterxh.expedition.ExpeditionAccess;
import com.myhunterxh.expedition.ExpeditionState;
import com.myhunterxh.expedition.HangingFruitBlock;
import com.myhunterxh.island.IslandFolk;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.Rebirth;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.GyoHandler;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.underworld.Lap;
import com.myhunterxh.story.underworld.UnderworldChapter;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Pruebas del tercer acto que no necesitan el Continente. Jugarlo entero lo hace {@link ExpeditionCheck}. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExpeditionTests {

    private static final String FLOOR = "test_floor";

    private ExpeditionTests() {}

    /** Lo del Continente pasa entero por el guardado, por la muerte y por renacer; la semilla solo se busca hasta encontrarla. */
    @GameTest(template = FLOOR)
    public static void expeditionSurvivesEverything(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        NenCapability cap = new NenCapability();
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.EMITTER);
        cap.innate().setRebirths(1);
        cap.expedition().beginLap(1);
        if (Lap.of(cap) != Lap.AGAIN) helper.fail("Con un renacer se busca la semilla");
        NenCapability second = new NenCapability();
        second.deserializeNBT(registries, Rebirth.reborn(cap.serializeNBT(registries), "", 0.5, registries));
        if (!second.expedition().isSeedArc() || Lap.of(second) != Lap.SEED) helper.fail("Tras el segundo renacer las mafias no buscan la semilla");
        if (UnderworldChapter.of(second) != UnderworldChapter.ENCARGO) helper.fail("Las mafias empiezan en " + UnderworldChapter.of(second));

        ExpeditionState s = second.expedition();
        s.setSeedFound(true);
        s.setLungs(true);
        s.setOpen(true);
        Districts.seals(Realm.UMBRAL).forEach(s::light);
        s.light(ContinentSite.CAMP);
        s.addBreath(Realm.TIERRA_ROJA);
        s.explore(0, 4000, 3);
        s.see(ExpeditionState.SEEN_THREAT);
        NenCapability loaded = new NenCapability(), copied = new NenCapability(), third = new NenCapability();
        loaded.deserializeNBT(registries, second.serializeNBT(registries));
        copied.copyFrom(second);
        third.deserializeNBT(registries, Rebirth.reborn(second.serializeNBT(registries), "", 0.5, registries));
        for (NenCapability each : List.of(loaded, copied, third)) {
            String how = each == loaded ? "guardar" : each == copied ? "morir" : "renacer";
            ExpeditionState t = each.expedition();
            if (!t.hasLungs() || !t.isOpen() || !t.isSeedFound() || t.breaths() != 1 || !t.hasBreath(Realm.TIERRA_ROJA)
                    || Districts.sealsLit(t, Realm.UMBRAL) != Districts.SEALS || t.lastBeacon() != ContinentSite.CAMP
                    || t.explored() != s.explored() || !t.hasSeen(ExpeditionState.SEEN_THREAT)) helper.fail("Al " + how + " se pierde algo del Continente: " + t.save());
        }
        if (third.expedition().isSeedArc() || Lap.of(third) != Lap.AGAIN) helper.fail("La semilla se busca dos veces");
        helper.succeed();
    }

    /** Un distrito detrás de otro, y las cartas solo donde ya se ha liberado. */
    @GameTest(template = FLOOR)
    public static void districtsOpenInOrder(GameTestHelper helper) {
        ExpeditionState s = new ExpeditionState();
        for (Realm r : Realm.values()) if (Districts.isReached(s, r)) helper.fail(r + " abierto con las Puertas cerradas");
        s.setOpen(true);
        Realm[] inner = Realm.inner();
        for (int i = 0; i < inner.length; i++) {
            Realm now = inner[i];
            if (Districts.current(s) != now || !Districts.isReached(s, now)) helper.fail("Toca " + Districts.current(s) + " en vez de " + now);
            for (int k = i + 1; k < inner.length; k++) if (Districts.isReached(s, inner[k])) helper.fail("Se salta hasta " + inner[k]);
            if (Districts.answer(now) == null || Districts.beacon(now) == null || Districts.seals(now).size() != Districts.SEALS) helper.fail(now + ": falta su técnica, su faro o un sello");
            if (Districts.allowsCards(s, now) || Districts.isLairOpen(s, now)) helper.fail(now + ": cartas o guarida antes de tiempo");
            Districts.seals(now).forEach(s::light);
            if (now.calamity.isEmpty()) continue;
            if (!Districts.isLairOpen(s, now) || Districts.isFree(s, now)) helper.fail(now + ": los sellos no abren la guarida, o la liberan solos");
            s.addBreath(now);
            if (!Districts.allowsCards(s, now)) helper.fail(now + ": liberado y sin cartas");
        }
        if (Districts.current(s) != null || s.breaths() != Districts.BREATHS) helper.fail("Al acabar quedan distritos o faltan Alientos: " + s.breaths());
        for (Realm r : Realm.outer()) if (Districts.isReached(s, r)) helper.fail(r + " se abre sin haber llamado a su puerta");
        if (!Districts.allowsCards(s, Realm.MAR)) helper.fail("En el mar de la isla no valen las cartas");
        // Cada uno aprieta más que el anterior.
        NenConfig c = NenConfig.COMMON;
        for (int i = 1; i < inner.length; i++) {
            if (c.pressureSeconds[i].getDefault() >= c.pressureSeconds[i - 1].getDefault() || c.sealSeconds[i].getDefault() <= c.sealSeconds[i - 1].getDefault()) helper.fail(inner[i] + " no es más difícil que " + inner[i - 1]);
        }
        for (int i = inner.length; i < c.pressureSeconds.length; i++) {
            if (c.pressureSeconds[i].getDefault() >= c.pressureSeconds[i - 1].getDefault()) helper.fail("La presión del distrito " + (i + 1) + " no aprieta más que la anterior");
        }
        for (int i = 1; i < Districts.BREATHS; i++) {
            if (c.trialSeconds[i].getDefault() <= c.trialSeconds[i - 1].getDefault() || c.trialDamage[i].getDefault() <= c.trialDamage[i - 1].getDefault()) helper.fail("La guarida " + (i + 1) + " no es más difícil que la anterior");
        }
        helper.succeed();
    }

    /** El sello del Gyo se enciende aunque el Gyo dure menos de lo que pide, también con la Percepción a cero, y sin mirar no. */
    @GameTest(template = FLOOR)
    public static void aSealWaitsForTheGyo(GameTestHelper helper) {
        NenConfig c = NenConfig.COMMON;
        int need = c.sealSeconds[Realm.SELVA.order() - 1].get() * 20, spent = 0;
        NenCapability cap = new NenCapability();
        float charge = 0;
        for (; charge < 1 && spent < need * 5; spent++) {
            if (cap.getGyoActiveTicks() <= 0 && cap.getGyoCooldownTicks() <= 0) cap.setGyoActiveTicks(c.gyoDurationTicks.get());
            charge = Expedition.charge(charge, 1.0F / need, Districts.Answer.GYO, cap);
            GyoHandler.tick(cap);
        }
        if (charge < 1) helper.fail("El sello de la Selva Muda no se enciende nunca con el Gyo: se queda en " + charge);
        if (spent > need * 3) helper.fail("El sello de la Selva Muda tarda " + spent / 20 + " s y pide " + need / 20);
        cap.setGyoActiveTicks(0);
        cap.setGyoCooldownTicks(0);
        if (Expedition.charge(0.5F, 0.1F, Districts.Answer.GYO, cap) >= 0.5F) helper.fail("El sello no baja aunque se pueda encender el Gyo");
        if (Expedition.charge(0.5F, 0.1F, Districts.Answer.TEN, cap) >= 0.5F) helper.fail("El sello no baja sin su técnica");
        helper.succeed();
    }

    /** El cuarto acto: de puerta en puerta, con los recuerdos en vez de los sellos, y todo se guarda. */
    @GameTest(template = FLOOR)
    public static void theWallOpensInOrder(GameTestHelper helper) {
        NenCapability cap = new NenCapability();
        ExpeditionState s = cap.expedition();
        cap.innate().setRebirths(Districts.ACT_THREE);
        Districts.reachDoor(s, Realm.FRAGUAS);
        if (s.breaths() != Districts.BREATHS || Districts.canCall(cap, Realm.FRAGUAS)) helper.fail("En el tercer acto contestan en la muralla");
        cap.innate().setRebirths(Districts.ACT_FOUR);
        Realm[] outer = Realm.outer();
        for (int i = 0; i < outer.length; i++) {
            Realm now = outer[i];
            if (Districts.now(cap) != now) helper.fail("Toca " + Districts.now(cap) + " en vez de " + now);
            for (Realm r : outer) if (Districts.canCall(cap, r) != (r == now)) helper.fail("En " + now + ", la puerta de " + r + " no hace lo que debe");
            if (Districts.behind(Districts.door(now)) != now || Districts.answer(now) == null || Districts.beacon(now) == null) helper.fail(now + ": falta su puerta, su presión o su hoguera");
            s.openDoor(now);
            if (!Districts.isReached(s, now) || Districts.canCall(cap, now)) helper.fail(now + ": la puerta no se queda abierta");
            var memories = Districts.seals(now);
            if (memories.size() != ContinentSite.MEMORIES) helper.fail(now + " tiene " + memories.size() + " recuerdos");
            for (int k = 0; k < memories.size(); k++) {
                s.light(memories.get(k));
                if (Districts.isLairOpen(s, now) != (k + 1 >= Districts.MEMORIES)) helper.fail(now + ": con " + (k + 1) + " recuerdos la guarida no está como debe");
                if (memories.get(k).distance(memories.get(k).zoneX(), memories.get(k).zoneZ()) < 8) helper.fail(memories.get(k).id + ": la zona del mapa cae encima");
            }
            s.addBreath(now);
        }
        if (Districts.now(cap) != null || s.breaths() != Districts.BREATHS || s.outerBreaths() != outer.length) helper.fail("Al acabar hay " + s.breaths() + " y " + s.outerBreaths() + " Alientos");
        s.setTally(com.myhunterxh.expedition.Tally.REST);
        ExpeditionState copy = new ExpeditionState();
        copy.load(s.save());
        if (copy.tally() != s.tally() || copy.outerBreaths() != outer.length || !copy.hasDoor(Realm.TIERRA_VIVA)) helper.fail("Al guardar se pierde algo del cuarto acto: " + copy.save());
        if (com.myhunterxh.expedition.ActFour.host(cap).equals("Iven")) helper.fail("Se le llama por su nombre antes de decírselo");
        cap.innate().setRebirths(Districts.ACT_FOUR + 1);
        if (!com.myhunterxh.expedition.ActFour.host(cap).equals("Iven")) helper.fail("Nadie se acuerda de cómo se llamaba");
        helper.succeed();
    }

    /** Por dónde se puede navegar según lo que se lleve hecho. */
    @GameTest(template = FLOOR)
    public static void theSeaHasRules(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        INenCapability cap = NenCapabilityProvider.get(p);
        ContinentSite gate = ContinentSite.GATE;
        double sea = gate.z - 1200, camp = ContinentSite.CAMP.z;
        cap.innate().setRebirths(1);
        if (ExpeditionAccess.refusal(p, gate.x, sea) == null) helper.fail("Se sale al mar antes del tercer acto");
        cap.innate().setRebirths(Districts.ACT_THREE);
        if (ExpeditionAccess.refusal(p, gate.x, sea) != null) helper.fail("En el tercer acto no se puede navegar");
        if (ExpeditionAccess.refusal(p, ContinentSite.CAMP.x, camp) == null) helper.fail("Se entra sin las Puertas");
        cap.expedition().setOpen(true);
        if (ExpeditionAccess.refusal(p, ContinentSite.CAMP.x, camp) != null) helper.fail("Con las Puertas abiertas no se entra en el Umbral");
        ContinentSite brion = ContinentSite.of(Realm.TIERRA_ROJA, ContinentSite.Kind.LAIR);
        if (ExpeditionAccess.refusal(p, brion.x, brion.z) == null) helper.fail("Se entra en Tierra Roja sin liberar el Umbral");
        Districts.reach(cap.expedition(), Realm.TIERRA_ROJA);
        if (ExpeditionAccess.refusal(p, brion.x, brion.z) != null) helper.fail("Liberar el Umbral no abre Tierra Roja");
        if (ExpeditionAccess.refusal(p, 0, ContinentShape.LIMIT + 50) == null) helper.fail("El mundo no se acaba");
        // El mapa pide cosas por la red: nada de lo que mande puede saltarse las reglas.
        Vec3 before = p.position();
        for (String bad : List.of("travel:" + brion.id, "travel:campamento", "travel:puerto", "guide:nada", "read:campamento", "travel", ":", "")) Expedition.act(p, bad);
        if (p.position().distanceTo(before) > 1) helper.fail("Se viaja sin estar en un faro");
        bye(helper, p);
    }

    /** Cinco riegos, un árbol con frutos, y el primero enseña a respirar. */
    @GameTest(template = FLOOR)
    public static void seedGrowsIntoTheTree(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setHunterXP(NenProgression.xpForLevel(40));
        NenProgression.recalculate(cap);
        BlockPos at = helper.absolutePos(new BlockPos(3, 60, 3)); // muy arriba: no cabe en la sala de la prueba
        level.setBlockAndUpdate(at.below(), Blocks.DIRT.defaultBlockState());
        BlockState sapling = ContinentBlocks.BREATH_SAPLING.get().defaultBlockState();
        level.setBlockAndUpdate(at, sapling);
        cap.setCurrentAura(0);
        if (BreathSeed.water(p, level, at, sapling)) helper.fail("Bebe de quien no tiene aura");
        for (int i = 0; i < BreathSaplingBlock.FEEDS; i++) {
            cap.setCurrentAura(cap.getMaxAura());
            BlockState now = level.getBlockState(at);
            if (!(now.getBlock() instanceof BreathSaplingBlock) || now.getValue(BreathSaplingBlock.FED) != i) helper.fail("En el riego " + i + " hay " + now);
            if (!BreathSeed.water(p, level, at, now)) helper.fail("No bebe en el riego " + i);
            if (cap.getCurrentAura() >= cap.getMaxAura()) helper.fail("Beber no cuesta aura");
            if (i == 0 && BreathSeed.water(p, level, at, level.getBlockState(at))) helper.fail("Se le puede regar sin esperar");
            cap.getHatsuCooldowns().clear();
        }
        int logs = 0, leaves = 0, ripe = 0;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-8, -1, -8), at.offset(8, 14, 8))) {
            BlockState s = level.getBlockState(pos);
            if (s.is(ContinentBlocks.BREATH_LOG.get())) logs++;
            else if (s.is(ContinentBlocks.BREATH_LEAVES.get())) leaves++;
            else if (s.is(ContinentBlocks.HANGING_FRUIT.get()) && s.getValue(HangingFruitBlock.RIPE)) {
                ripe++;
                if (!s.canSurvive(level, pos)) helper.fail("Un fruto cuelga de la nada en " + pos);
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE);
        }
        if (logs < 10 || leaves < 60 || ripe < 5) helper.fail("El árbol sale con " + logs + " troncos, " + leaves + " hojas y " + ripe + " frutos");
        BreathSeed.eat(p);
        if (!cap.expedition().hasLungs()) helper.fail("El fruto no enseña a respirar");
        cap.setCurrentAura(0);
        BreathSeed.eat(p);
        if (cap.getCurrentAura() <= 0 || BreathSeed.canEat(p)) helper.fail("El segundo fruto no devuelve aura, o se pueden comer sin parar");
        bye(helper, p);
    }

    /** Cada distrito pide lo suyo, y quien juró no usar Zetsu tiene otra salida. */
    @GameTest(template = FLOOR)
    public static void everyTechniqueAnswers(GameTestHelper helper) {
        NenCapability cap = new NenCapability();
        cap.setNenActivated(true);
        for (Districts.Answer a : Districts.Answer.values()) {
            if (!a.isTechnique()) continue; // eso no es una técnica: cuenta el rato que se lleva
            if (a.isHeld(cap)) helper.fail(a + " cuenta como puesta sin nada");
            if (a == Districts.Answer.GYO) cap.setGyoActiveTicks(20);
            else if (a == Districts.Answer.EN) cap.setEnActive(true);
            else cap.setActiveTechnique(NenTechnique.valueOf(a.name()));
            if (!a.isHeld(cap)) helper.fail(a + " puesta y no cuenta");
            cap.setGyoActiveTicks(0);
            cap.setEnActive(false);
            cap.setActiveTechnique(NenTechnique.NONE);
        }
        helper.succeed();
    }

    /** Lugares, distritos, Calamidades, páginas y objetos: con nombre en los dos idiomas y con su dibujo. */
    @GameTest(template = FLOOR)
    public static void expeditionTextsExist(GameTestHelper helper) throws Exception {
        List<String> keys = new ArrayList<>(), missing = new ArrayList<>();
        for (ContinentSite s : ContinentSite.all()) {
            keys.add("site.myhunterxh." + s.id);
            if (s.kind == ContinentSite.Kind.WONDER) keys.add("site.myhunterxh." + s.id + ".desc");
            if (s.kind == ContinentSite.Kind.MEMORY) keys.add("memory.myhunterxh." + s.id);
            if (Expedition.hasLog(s)) keys.add("log.myhunterxh." + s.id);
        }
        for (Realm r : Realm.values()) {
            keys.add(r.key());
            if (r.isDistrict()) keys.add(r.key() + ".desc");
            if (!r.calamity.isEmpty()) for (String end : List.of("", ".tag", ".desc")) keys.add("calamity.myhunterxh." + r.calamity + end);
        }
        for (Districts.Answer a : Districts.Answer.values()) keys.add(a.key());
        for (String item : List.of("breath_seed", "breath_fruit", "continent_map", "knotted_cord", "calamity_breath_tizne", "calamity_breath_numa", "calamity_breath_nana")) {
            keys.add("item.myhunterxh." + item);
            if (ExpeditionTests.class.getResource("/assets/" + MyHunterXH.MOD_ID + "/textures/item/" + item + ".png") == null) missing.add(item + ".png");
        }
        for (int i = 1; i <= IslandFolk.AGAIN + IslandFolk.SEA; i++) keys.add("island.myhunterxh.again" + i);
        for (BossDef boss : Bosses.ordered()) keys.add("boss.myhunterxh.remember." + boss.id());
        for (String block : ContinentBlocks.ALL.keySet()) keys.add("block.myhunterxh." + block);
        for (String lang : List.of("es_es", "en_us")) {
            try (var in = ExpeditionTests.class.getResourceAsStream("/assets/" + MyHunterXH.MOD_ID + "/lang/" + lang + ".json")) {
                JsonObject texts = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (String key : keys) if (!texts.has(key)) missing.add(lang + " " + key);
            }
        }
        if (!missing.isEmpty()) helper.fail("Faltan " + missing);
        helper.succeed();
    }

    /** El mapa y la semilla no se pierden: el Primero y el Corredor los vuelven a dar, pero nunca dos. */
    @GameTest(template = FLOOR)
    public static void seedIsGivenOnce(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        BreathSeed.give(p);
        BreathSeed.give(p);
        if (p.getInventory().countItem(ModItems.BREATH_SEED.get()) != 1) helper.fail("Da más de una semilla");
        BreathSeed.take(p);
        if (BreathSeed.carries(p)) helper.fail("La semilla no se puede quitar");
        bye(helper, p);
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        p.setPos(helper.absoluteVec(new Vec3(3.5, 2, 3.5)));
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.ENHANCER);
        return p;
    }

    private static void bye(GameTestHelper helper, ServerPlayer p) {
        StoryDialogue.clear(p);
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }
}
