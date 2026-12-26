package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.technique.Stances;
import com.myhunterxh.squad.Garrison;
import com.myhunterxh.squad.Ground;
import com.myhunterxh.squad.Grounds;
import com.myhunterxh.squad.Herd;
import com.myhunterxh.squad.Faction;
import com.myhunterxh.squad.Layout;
import com.myhunterxh.squad.Place;
import com.myhunterxh.squad.SquadEvents;
import com.myhunterxh.squad.Stance;
import com.myhunterxh.story.underworld.UnderworldStory;
import com.myhunterxh.worldgen.SitePiece;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** Los sitios grandes: que cobren, que avisen antes de atacar, que ayuden a los suyos, que se pueda entrar a robar y que se acuerden de lo que ha pasado. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GroundTests {

    private static final String FLOOR = "test_floor", BATCH = "grounds";
    /** Lejos de las demás pruebas y unos de otros, y en alto: en el mundo de pruebas el fondo está justo debajo del suelo. */
    private static final int FAR = -6000, APART = 512, UP = 30;
    /** El puente de las pruebas: medio cauce y lo que baja el agua. */
    private static final int HALF = 14, WATER = 4;

    private GroundTests() {}

    // ── Escenario ─────────────────────────────────────────────────────────────

    /** Un sitio de verdad para él solo, con su jugador y los que lo guardan. */
    private static final class Field {
        final GameTestHelper helper;
        final ServerLevel level;
        final SitePiece piece;
        final Layout layout;
        final ServerPlayer p;
        Ground ground;

        Field(GameTestHelper helper, int place, int hunter, Place kind, Faction holder) {
            this.helper = helper;
            level = helper.getLevel();
            BlockPos flat = new BlockPos(FAR - place * APART, 0, FAR);
            hold(flat, true);
            level.getChunk(flat);
            BlockPos at = flat.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, flat.getX(), flat.getZ()) - 1 + UP);
            Rotation turn = Rotation.values()[place % 4];
            boolean bridge = kind == Place.BRIDGE;
            piece = bridge ? new SitePiece(kind.site, at, turn, HALF, WATER) : new SitePiece(kind.site, at, turn);
            int far = bridge ? HALF + 34 : kind.site.reach + 12;
            for (int x = -far; x <= far; x++) for (int z = -far; z <= far; z++) if (!bridge || Math.abs(z) > HALF) level.setBlock(piece.at(x, 0, z), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(7), piece.getBoundingBox(), new ChunkPos(at), at);
            layout = Layout.of(kind, List.of(piece));
            p = HappeningTests.join(helper, hunter);
            NenCapabilityProvider.get(p).setExamCompleted(true);
            outside();
            Stances.enter(p, cap(), NenTechnique.ZETSU);
            ground = Grounds.open(level, layout, holder, p);
        }

        INenCapability cap() { return NenCapabilityProvider.get(p); }
        Garrison people() { return (Garrison) ground; }
        /** En ese punto del plano. */
        void stand(int x, int y, int z) { p.setPos(Vec3.atBottomCenterOf(piece.at(x, y, z))); }
        /** Delante de la puerta, a unos pasos de quien la guarda. */
        void outside() { stand(0, 1, piece.half() > 0 ? -HALF - 30 : -piece.site().reach - 8); }

        void hold(BlockPos c, boolean on) {
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) level.setChunkForced((c.getX() >> 4) + x, (c.getZ() >> 4) + z, on);
        }

        /** Ya están todos los que tenían que estar. */
        void ready(int least) { helper.assertTrue(people().standing().size() >= least, "Solo hay " + people().standing().size() + " de " + layout.posts().size()); }

        /** Quietos: así se sabe quién ve a quién. */
        void freeze() { people().standing().forEach(e -> e.setNoAi(true)); }

        /** Uno de los que están dentro, con el jugador justo delante. */
        WorldNpcEntity face() {
            WorldNpcEntity e = people().standing().stream().filter(x -> layout.inside().isInside(x.blockPosition())).findFirst().orElseThrow();
            Vec3 ahead = e.position().add(Vec3.directionFromRotation(0, e.getYHeadRot()).scale(1.2));
            p.setPos(ahead);
            return e;
        }

        void kill(LivingEntity e) {
            for (int i = 0; i < 40 && e.isAlive(); i++) {
                e.invulnerableTime = 0;
                e.hurt(p.damageSources().playerAttack(p), 100000);
            }
        }

        /** Los huecos de la mochila que tiene ocupados. */
        int held() { return (int) p.getInventory().items.stream().filter(s -> !s.isEmpty()).count(); }

        void click(BlockPos pos) { p.gameMode.useItemOn(p, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)); }
        ChestBlockEntity chest() { return (ChestBlockEntity) Objects.requireNonNull(level.getBlockEntity(Objects.requireNonNull(layout.chest()))); }
        int inside() { return chest().countItem(com.myhunterxh.common.registry.ModItems.JENNY.get()); }

        void log(String what) { MyHunterXH.LOGGER.info("LUGAR {} de {} nivel {}: {}", layout.place().id, ground instanceof Garrison g ? g.holder().id() : "nadie", cap().getHunterLevel(), what); }

        void bye() {
            Grounds.drop(level, layout);
            hold(layout.center(), false);
            p.server.getPlayerList().remove(p);
        }
    }

    private static void check(GameTestHelper helper, boolean right, String wrong) { if (!right) helper.fail(wrong); }

    // ── Lo que piensan de ti ──────────────────────────────────────────────────

    /** Recién llegado, la Asociación no te conoce y las familias van a por ti; con el aval del Corredor, te abren la puerta. */
    @GameTest(template = FLOOR)
    public static void reputationOpensDoors(GameTestHelper helper) {
        INenCapability cap = new NenCapability();
        int friend = NenConfig.COMMON.groundFriend.get(), foe = NenConfig.COMMON.groundFoe.get();
        think(helper, cap, Faction.ASSOCIATION, Stance.STRANGER);
        think(helper, cap, Faction.SOLDIERS, Stance.STRANGER);
        think(helper, cap, Faction.FAMILY, Stance.FOE);
        cap.setStoryStage(UnderworldStory.START_STAGE);
        think(helper, cap, Faction.FAMILY, Stance.FRIEND);
        cap.setStoryStage(0);
        cap.setReputationMafia(foe + 1);
        think(helper, cap, Faction.FAMILY, Stance.STRANGER);
        cap.setReputationMafia(friend);
        cap.setReputationAssociation(friend);
        for (Faction f : List.of(Faction.FAMILY, Faction.ASSOCIATION, Faction.SOLDIERS)) think(helper, cap, f, Stance.FRIEND);
        think(helper, cap, Faction.BANDITS, Stance.FOE);
        cap.setReputationAssociation(foe);
        think(helper, cap, Faction.ASSOCIATION, Stance.FOE);
        helper.succeed();
    }

    private static void think(GameTestHelper helper, INenCapability cap, Faction holder, Stance right) {
        Stance got = Garrison.opinion(holder, cap);
        check(helper, got == right, holder.id() + " piensa " + got + " y tocaba " + right);
    }

    // ── Pagar, o no ───────────────────────────────────────────────────────────

    /** Fuera no le hacen nada. Dentro sin pagar le avisan, y si se queda van a por él y se sabe. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 600)
    public static void strangersAreWarnedFirst(GameTestHelper helper) {
        Field f = new Field(helper, 0, 23, Place.BRIDGE, Faction.ASSOCIATION);
        int[] known = {0};
        helper.startSequence().thenWaitUntil(() -> f.ready(f.layout.posts().size())).thenExecute(() -> {
            f.log(f.people().standing().size() + " en pie, " + f.people().verdict(f.p));
            f.freeze();
            Stances.enter(f.p, f.cap(), NenTechnique.TEN);
            f.stand(0, 1, -HALF - 18);
        }).thenExecuteAfter(60, () -> {
            check(helper, f.people().stance(f.p) == Stance.STRANGER, "Sin haber hecho nada es " + f.people().stance(f.p));
            check(helper, f.people().standing().stream().allMatch(e -> e.getTarget() == null), "Atacan a quien está fuera");
            known[0] = f.cap().getReputationAssociation();
            f.face();
        }).thenExecuteAfter(40, () -> check(helper, f.people().stance(f.p) == Stance.STRANGER, "No le dan tiempo a salir")).thenExecuteAfter(NenConfig.COMMON.groundGrace.get() * 20 + 20, () -> {
            check(helper, f.people().stance(f.p) == Stance.FOE, "Se queda dentro sin pagar y no pasa nada: " + f.people().stance(f.p));
            check(helper, f.cap().getReputationAssociation() == known[0] - NenConfig.COMMON.groundAnger.get(), "Reputación de " + known[0] + " a " + f.cap().getReputationAssociation());
            check(helper, f.people().standing().stream().anyMatch(e -> e.getTarget() == f.p), "Nadie va a por él");
            f.bye();
        }).thenSucceed();
    }

    /** Pagando se pasa, cuesta lo que dice, y sin dinero no hay trato. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 600)
    public static void payingLetsYouThrough(GameTestHelper helper) {
        Field f = new Field(helper, 1, 45, Place.BARRACKS, Faction.SOLDIERS);
        helper.startSequence().thenWaitUntil(() -> f.ready(f.layout.posts().size())).thenExecute(() -> {
            f.log(f.people().standing().size() + " en pie, " + f.people().verdict(f.p) + ", peaje " + Garrison.toll(f.cap()));
            f.freeze();
            Stances.enter(f.p, f.cap(), NenTechnique.TEN);
            WorldNpcEntity e = f.face();
            f.cap().setJenny(Garrison.toll(f.cap()) - 1);
            SquadEvents.answer(f.p, e.getId(), "pay");
            check(helper, f.people().stance(f.p) == Stance.STRANGER, "Pasa sin tener bastante");
            f.cap().setJenny(Garrison.toll(f.cap()) + 5);
            int held = f.held();
            SquadEvents.answer(f.p, e.getId(), "rest");
            check(helper, f.cap().getJenny() == Garrison.toll(f.cap()) + 5 && f.held() == held, "Invitan a quien no conocen");
            SquadEvents.answer(f.p, e.getId(), "pay");
            check(helper, f.cap().getJenny() == 5 && f.people().stance(f.p) == Stance.PAID, "Paga y le quedan " + f.cap().getJenny() + ", y es " + f.people().stance(f.p));
        }).thenExecuteAfter(NenConfig.COMMON.groundGrace.get() * 20 + 60, () -> {
            check(helper, f.people().stance(f.p) == Stance.PAID && f.people().standing().stream().allMatch(e -> e.getTarget() == null), "Ha pagado y lo echan");
            f.bye();
        }).thenSucceed();
    }

    /** A uno de los suyos le dan algo una vez, y le ayudan si le pegan. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 600)
    public static void friendsAreHelped(GameTestHelper helper) {
        Field f = new Field(helper, 2, 62, Place.FORTRESS, Faction.FAMILY);
        Zombie[] foe = {null};
        helper.startSequence().thenWaitUntil(() -> f.ready(f.layout.posts().size())).thenExecute(() -> {
            f.log(f.people().standing().size() + " en pie, " + f.people().verdict(f.p));
            f.freeze();
            f.cap().addReputationMafia(NenConfig.COMMON.groundFriend.get() - f.cap().getReputationMafia());
            Stances.enter(f.p, f.cap(), NenTechnique.TEN);
        }).thenExecuteAfter(12, () -> {
            check(helper, f.people().stance(f.p) == Stance.FRIEND, "Con la reputación justa es " + f.people().stance(f.p));
            WorldNpcEntity e = f.face();
            f.p.setHealth(5);
            int held = f.held();
            SquadEvents.answer(f.p, e.getId(), "rest");
            check(helper, f.held() > held && f.p.getHealth() == f.p.getMaxHealth(), "No le dan nada");
            f.p.setHealth(5);
            SquadEvents.answer(f.p, e.getId(), "rest");
            check(helper, f.p.getHealth() == 5, "Le dan dos veces");
            f.p.setHealth(f.p.getMaxHealth());
            foe[0] = Objects.requireNonNull(EntityType.ZOMBIE.create(f.level));
            foe[0].moveTo(f.p.position());
            foe[0].setNoAi(true);
            foe[0].setPersistenceRequired();
            f.level.addFreshEntity(foe[0]);
            f.p.hurt(f.p.damageSources().mobAttack(foe[0]), 1);
        }).thenExecuteAfter(25, () -> {
            check(helper, f.people().standing().stream().anyMatch(e -> e.getTarget() == foe[0]), "Le pegan delante de los suyos y nadie hace nada");
            foe[0].discard();
            f.bye();
        }).thenSucceed();
    }

    /** Un golpe suelto se perdona. Dos seguidos, no. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 400)
    public static void oneBlowIsForgiven(GameTestHelper helper) {
        Field f = new Field(helper, 3, 45, Place.BRIDGE, Faction.FAMILY);
        WorldNpcEntity[] hit = {null};
        helper.startSequence().thenWaitUntil(() -> f.ready(f.layout.posts().size())).thenExecute(() -> {
            f.log(f.people().standing().size() + " en pie, " + f.people().verdict(f.p));
            f.freeze();
            f.cap().setReputationMafia(NenConfig.COMMON.groundFriend.get());
        }).thenExecuteAfter(12, () -> {
            hit[0] = f.people().standing().getFirst();
            hit[0].hurt(f.p.damageSources().playerAttack(f.p), 0.5F);
        }).thenExecuteAfter(30, () -> {
            check(helper, f.people().stance(f.p) == Stance.FRIEND && hit[0].getTarget() == null, "Un golpe sin querer y ya van a por él: " + f.people().stance(f.p));
            hit[0].invulnerableTime = 0;
            hit[0].hurt(f.p.damageSources().playerAttack(f.p), 0.5F);
        }).thenExecuteAfter(2, () -> {
            check(helper, f.people().stance(f.p) == Stance.FOE && hit[0].getTarget() == f.p, "Le pega dos veces y sigue siendo " + f.people().stance(f.p));
            f.bye();
        }).thenSucceed();
    }

    // ── El cofre ──────────────────────────────────────────────────────────────

    /** Con uno mirando, la primera vez no le dejan abrirlo y la segunda se lo lleva, pero ya están a malas. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 400)
    public static void theChestIsTheirs(GameTestHelper helper) {
        Field f = new Field(helper, 4, 45, Place.BARRACKS, Faction.SOLDIERS);
        helper.startSequence().thenWaitUntil(() -> f.ready(f.layout.posts().size())).thenExecute(() -> {
            f.freeze();
            f.cap().addReputationAssociation(NenConfig.COMMON.groundFriend.get());
            Stances.enter(f.p, f.cap(), NenTechnique.TEN);
            f.p.setPos(Vec3.atCenterOf(f.layout.chest()).add(0, 0.6, 0));
            WorldNpcEntity e = f.people().standing().getFirst();
            e.moveTo(f.p.position());
        }).thenExecuteAfter(12, () -> {
            check(helper, f.people().stance(f.p) == Stance.FRIEND, "Con la reputación justa es " + f.people().stance(f.p));
            f.click(f.layout.chest());
            check(helper, f.chest().isEmpty() && f.people().stance(f.p) == Stance.FRIEND, "Abre lo que no es suyo sin que le digan nada");
            f.click(f.layout.chest());
            check(helper, !f.chest().isEmpty() && f.people().stance(f.p) == Stance.FOE, "Insiste, y el cofre está " + (f.chest().isEmpty() ? "vacío" : "lleno") + " y es " + f.people().stance(f.p));
            f.log("robado delante de ellos, " + f.inside() + " Jenny");
            f.p.closeContainer();
            f.bye();
        }).thenSucceed();
    }

    /** A una banda no hay quien le hable. Vencidos todos, el cofre es suyo entero, se sabe, y no vuelven hasta que toque. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 800)
    public static void banditsCanBeBeaten(GameTestHelper helper) {
        Field f = new Field(helper, 5, 45, Place.BRIDGE, Faction.BANDITS);
        int[] known = {0};
        helper.startSequence().thenWaitUntil(() -> f.ready(f.layout.posts().size())).thenExecute(() -> {
            f.log(f.people().standing().size() + " en pie, " + f.people().verdict(f.p));
            check(helper, f.people().stance(f.p) == Stance.FOE, "Una banda lo trata como a " + f.people().stance(f.p));
            f.freeze();
            f.stand(0, 1, -HALF - 24);
        }).thenExecuteAfter(40, () -> {
            check(helper, !f.people().isAlarmed(), "Lo ven en Zetsu desde lejos");
            known[0] = f.cap().getReputationAssociation();
            f.outside();
            for (WorldNpcEntity e : f.people().standing()) f.kill(e);
        }).thenWaitUntil(() -> helper.assertTrue(f.ground.isWon(), "Caen todos y no se gana: quedan " + f.people().standing().size())).thenExecuteAfter(2, () -> {
            check(helper, f.cap().getReputationAssociation() == known[0] + NenConfig.COMMON.groundFame.get(), "Reputación de " + known[0] + " a " + f.cap().getReputationAssociation());
            f.click(f.layout.chest());
            check(helper, !f.chest().isEmpty(), "Ganado, y el cofre está vacío");
            f.log("ganado, " + f.inside() + " Jenny");
            f.p.closeContainer();
            f.ground.clean();
            f.ground = Grounds.open(f.level, f.layout, null, f.p);
        }).thenExecuteAfter(45, () -> {
            check(helper, f.ground.isWon() && f.people().standing().isEmpty(), "Al volver están otra vez");
            f.bye();
        }).thenSucceed();
    }

    // ── Acordarse ─────────────────────────────────────────────────────────────

    /** Al irse no queda nadie; al volver faltan los que cayeron, y lo guardado se lee igual. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 800)
    public static void theyRemember(GameTestHelper helper) {
        Field f = new Field(helper, 6, 45, Place.FORTRESS, Faction.FAMILY);
        int all = f.layout.posts().size();
        helper.startSequence().thenWaitUntil(() -> f.ready(all)).thenExecute(() -> {
            f.freeze();
            f.kill(f.people().standing().getLast());
            f.kill(f.people().standing().getLast());
        }).thenExecuteAfter(3, () -> f.p.setPos(f.p.position().add(0, 0, 400))).thenWaitUntil(() -> helper.assertTrue(f.people().standing().isEmpty(), "Se va y siguen ahí")).thenExecute(() -> {
            var registries = f.level.registryAccess();
            CompoundTag saved = Grounds.of(f.level.getServer()).save(new CompoundTag(), registries), again = Grounds.load(saved, registries).save(new CompoundTag(), registries);
            var places = new HashSet<>(saved.getList("places", Tag.TAG_COMPOUND));
            check(helper, !places.isEmpty() && places.equals(new HashSet<>(again.getList("places", Tag.TAG_COMPOUND))), "Lo guardado no se lee igual: " + saved + " y " + again);
            f.outside();
            f.ground = Grounds.open(f.level, f.layout, null, f.p);
        }).thenWaitUntil(() -> f.ready(all - 2)).thenExecuteAfter(25, () -> {
            check(helper, f.people().standing().size() == all - 2, "Cayeron dos de " + all + " y hay " + f.people().standing().size());
            check(helper, f.people().stance(f.p) == Stance.FOE, "Mató a dos y es " + f.people().stance(f.p));
            f.bye();
        }).thenSucceed();
    }

    // ── El bosque ─────────────────────────────────────────────────────────────

    /** Hay una alfa en la madriguera y bestias alrededor; con la alfa muerta, lo que guardaba es suyo. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 600)
    public static void theDenHasAnAlpha(GameTestHelper helper) {
        Field f = new Field(helper, 7, 45, Place.FOREST, null);
        Herd herd = (Herd) f.ground;
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(herd.standing().size() == f.layout.posts().size(), "Hay " + herd.standing().size() + " de " + f.layout.posts().size())).thenExecute(() -> {
            PathfinderMob alpha = Objects.requireNonNull(herd.alpha());
            herd.standing().forEach(b -> b.setNoAi(true));
            float other = herd.standing().stream().filter(b -> b != alpha).map(LivingEntity::getMaxHealth).max(Float::compare).orElse(0F);
            f.log("alfa " + alpha.getType().toShortString() + " con " + alpha.getMaxHealth() + " de vida, las demás hasta " + other);
            check(helper, other > 0 && other < alpha.getMaxHealth() * 0.6F, "Las corrientes aguantan " + other + " y la alfa " + alpha.getMaxHealth());
            f.kill(alpha);
        }).thenWaitUntil(() -> helper.assertTrue(f.ground.isWon(), "Cae la alfa y no pasa nada")).thenExecute(() -> {
            f.click(f.layout.chest());
            check(helper, !f.chest().isEmpty(), "La madriguera no guarda nada");
            f.log("alfa vencida, " + f.inside() + " Jenny");
            f.p.closeContainer();
            f.bye();
        }).thenSucceed();
    }
}
