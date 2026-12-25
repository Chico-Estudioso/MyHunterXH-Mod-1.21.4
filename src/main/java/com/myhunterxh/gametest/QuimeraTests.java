package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.items.Lore;
import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.mentor.Learning;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.EnHandler;
import com.myhunterxh.quimera.AlchemyRecipe;
import com.myhunterxh.quimera.AlchemyRecipes;
import com.myhunterxh.quimera.Essences;
import com.myhunterxh.quimera.Prep;
import com.myhunterxh.quimera.Preps;
import com.myhunterxh.shu.ShuCategory;
import com.myhunterxh.shu.ShuMastery;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Pruebas de la Ciencia Quimera: que lo que se vende sirva, y que haga lo que dice. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class QuimeraTests {

    private static final String FLOOR = "test_floor";

    private QuimeraTests() {}

    private static ServerPlayer player(GameTestHelper helper, NenType type) {
        helper.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        p.setPos(helper.absoluteVec(new Vec3(3.5, 2, 3.5)));
        p.setGameMode(GameType.SURVIVAL);
        p.setClientLoaded(true);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(type);
        cap.setHunterXP(NenProgression.xpForLevel(60));
        NenProgression.recalculate(cap);
        return p;
    }

    private static void leave(ServerPlayer p) { p.server.getPlayerList().remove(p); }

    /** Todo lo que sale de la Mesa existe y se hace con lo que se compra; nada se queda sin receta. */
    @GameTest(template = FLOOR)
    public static void whatIsSoldIsUseful(GameTestHelper helper) {
        for (AlchemyRecipe r : AlchemyRecipes.all()) {
            if (r.outputStack().isEmpty()) helper.fail(r.id() + " no da nada");
            for (AlchemyRecipe.Ingredient i : r.ingredients()) if (i.display() == net.minecraft.world.item.Items.AIR) helper.fail(r.id() + " pide un objeto que no existe");
        }
        for (Prep prep : Prep.values()) {
            AlchemyRecipe r = AlchemyRecipes.byId(prep.id);
            if (r == null || !r.outputStack().is(prep.item())) helper.fail(prep + " no sale de la Mesa");
        }
        List<Item> basics = List.of(ModItems.BASE_RICE.get(), ModItems.AURA_WHEAT.get(), ModItems.JASMINE_CRYSTAL.get(), ModItems.SILVER_DISC.get(), ModItems.QUETELIN_CUBE.get());
        for (Item basic : basics) {
            boolean used = AlchemyRecipes.all().stream().anyMatch(r -> r.ingredients().stream().anyMatch(i -> i.match().test(new ItemStack(basic))));
            if (!used) helper.fail(basic + " se vende y no sirve para nada");
        }
        for (NenType t : NenType.hexagon()) {
            for (MentorRank rank : MentorRank.values()) if (Essences.statue(t, rank) == net.minecraft.world.item.Items.AIR) helper.fail("No hay estatua de " + t + " " + rank);
        }
        helper.succeed();
    }

    /** Cada preparado cambia lo suyo, solo mientras dura, y nunca hay dos a la vez. */
    @GameTest(template = FLOOR)
    public static void preparationsDoTheirThing(GameTestHelper helper) {
        ServerPlayer p = player(helper, NenType.ENHANCER);
        INenCapability cap = NenCapabilityProvider.get(p);
        double en = EnHandler.perceptionRadius(cap);

        Preps.take(p, Prep.LENTE);
        double far = EnHandler.perceptionRadius(cap);
        if (Math.abs(far / en - 1 - NenConfig.COMMON.prepEn.get()) > 0.01) helper.fail("La lente lleva el En de " + en + " a " + far);

        Preps.take(p, Prep.GOMINOLA);
        if (EnHandler.perceptionRadius(cap) != en || Preps.active(cap) != Prep.GOMINOLA) helper.fail("Se llevan dos preparados a la vez");
        int before = cap.getShuMastery(ShuCategory.PICKAXE.key());
        ShuMastery.record(p, ShuCategory.PICKAXE);
        if (cap.getShuMastery(ShuCategory.PICKAXE.key()) - before != NenConfig.COMMON.prepShu.get()) helper.fail("La gominola no dobla la maestría de Shu");

        p.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400));
        Preps.take(p, Prep.TE);
        if (p.hasEffect(MobEffects.POISON) || !p.hasEffect(MobEffects.MOVEMENT_SPEED)) helper.fail("El té no distingue lo malo de lo bueno");

        Preps.take(p, Prep.PAN);
        if (Preps.effort(cap, 100) <= 100) helper.fail("El Pan de Aura no hace entrenar más");
        cap.setHatsuCooldown(Prep.PAN.key(), 0);
        if (Preps.active(cap) != null || Preps.effort(cap, 100) != 100) helper.fail("El Pan de Aura sigue después de acabarse");
        leave(p);
        helper.succeed();
    }

    /** La bola de arroz quita el hambre: lo que se gasta corriendo no llega a contar. */
    @GameTest(template = FLOOR)
    public static void riceKeepsHungerAway(GameTestHelper helper) {
        ServerPlayer p = player(helper, NenType.ENHANCER);
        if (afterRunning(p) >= 15) helper.fail("Correr no da hambre ni sin la bola de arroz: la prueba no prueba nada");
        Preps.take(p, Prep.ARROZ);
        if (afterRunning(p) < 15) helper.fail("Con la bola de arroz se pasa hambre");
        leave(p);
        helper.succeed();
    }

    /** El hambre que queda tras veinte segundos corriendo, partiendo de 15. */
    private static int afterRunning(ServerPlayer p) {
        p.getFoodData().setFoodLevel(15);
        p.getFoodData().setSaturation(0);
        for (int second = 0; second < 20; second++) {
            p.getFoodData().addExhaustion(1.0F);
            Preps.tickSecond(p, NenCapabilityProvider.get(p));
            p.getFoodData().tick(p);
        }
        return p.getFoodData().getFoodLevel();
    }

    /** Una venda acerca un paso su tipo, y nunca por debajo del propio. */
    @GameTest(template = FLOOR)
    public static void wrapsBringATypeCloser(GameTestHelper helper) {
        ServerPlayer p = player(helper, NenType.ENHANCER);
        INenCapability cap = NenCapabilityProvider.get(p);
        for (NenType t : NenType.hexagon()) {
            HatsuTechnique tech = HatsuRegistry.all().stream().filter(h -> h.type() == t).findFirst().orElseThrow();
            float plain = tech.realCost(cap);
            Preps.take(p, Prep.wrap(t));
            float wrapped = tech.realCost(cap);
            float own = plain / cap.getNenType().costMultiplier(t);
            float want = t == NenType.ENHANCER ? plain : own * (cap.getNenType().costMultiplier(t) - NenType.STEP_COST);
            if (Math.abs(wrapped - want) > 0.05F) helper.fail("La venda de " + t + " deja " + tech.id() + " en " + wrapped + " y no en " + want);
            for (NenType other : NenType.hexagon()) if (other != t && Preps.costMult(cap, other) != 1.0F) helper.fail("La venda de " + t + " abarata " + other);
        }
        leave(p);
        helper.succeed();
    }

    /** La estatua vale por los usos que faltan, de su tipo y su rango, y no se gasta si no hace falta. */
    @GameTest(template = FLOOR)
    public static void statuesStandInForPractice(GameTestHelper helper) {
        ServerPlayer p = player(helper, NenType.ENHANCER);
        INenCapability cap = NenCapabilityProvider.get(p);
        HatsuUmbrellas.Umbrella u = Teacher.GON.umbrella();
        HatsuUmbrellas.Node next = u.nodes().stream().filter(n -> n.depth() == 1).findFirst().orElseThrow();
        HatsuTechnique tech = Objects.requireNonNull(HatsuRegistry.get(next.techniqueId()));
        Bonds.lessonDone(p, Teacher.GON, 1);
        Learning.open(p, cap, Teacher.GON);
        cap.setHatsuTreeUnlocked(true);
        cap.setHunterRank(tech.rank().getMinHunterRank());
        cap.addMentorLoyalty("gon", NenConfig.COMMON.branchBond.get());
        p.getInventory().add(new ItemStack(ModItems.NEN_GEM.get(), 8));
        p.getInventory().add(new ItemStack(ModItems.STAR_FRAGMENT.get(), 4));
        cap.setMaxAura(Math.max(cap.getMaxAura(), tech.trainingCost()));
        cap.setCurrentAura(cap.getMaxAura());

        Learning.learn(p, u.id(), next.techniqueId());
        if (cap.hasLearnedHatsu(next.techniqueId())) helper.fail("Se aprende sin usos y sin estatua");
        for (MentorRank rank : MentorRank.values()) if (rank != tech.rank()) p.getInventory().add(new ItemStack(Essences.statue(tech.type(), rank)));
        p.getInventory().add(new ItemStack(Essences.statue(NenType.SPECIALIST, tech.rank())));
        Learning.learn(p, u.id(), next.techniqueId());
        if (cap.hasLearnedHatsu(next.techniqueId())) helper.fail("Vale una estatua de otro tipo o de otro rango");

        Item statue = Essences.statue(tech.type(), tech.rank());
        p.getInventory().add(new ItemStack(statue, 2));
        Learning.learn(p, u.id(), next.techniqueId());
        if (!cap.hasLearnedHatsu(next.techniqueId())) helper.fail("La estatua no vale por los usos");
        if (p.getInventory().countItem(statue) != 1) helper.fail("Se gastan " + (2 - p.getInventory().countItem(statue)) + " estatuas");
        leave(p);
        helper.succeed();
    }

    /** Las descripciones salen en líneas cortas, sin perder palabras ni el color. */
    @GameTest(template = FLOOR)
    public static void longDescriptionsAreSplit(GameTestHelper helper) {
        String text = "§7Llévala encima al aprender un Hatsu de §eEmisor§7 de rango Maestro: vale por los usos que te falten de la técnica anterior.";
        List<Component> lines = new ArrayList<>();
        Lore.add(lines, Component.literal(text));
        String plain = text.replaceAll("§.", "");
        String joined = String.join(" ", lines.stream().map(l -> l.getString().replaceAll("§.", "")).toList());
        if (!joined.equals(plain)) helper.fail("Se pierde texto: " + joined);
        if (lines.size() < 3 || lines.stream().anyMatch(l -> l.getString().replaceAll("§.", "").length() > 44)) helper.fail("Líneas demasiado largas: " + lines.size());
        if (!lines.getLast().getString().startsWith("§7")) helper.fail("La última línea pierde el color: " + lines.getLast().getString());
        helper.succeed();
    }

    /** Una seda gusta a quien es de su tipo y no a los demás. */
    @GameTest(template = FLOOR)
    public static void silkIsAGoodGift(GameTestHelper helper) {
        for (Teacher t : Teacher.values()) {
            for (NenType type : NenType.hexagon()) {
                ItemStack silk = new ItemStack(Essences.silk(type));
                int want = type == t.type() ? NenConfig.COMMON.bondSilk.get() : 0;
                if (Bonds.giftValue(t, silk) != want) helper.fail("A " + t + " la seda de " + type + " le vale " + Bonds.giftValue(t, silk));
            }
        }
        helper.succeed();
    }
}
