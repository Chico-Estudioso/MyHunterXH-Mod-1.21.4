package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.company.Huntmaster;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.hunt.Trails;
import com.myhunterxh.hunt.Trick;
import com.myhunterxh.items.BaitItem;
import com.myhunterxh.items.HuntPartItem;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.quimera.AlchemyRecipe;
import com.myhunterxh.quimera.AlchemyRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Lo que enseña y compra Mauro: sus trucos, sus dos recetas, el Cebo y el Rastro. Su sitio en el clan lo prueba {@link ClanTests}. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HuntmasterTests {

    private static final String FLOOR = "test_floor";

    private HuntmasterTests() {}

    private static ServerPlayer player(GameTestHelper helper) {
        helper.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        p.setPos(helper.absoluteVec(new Vec3(3.5, 2, 3.5)));
        p.setGameMode(GameType.SURVIVAL);
        NenCapabilityProvider.get(p).setNenUnlocked(true);
        return p;
    }

    private static void bye(GameTestHelper helper, ServerPlayer p) {
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** Se abren en orden, cada pabellón trae al menos uno, y cuatro caben sin haber llegado al último nivel: es lo que pide la tercera estrella. */
    @GameTest(template = FLOOR)
    public static void tricksOpenInOrder(GameTestHelper helper) {
        int[] each = new int[4];
        for (Trick t : Trick.values()) each[t.lodge]++;
        for (int n : each) if (n == 0) helper.fail("Hay un nivel de pabellón que no enseña nada");
        if (each[0] + each[1] < NenConfig.COMMON.trialTricks.get()) helper.fail("La tercera estrella pide más trucos de los que caben con un pabellón de nivel uno");
        int last = 0;
        for (Grade g : Grade.values()) {
            int now = Huntmaster.price(g, 0);
            if (now <= last || Huntmaster.price(g, 3) <= now) helper.fail("Mauro paga " + now + " por una " + g);
            last = now;
        }
        for (Prey prey : PreyBook.all()) {
            boolean buys = Huntmaster.buys(HuntPartItem.create(prey.parts().get(0), prey.id(), Grade.C, 1));
            if (buys == (prey.kind() == Prey.Kind.PERSON)) helper.fail("Mauro " + (buys ? "" : "no ") + "compra lo de " + prey.id());
        }
        helper.succeed();
    }

    /** Sus dos recetas no se saben hasta aprenderlas, gastan lo peor primero y no tocan las piezas buenas. */
    @GameTest(template = FLOOR)
    public static void recipesUseTheWorstPieces(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        INenCapability cap = NenCapabilityProvider.get(p);
        AlchemyRecipe bait = AlchemyRecipes.byId("beast_bait"), vial = AlchemyRecipes.byId("beast_vial");
        if (AlchemyRecipes.isKnown(cap, bait) || AlchemyRecipes.isKnown(cap, vial)) helper.fail("Las recetas de Mauro se saben sin él");
        cap.hunt().learn(Trick.CEBO);
        cap.hunt().learn(Trick.DESTILAR);
        if (!AlchemyRecipes.isKnown(cap, bait) || !AlchemyRecipes.isKnown(cap, vial)) helper.fail("Aprender el truco no enseña la receta");

        ItemStack best = HuntPartItem.create(PartKind.HIDE, "minecraft:cow", Grade.S, 5);
        p.getInventory().add(best);
        p.getInventory().add(new ItemStack(Items.WHEAT));
        if (AlchemyRecipes.hasIngredients(p, bait)) helper.fail("El Cebo se hace con piezas S");
        p.getInventory().add(HuntPartItem.create(PartKind.HIDE, "minecraft:cow", Grade.C, 1));
        p.getInventory().add(HuntPartItem.create(PartKind.HORN, "minecraft:goat", Grade.D, 2));
        if (!AlchemyRecipes.hasIngredients(p, bait)) helper.fail("Con dos piezas D y trigo no se puede hacer el Cebo");
        AlchemyRecipes.consume(p, bait);
        int fine = 0, good = 0, poor = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            Grade g = com.myhunterxh.items.HuntGrade.of(s);
            if (g == Grade.S) fine += s.getCount();
            if (g == Grade.C) good += s.getCount();
            if (g == Grade.D) poor += s.getCount();
        }
        if (fine != 5 || good != 1 || poor != 0) helper.fail("El Cebo gasta lo que no debe: quedan " + fine + " S, " + good + " C y " + poor + " D");
        bye(helper, p);
    }

    /** El Rastro marca lo que falta y nada más; el Cebo trae a alguien que se puede cazar y que todavía falta. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void trailsAndBait(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        INenCapability cap = NenCapabilityProvider.get(p);
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(2, 2, 5));
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(5, 2, 2));
        Prey known = PreyBook.byId("minecraft:pig");
        for (PartKind part : known.parts()) cap.hunt().record(known.id(), part, known.goal());
        Trails.follow(p);
        if (!cow.hasEffect(MobEffects.GLOWING) || pig.hasEffect(MobEffects.GLOWING)) helper.fail("El Rastro no marca solo lo que falta por estudiar");

        for (Prey prey : BaitItem.around(helper.getLevel())) if (prey == null) helper.fail("El Cebo llama a una presa que no está en el cuaderno");
        Mob came = BaitItem.call(helper.getLevel(), p);
        if (came != null) {
            Prey prey = PreyBook.of(came);
            if (prey == null || !Trails.isMissing(p, prey)) helper.fail("El Cebo trae a " + came + " habiendo otras que faltan");
            came.discard();
        }
        cow.discard();
        pig.discard();
        bye(helper, p);
    }
}
