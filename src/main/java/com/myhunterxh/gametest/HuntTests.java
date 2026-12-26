package com.myhunterxh.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.entity.CarcassEntity;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.Harvest;
import com.myhunterxh.hunt.HuntForge;
import com.myhunterxh.hunt.HuntSet;
import com.myhunterxh.hunt.HuntState;
import com.myhunterxh.hunt.Instinct;
import com.myhunterxh.hunt.Marks;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.hunt.Trick;
import com.myhunterxh.hunt.Wound;
import com.myhunterxh.hunt.Wounds;
import com.myhunterxh.hunt.alpha.AlphaDen;
import com.myhunterxh.hunt.alpha.AlphaEntity;
import com.myhunterxh.hunt.alpha.AlphaKind;
import com.myhunterxh.hunt.game.HarvestGame;
import com.myhunterxh.hunt.game.MiniGame;
import com.myhunterxh.hunt.game.Recording;
import com.myhunterxh.items.HuntGrade;
import com.myhunterxh.items.HuntKnifeItem;
import com.myhunterxh.items.HuntPartItem;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.RivalSheet;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.GearLimit;
import com.myhunterxh.nen.innate.Rebirth;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.RivalSheets;
import com.myhunterxh.nen.technique.GyoHandler;
import com.myhunterxh.nen.technique.Stances;
import com.myhunterxh.phone.Bestiary;
import com.myhunterxh.shop.ShopCatalog;
import com.myhunterxh.shop.ShopEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Pruebas de la caza: minijuegos, heridas, cuerpos, estudios, forja y las seis alfas. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HuntTests {

    private static final String FLOOR = "test_floor";
    private static final Item[] IRON = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.IRON_SWORD};
    private static final Item[] DIAMOND = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.DIAMOND_SWORD};
    private static final Item[] NETHERITE = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.NETHERITE_SWORD};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};

    private HuntTests() {}

    // ── Ayudas ────────────────────────────────────────────────

    private static ServerPlayer player(GameTestHelper helper) {
        helper.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        p.setPos(helper.absoluteVec(new Vec3(3.5, 2, 3.5)));
        p.setGameMode(GameType.SURVIVAL);
        MockPlayers.ready(p);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.ENHANCER);
        return p;
    }

    private static void bye(GameTestHelper helper, ServerPlayer p) {
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** La partida que haría alguien que juega perfecto. */
    private static int[] perfect(MiniGame game) {
        Recording r = new Recording(game);
        while (!game.isOver()) {
            double[] at = game.ideal();
            r.step(at[0], at[1], at[2] > 0);
            if (at[2] > 0 && !(game instanceof com.myhunterxh.hunt.game.CutGame) && !(game instanceof com.myhunterxh.hunt.game.PryGame)
                    && !(game instanceof com.myhunterxh.hunt.game.NeedleGame)) r.step(at[0], at[1], false); // aquí cada clic cuenta aparte
        }
        return r.samples();
    }

    /** Como iría de verdad a ese nivel: equipo, atributos y en Ten. */
    private static void at(ServerPlayer p, int level) {
        INenCapability cap = NenCapabilityProvider.get(p);
        Item[] gear = level >= 62 ? NETHERITE : level >= 23 ? DIAMOND : IRON;
        for (int i = 0; i < gear.length; i++) p.setItemSlot(SLOTS[i], new ItemStack(gear[i]));
        p.doTick();
        cap.setHunterXP(NenProgression.xpForLevel(level));
        int attribute = Math.min(85, level), trained = Math.min(attribute, NenConfig.COMMON.attrTrainedMax.get());
        for (HunterAttribute a : HunterAttribute.values()) {
            cap.setAttributeEffort(a, HunterAttributes.effortFor(trained));
            cap.setAttributePoints(a, attribute - trained);
        }
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        cap.setNenActivated(true);
        Stances.enter(p, cap, NenTechnique.TEN);
        NenAttributes.update(p, cap);
        HunterAttributes.apply(p, cap);
        p.setHealth(p.getMaxHealth());
    }

    private static List<CarcassEntity> bodies(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(CarcassEntity.class, helper.getBounds().inflate(2));
    }

    // ── Reglas ────────────────────────────────────────────────

    /** Quien juega perfecto saca un sobresaliente, quien no toca nada no saca nada, y repetir la partida da la misma nota. */
    @GameTest(template = FLOOR)
    public static void minigamesAreFair(GameTestHelper helper) {
        for (HarvestGame kind : HarvestGame.values()) {
            for (int level : new int[] {5, 45, 95}) {
                int worst = 100, idle = 0;
                for (long seed = 1; seed <= 25; seed++) {
                    MiniGame game = kind.start(seed, level, 0);
                    int[] samples = perfect(game);
                    int score = game.score(), again = Recording.replay(kind.start(seed, level, 0), samples);
                    if (score != again) helper.fail(kind + ": el servidor saca " + again + " y el jugador vio " + score);
                    if (samples.length >= Recording.MAX) helper.fail(kind + " no se acaba nunca");
                    worst = Math.min(worst, score);
                    idle = Math.max(idle, Recording.replay(kind.start(seed, level, 0), new int[Recording.MAX]));
                }
                MyHunterXH.LOGGER.info("CAZA {} nivel {}: perfecto {} o más, sin tocar nada {}", kind, level, worst, idle);
                if (worst < 90 || idle > 8) helper.fail(kind + " a nivel " + level + ": perfecto " + worst + ", sin tocar nada " + idle);
            }
        }
        helper.succeed();
    }

    /** Las alfas son de la isla: en el Continente, que está en la misma dimensión, no puede salir ninguna. */
    @GameTest(template = FLOOR)
    public static void alphasStayOnTheIsland(GameTestHelper helper) {
        for (ContinentSite site : ContinentSite.all()) {
            helper.assertTrue(AlphaDen.at(site.x, site.z) == null, "Puede salir una alfa en " + site.id + ", en el Continente");
        }
        for (IslandZone zone : IslandZone.sectors()) {
            double turn = Math.toRadians(zone.angle);
            helper.assertTrue(AlphaDen.at(IslandShape.CENTER_X + Math.cos(turn) * 600, IslandShape.CENTER_Z + Math.sin(turn) * 600) != null,
                    "En " + zone + " no sale ninguna alfa");
        }
        helper.succeed();
    }

    /** El techo lo pone la presa, y cómo cayó baja la nota. */
    @GameTest(template = FLOOR)
    public static void gradesFollowTheRules(GameTestHelper helper) {
        double spoil = NenConfig.COMMON.huntSpoil.get();
        float[] blade = new float[Wound.COUNT], blunt = new float[Wound.COUNT], hunting = new float[Wound.COUNT];
        blade[Wound.BLADE.ordinal()] = 20;
        blunt[Wound.BLUNT.ordinal()] = 20;
        hunting[Wound.BLADE.ordinal()] = 8;
        hunting[Wound.CLEAN.ordinal()] = 12;
        Grade top = Grade.ceiling(50);
        Grade byFist = top.with(Harvest.note(PartKind.HIDE, 100, blunt, false, spoil)), bySword = top.with(Harvest.note(PartKind.HIDE, 100, blade, false, spoil));
        Grade byHunter = top.with(Harvest.note(PartKind.HIDE, 100, hunting, false, spoil));
        if (byFist != Grade.A) helper.fail("Una piel sin tocar, a nivel 50 y perfecta, sale " + byFist);
        if (bySword == null || bySword.ordinal() >= byHunter.ordinal() || byHunter.ordinal() > byFist.ordinal()) helper.fail("Espada " + bySword + ", arma de caza " + byHunter);
        if (top.with(Harvest.note(PartKind.CORE, 100, blunt, true, spoil)) != Grade.A) helper.fail("El núcleo de quien no te vio venir no sale entero");
        if (top.with(Harvest.note(PartKind.CORE, 100, blunt, false, spoil)) != Grade.B) helper.fail("Que te vea venir no baja el núcleo un grado");
        if (top.with(0.1) != null || Grade.ceiling(1) != Grade.D || Grade.ceiling(95) != Grade.SS) helper.fail("Los techos no cuadran");
        for (Prey prey : PreyBook.all()) {
            if (prey.parts().isEmpty() || prey.type() == EntityType.PIG && !prey.id().endsWith(":pig")) helper.fail("La presa " + prey.id() + " no existe");
        }
        helper.succeed();
    }

    /** De principio a fin: la vaca cae a espada, deja su cuerpo, se le sacan las partes una vez y queda en el cuaderno. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void aCowBecomesParts(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        Cow bare = cow(helper);
        slay(p, bare);
        if (!bodies(helper).isEmpty()) helper.fail("Sin marcar deja cuerpo una presa común");

        slay(p, marked(p, helper));
        if (bodies(helper).size() != 1) helper.fail("Marcada deja " + bodies(helper).size() + " cuerpos");
        CarcassEntity body = bodies(helper).getFirst();
        if (body.wounds()[Wound.BLADE.ordinal()] <= 0 || body.wounds()[Wound.BLUNT.ordinal()] > 0) helper.fail("No apunta que cayó a espada");

        helper.runAfterDelay(30, () -> {
            if (!body.isReady() || !body.isAlive()) helper.fail("El cuerpo no está listo");
            if (!body.saveWithoutId(new net.minecraft.nbt.CompoundTag()).contains("Prey")) helper.fail("El cuerpo no se guarda");
            Harvest.take(p, body.getId(), 1, new int[0]);
            if (body.results()[1] != CarcassEntity.UNTOUCHED) helper.fail("Se puede despiezar con una espada");
            p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.HUNTING_KNIFE.get()));
            Harvest.open(p, body);
            int[] good = perfect(PartKind.HORN.game.start(Harvest.seedOf(body.seed(), 1), body.preyLevel(), 0));
            Harvest.take(p, body.getId(), 1, good);
            Harvest.take(p, body.getId(), 1, good);
            ItemStack horn = find(p, PartKind.HORN);
            if (horn.getCount() != 1 || HuntGrade.of(horn) != Grade.D || !HuntPartItem.preyOf(horn).equals("minecraft:cow")) helper.fail("El cuerno sale mal: " + horn);
            int wear = HuntKnifeItem.PLAIN_USES / NenConfig.COMMON.huntKnifePreys.get() / body.results().length;
            if (p.getMainHandItem().getDamageValue() != wear) helper.fail("Sin el Gyo, el cuchillo se gasta " + p.getMainHandItem().getDamageValue());
            Harvest.take(p, body.getId(), 2, new int[0]); // sin jugar, se pierde
            if (body.results()[2] != CarcassEntity.LOST || !find(p, PartKind.BONE).isEmpty()) helper.fail("Una partida en blanco da pieza");
            if (NenCapabilityProvider.get(p).hunt().best("minecraft:cow", PartKind.HORN) != Grade.D) helper.fail("No queda en el cuaderno");
            body.discard();
            bye(helper, p);
        });
    }

    /** Lo que muere sin que nadie lo cace no deja nada, y por mucho que se cace no se llena el suelo. Va aparte: cuenta los cuerpos de alrededor. */
    @GameTest(template = FLOOR, batch = "cuerpos")
    public static void theGroundDoesNotFillUp(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        int most = NenConfig.COMMON.huntMaxBodies.get();
        for (int i = 0; i < most * 2; i++) marked(p, helper).kill(); // lo que hace /kill
        if (!crowd(helper).isEmpty()) helper.fail("Con /kill se quedan " + crowd(helper).size() + " cuerpos");
        for (int i = 0; i < most * 2; i++) slay(p, marked(p, helper));
        if (crowd(helper).size() != most) helper.fail("Cazando sin parar se quedan " + crowd(helper).size() + " cuerpos");
        // Con todo lleno, una presa grande tiene sitio y una vaca no se lo quita.
        slay(p, helper.spawn(net.minecraft.world.entity.EntityType.ELDER_GUARDIAN, new BlockPos(3, 2, 3))); // no hace falta marcarla
        slay(p, marked(p, helper));
        long big = crowd(helper).stream().filter(b -> b.prey().kind() == Prey.Kind.COLOSSUS).count();
        if (crowd(helper).size() != most || big != 1) helper.fail("Quedan " + crowd(helper).size() + " cuerpos, y grandes " + big);
        crowd(helper).forEach(Entity::discard);
        bye(helper, p);
    }

    /**
     * Con el Gyo se marca aguantando la mirada, y si se aparta vuelve a empezar. El cuerpo es de quien marcó aunque la remate otra persona. La marca de manada se la pone
     * también a las de su especie, hasta donde caben.
     */
    @GameTest(template = FLOOR, batch = "marcas", timeoutTicks = 260)
    public static void gyoMarksWhatYouLookAt(GameTestHelper helper) {
        ServerPlayer p = player(helper), other = player(helper);
        INenCapability cap = NenCapabilityProvider.get(p);
        at(p, SkillTree.GYO.getRequiredLevel() + 1);
        Cow first = cow(helper);
        LivingEntity pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(5, 2, 1));
        List<Cow> herd = new ArrayList<>();
        int most = NenConfig.COMMON.huntMarkMax.get(), look = NenConfig.COMMON.huntMarkLook.get() + 2;
        p.lookAt(EntityAnchorArgument.Anchor.EYES, first.getBoundingBox().getCenter());
        Marks.look(p);
        helper.runAfterDelay(look, () -> {
            Marks.look(p);
            if (Marks.isMine(p, first)) helper.fail("Se marca sin encender el Gyo");
            if (!GyoHandler.activate(p, cap)) helper.fail("No se enciende el Gyo");
            Marks.look(p);
            Marks.look(p);
            if (Marks.isMine(p, first)) helper.fail("Se marca sin aguantar la mirada");
        });
        helper.runAfterDelay(look + look / 2, () -> {
            p.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition().add(0, 5, 0));
            Marks.look(p);
            p.lookAt(EntityAnchorArgument.Anchor.EYES, first.getBoundingBox().getCenter());
            Marks.look(p);
        });
        helper.runAfterDelay(look * 2, () -> {
            Marks.look(p);
            if (Marks.isMine(p, first)) helper.fail("Apartar la vista no vuelve a empezar la cuenta");
        });
        helper.runAfterDelay(look * 3, () -> {
            Marks.look(p);
            if (!Marks.isMine(p, first) || Marks.isMine(other, first) || Marks.of(p).size() != 1) helper.fail("No se marca al mirarla, o se marca de más");
            slay(other, first);
            if (bodies(helper).size() != 1 || !bodies(helper).getFirst().belongsTo(p)) helper.fail("El cuerpo no es de quien la marcó");
            bodies(helper).forEach(Entity::discard);

            cap.hunt().learn(Trick.MANADA);
            for (int i = 0; i < most + 2; i++) herd.add(cow(helper));
            Marks.look(p);
        });
        helper.runAfterDelay(look * 4, () -> {
            Marks.look(p);
            long now = herd.stream().filter(c -> Marks.isMine(p, c)).count();
            if (now != most || Marks.of(p).size() != most) helper.fail("La marca de manada llega a " + now + " de " + most);
            if (Marks.isMine(p, pig)) helper.fail("La marca de manada salta de especie");
            // Una más por encima del tope se lleva la más vieja, y nadie marca lo que ya es de otra persona.
            LivingEntity oldest = Marks.of(p).getFirst();
            Marks.mark(p, pig);
            if (Marks.isMine(p, oldest) || !Marks.isMine(p, pig) || Marks.of(p).size() != most) helper.fail("El tope de marcas no se respeta");
            ItemStack knife = new ItemStack(ModItems.HUNTING_KNIFE.get());
            other.setItemSlot(EquipmentSlot.MAINHAND, knife);
            knife.interactLivingEntity(other, pig, InteractionHand.MAIN_HAND);
            if (Marks.isMine(other, pig)) helper.fail("Se puede quitar la marca de otra persona");
            herd.forEach(Entity::discard);
            pig.discard();
            other.server.getPlayerList().remove(other);
            bye(helper, p);
        });
    }

    /** Mientras no se tiene el Gyo, el cuchillo marca y da justo para cuatro presas. Con él ya no marca, y apenas se gasta. */
    @GameTest(template = FLOOR, batch = "cuchillo", timeoutTicks = 200)
    public static void aKnifeLastsFourPreys(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        int preys = NenConfig.COMMON.huntKnifePreys.get();
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.HUNTING_KNIFE.get()));
        for (int i = 0; i < preys; i++) slay(p, stab(p, cow(helper), true, helper));
        List<CarcassEntity> four = bodies(helper);
        if (four.size() != preys) helper.fail("Marcando con el cuchillo quedan " + four.size() + " cuerpos");
        helper.runAfterDelay(30, () -> {
            for (int i = 0; i < preys; i++) {
                if (p.getMainHandItem().isEmpty()) helper.fail("El cuchillo solo ha dado para " + i + " presas");
                CarcassEntity body = four.get(i);
                for (int part = 0; part < body.results().length; part++) Harvest.take(p, body.getId(), part, new int[0]);
                if (!body.isStarted()) helper.fail("No se puede despiezar la número " + (i + 1));
            }
            if (!p.getMainHandItem().isEmpty()) helper.fail("El cuchillo da para más: le quedan " + (p.getMainHandItem().getMaxDamage() - p.getMainHandItem().getDamageValue()));
            four.forEach(Entity::discard);

            at(p, SkillTree.GYO.getRequiredLevel() + 1);
            p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.HUNTING_KNIFE.get()));
            stab(p, cow(helper), false, helper).discard();
            slay(p, marked(p, helper));
        });
        helper.runAfterDelay(60, () -> {
            CarcassEntity body = bodies(helper).getFirst();
            Harvest.take(p, body.getId(), 0, new int[0]);
            if (p.getMainHandItem().getDamageValue() != 1) helper.fail("Con el Gyo, el cuchillo se gasta " + p.getMainHandItem().getDamageValue());
            body.discard();
            bye(helper, p);
        });
    }

    /** Clic derecho con el cuchillo: tiene que marcarla, o no. */
    private static Cow stab(ServerPlayer p, Cow cow, boolean marks, GameTestHelper helper) {
        p.getMainHandItem().interactLivingEntity(p, cow, InteractionHand.MAIN_HAND);
        if (Marks.isMine(p, cow) != marks) helper.fail("El cuchillo " + (marks ? "no marca" : "sigue marcando con el Gyo"));
        return cow;
    }

    private static Cow marked(ServerPlayer p, GameTestHelper helper) {
        Cow cow = cow(helper);
        Marks.mark(p, cow);
        return cow;
    }

    private static List<CarcassEntity> crowd(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(CarcassEntity.class, helper.getBounds().inflate(20));
    }

    private static Cow cow(GameTestHelper helper) {
        Cow cow = EntityType.COW.create(helper.getLevel());
        cow.setPos(helper.absoluteVec(new Vec3(5, 2, 5)));
        cow.setNoAi(true);
        helper.getLevel().addFreshEntity(cow);
        return cow;
    }

    private static void slay(ServerPlayer p, LivingEntity prey) {
        for (int i = 0; i < 200 && prey.isAlive(); i++) {
            prey.invulnerableTime = 0;
            prey.hurt(p.damageSources().playerAttack(p), 4.0F);
        }
        if (prey.isAlive()) throw new IllegalStateException("No cae " + prey);
    }

    private static ItemStack find(ServerPlayer p, PartKind kind) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).getItem() instanceof HuntPartItem part && part.kind() == kind) return p.getInventory().getItem(i);
        }
        return ItemStack.EMPTY;
    }

    /** Un Hatsu apunta su propia herida, también cuando su daño llega después de lanzarlo. */
    @GameTest(template = FLOOR)
    public static void hatsusLeaveTheirMark(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        Object[][] cases = {{"nen_ball", Wound.AURA}, {"jajanken_rock", Wound.BLUNT}, {"ripper_cyclotron", Wound.BLADE}, {"flame_field", Wound.FIRE}};
        for (Object[] c : cases) {
            Wound[] got = new Wound[1];
            HatsuTechnique.asHatsu((String) c[0], () -> got[0] = Wounds.kindOf(p.damageSources().playerAttack(p)));
            if (got[0] != c[1]) helper.fail(c[0] + " hiere de " + got[0]);
        }
        bye(helper, p);
    }

    /** Los estudios dan puntos, enseñan instintos, viajan por la red y se quedan al renacer. */
    @GameTest(template = FLOOR)
    public static void studiesPayAndStay(GameTestHelper helper) {
        NenCapability cap = new NenCapability();
        HuntState hunt = cap.hunt();
        int each = NenConfig.COMMON.huntStudiesPerReward.get(), before = HunterAttributes.pointsEarnedNow(cap), done = 0;
        for (Prey prey : PreyBook.all()) {
            if (prey.big() || done == each) continue;
            for (PartKind part : prey.parts()) hunt.record(prey.id(), part, prey.goal());
            done++;
        }
        if (HunterAttributes.pointsEarnedNow(cap) != before + 1) helper.fail(each + " estudios no dan un punto");
        Prey tiger = PreyBook.byId("myhunterxh:alpha_tiger");
        for (PartKind part : tiger.parts()) hunt.record(tiger.id(), part, Grade.B);
        hunt.toggle(Instinct.ZARPA, 1);
        if (hunt.isStudied(tiger) || hunt.wears(Instinct.ZARPA)) helper.fail("Una alfa se da por estudiada sin sacar una A");
        for (PartKind part : tiger.parts()) hunt.record(tiger.id(), part, Grade.A);
        hunt.toggle(Instinct.ZARPA, 1);
        if (!hunt.wears(Instinct.ZARPA) || HunterAttributes.pointsEarnedNow(cap) != before + 2) helper.fail("Estudiar una alfa no da su instinto y su punto");
        if (hunt.record(tiger.id(), PartKind.HIDE, Grade.D) || hunt.best(tiger.id(), PartKind.HIDE) != Grade.A) helper.fail("Una pieza peor pisa a la buena");

        var registries = helper.getLevel().registryAccess();
        NenCapability after = new NenCapability();
        after.deserializeNBT(registries, Rebirth.reborn(cap.serializeNBT(registries), "", 0.5, registries));
        if (!after.hunt().isStudied(tiger) || !after.hunt().wears(Instinct.ZARPA)) helper.fail("Se pierde el cuaderno al renacer");
        helper.succeed();
    }

    /** La letra la pone la peor pieza, de A en adelante hace falta un trofeo, y lo forjado sirve de verdad. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void theForgeWorks(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        helper.setBlock(new BlockPos(2, 2, 2), ModBlocks.NEN_FORGE.get());
        HuntForge.Recipe helmet = HuntForge.byId("specter_helmet");
        p.getInventory().add(HuntPartItem.create(PartKind.CORE, "minecraft:warden", Grade.SS, 2));
        p.getInventory().add(HuntPartItem.create(PartKind.RESIDUE, "myhunterxh:guardia_real", Grade.B, 1));
        if (!HuntForge.canMake(p, helmet, Grade.B) || HuntForge.canMake(p, helmet, Grade.A)) helper.fail("La letra no la pone la peor pieza");
        HuntForge.make(p, "specter_helmet:A");
        if (p.getInventory().hasAnyMatching(s -> s.is(helmet.result().get()))) helper.fail("Se forja una A con un residuo B");
        HuntForge.make(p, "specter_helmet:B");
        ItemStack made = ItemStack.EMPTY;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(helmet.result().get())) made = p.getInventory().getItem(i);
        if (HuntGrade.of(made) != Grade.B || !find(p, PartKind.CORE).isEmpty() || !find(p, PartKind.RESIDUE).isEmpty()) helper.fail("No se forja, o no gasta las piezas: " + made);

        p.getInventory().add(HuntPartItem.create(PartKind.CORE, "minecraft:warden", Grade.S, 2));
        p.getInventory().add(HuntPartItem.create(PartKind.RESIDUE, "myhunterxh:guardia_real", Grade.S, 1));
        if (HuntForge.canMake(p, helmet, Grade.S)) helper.fail("Se forja una S sin trofeo");
        p.getInventory().add(new ItemStack(ModItems.STALKER_JAW.get()));
        if (!HuntForge.canMake(p, helmet, Grade.S)) helper.fail("Con trofeo no se puede forjar una S");
        if (GearLimit.rankFor(helmet.preview(Grade.D)) != null || GearLimit.rankFor(helmet.preview(Grade.C)) != HunterRank.STAR_1
                || GearLimit.rankFor(helmet.preview(Grade.SS)) != HunterRank.STAR_5) helper.fail("El rango que pide el equipo no cuadra");

        for (HuntForge.Recipe r : HuntForge.recipes()) {
            double last = -1;
            for (Grade g : Grade.values()) { // cada letra, mejor que la anterior
                ItemStack out = r.preview(g);
                double sum = out.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().stream().mapToDouble(e -> e.modifier().amount()).sum() + out.getMaxDamage() / 1000.0;
                if (sum <= last) helper.fail(r.id() + " de letra " + g + " no mejora a la anterior");
                last = sum;
            }
        }

        INenCapability cap = NenCapabilityProvider.get(p);
        NenProgression.recalculate(cap);
        float aura = cap.getMaxAura();
        p.setItemSlot(EquipmentSlot.HEAD, helmet.preview(Grade.SS));
        helper.onEachTick(p::doTick);
        helper.runAfterDelay(30, () -> {
            double want = 1 + HuntSet.SPECTER.auraBonus(Grade.SS);
            if (Math.abs(cap.getMaxAura() / aura - want) > 0.005) helper.fail("El yelmo de Espectro lleva el aura de " + aura + " a " + cap.getMaxAura());
            if (p.getAttributeValue(Attributes.ARMOR) < 3) helper.fail("La armadura no protege: " + p.getAttributeValue(Attributes.ARMOR));
            bye(helper, p);
        });
    }

    /** El objeto de una alfa no se consigue por calderilla, ni con todo el descuento. */
    @GameTest(template = FLOOR)
    public static void trophiesAreNotCheap(GameTestHelper helper) {
        for (String vendor : List.of("comerciante", "tematico", "mercado_negro", "naipe")) {
            for (ShopEntry sold : ShopCatalog.forVendor(vendor)) {
                boolean trophy = HuntForge.TROPHIES.stream().anyMatch(t -> sold.stack().is(t.get()));
                if (trophy && sold.finalPrice(1000) < 1000 * sold.stack().getCount()) {
                    helper.fail(vendor + " vende " + sold.stack() + " por " + sold.basePriceJenny());
                }
            }
        }
        helper.succeed();
    }

    // ── Las alfas ──────────────────────────────────────────────

    /** Con golpes de verdad: duran una pelea a cualquier nivel, y ninguna mata de dos golpes ni se queda en nada. */
    @GameTest(template = FLOOR)
    public static void alphasHoldAFight(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        List<String> wrong = new ArrayList<>();
        for (AlphaKind kind : AlphaKind.values()) {
            StringBuilder line = new StringBuilder();
            for (int level : new int[] {30, 45, 60, 80, 100}) {
                at(p, level);
                AlphaEntity alpha = ModEntities.ALPHAS.get(kind).get().create(helper.getLevel());
                alpha.setPos(helper.absoluteVec(new Vec3(5, 2, 5)));
                alpha.setNoAi(true);
                helper.getLevel().addFreshEntity(alpha);
                alpha.setTarget(p);
                RivalSheet seen = RivalSheets.read(p, alpha), book = RivalSheets.read(p, Bestiary.byId(kind.id));
                if (Math.abs(seen.maxHealth() - book.maxHealth()) > 0.1F) wrong.add(kind + ": el Bestiario dice " + book.maxHealth() + " de vida y tiene " + seen.maxHealth());
                p.setHealth(p.getMaxHealth());
                p.invulnerableTime = 0;
                p.hurt(p.damageSources().mobAttack(alpha), (float) alpha.getAttributeValue(Attributes.ATTACK_DAMAGE));
                double bite = (p.getMaxHealth() - p.getHealth()) / p.getMaxHealth();
                p.setHealth(p.getMaxHealth());
                int blows = 0;
                while (alpha.isAlive() && blows < 200) {
                    alpha.invulnerableTime = 0;
                    alpha.hurt(p.damageSources().playerAttack(p), (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE));
                    blows++;
                }
                line.append(String.format(Locale.ROOT, " | con %d: nivel %d, %.0f de vida, %d golpes, quita %.1f %%", level, alpha.alphaLevel(), alpha.getMaxHealth(), blows, 100 * bite));
                if (blows < 18 || blows > 50) wrong.add(kind + " aguanta " + blows + " golpes a nivel " + level);
                if (bite < 0.06 || bite > 0.40) wrong.add(String.format(Locale.ROOT, "%s quita %.1f %% a nivel %d", kind, 100 * bite, level));
                alpha.discard();
                bodies(helper).forEach(Entity::discard);
            }
            MyHunterXH.LOGGER.info("ALFA {}{}", kind.id, line);
        }
        if (!wrong.isEmpty()) helper.fail(String.join("; ", wrong));
        bye(helper, p);
    }

    /** Suelta de verdad: se encara, avisa y sus golpes llegan. */
    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void anAlphaFightsBack(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        at(p, 60);
        AlphaEntity alpha = ModEntities.ALPHAS.get(AlphaKind.TIGER).get().create(helper.getLevel());
        alpha.setPos(helper.absoluteVec(new Vec3(5.5, 2, 5.5)));
        helper.getLevel().addFreshEntity(alpha);
        helper.onEachTick(() -> {
            p.doTick();
            if (alpha.isAlive()) alpha.setTarget(p);
        });
        helper.succeedWhen(() -> {
            int fair = AlphaEntity.levelAgainst(AlphaKind.TIGER, 60); // quien pelea gana experiencia y puede subir alguno
            if (alpha.alphaLevel() < fair || alpha.alphaLevel() > fair + 3) helper.fail("No se mide con quien la caza: nivel " + alpha.alphaLevel());
            if (p.getHealth() > p.getMaxHealth() * 0.8F) helper.fail("No llega a dar ningún golpe serio");
            p.server.getPlayerList().remove(p);
        });
    }

    // ── Que no falte nada ────────────────────────────────────────

    private static JsonObject json(String path) {
        try (var in = HuntTests.class.getResourceAsStream("/assets/" + MyHunterXH.MOD_ID + "/" + path)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Cada parte, arma, armadura, alfa, herida, minijuego e instinto tiene su dibujo y sus textos en los dos idiomas. */
    @GameTest(template = FLOOR)
    public static void nothingIsMissing(GameTestHelper helper) {
        List<String> keys = new ArrayList<>(), art = new ArrayList<>(List.of("textures/gui/nen/hunt_mark.png", "textures/item/hunting_knife.png", "textures/item/nen_knife.png")), missing = new ArrayList<>();
        for (String why : List.of("done", "done_herd", "already", "baby", "pet", "no_need", "taken", "use_gyo")) keys.add("hunt.myhunterxh.mark." + why);
        keys.addAll(List.of("hunt.myhunterxh.knife_mark", "hunt.myhunterxh.knife_wear", "tutorial.myhunterxh.hunt_mark", "tutorial.myhunterxh.hunt_mark_gyo"));
        for (PartKind part : PartKind.values()) {
            keys.add(part.key());
            if (part == PartKind.POUCH) continue;
            keys.add("item.myhunterxh.hunt_" + part.id);
            art.add("textures/item/hunt_" + part.id + ".png");
        }
        for (HuntForge.Recipe r : HuntForge.recipes()) {
            keys.add(r.result().get().getDescriptionId());
            art.add("textures/item/" + r.id() + ".png");
        }
        for (HuntSet set : HuntSet.values()) {
            keys.addAll(List.of(set.key(), set.key() + ".short"));
            art.addAll(List.of("textures/models/armor/" + set.id + "_layer_1.png", "textures/models/armor/" + set.id + "_layer_2.png"));
        }
        for (Wound w : Wound.values()) keys.add(w.key());
        for (HarvestGame g : HarvestGame.values()) keys.addAll(List.of(g.key(), g.key() + ".how", g.key() + ".do"));
        for (Instinct i : Instinct.values()) keys.addAll(List.of(i.key(), i.key() + ".desc"));
        for (Prey.Kind k : Prey.Kind.values()) keys.add("hunt.myhunterxh.kind." + k.name().toLowerCase(Locale.ROOT));
        for (AlphaKind a : AlphaKind.values()) {
            keys.addAll(List.of("entity.myhunterxh." + a.id, "item.myhunterxh." + a.id + "_spawn_egg"));
            art.add("models/item/" + a.id + "_spawn_egg.json");
            if (Bestiary.byId(a.id) == null) missing.add(a.id + " (Bestiario)");
        }
        JsonObject es = json("lang/es_es.json"), en = json("lang/en_us.json");
        for (String key : keys) if (!es.has(key) || !en.has(key)) missing.add(key);
        for (String file : art) if (HuntTests.class.getResource("/assets/" + MyHunterXH.MOD_ID + "/" + file) == null) missing.add(file);
        if (!missing.isEmpty()) helper.fail("Falta: " + missing);
        helper.succeed();
    }
}
