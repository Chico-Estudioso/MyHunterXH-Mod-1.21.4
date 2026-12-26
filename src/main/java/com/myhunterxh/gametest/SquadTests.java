package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.RivalSheet.Verdict;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.GroupAuras;
import com.myhunterxh.nen.system.RivalSheets;
import com.myhunterxh.nen.technique.Stances;
import com.myhunterxh.network.GroupAuraPacket.Group;
import com.myhunterxh.squad.Camp;
import com.myhunterxh.squad.Camps;
import com.myhunterxh.squad.Spoil;
import com.myhunterxh.squad.Spoils;
import com.myhunterxh.squad.SquadKind;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import com.myhunterxh.worldgen.site.CampPlans;
import com.myhunterxh.worldgen.site.SitePen;
import com.myhunterxh.worldgen.site.SiteWalk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Los campamentos: que se monten y se recojan sin dejar rastro, que se pueda entrar sin que te vean, que peleen por turnos y lo que dejan. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SquadTests {

    private static final String FLOOR = "test_floor", BATCH = "squads";
    /** Lejos de las demás pruebas, y unos de otros. */
    private static final int FAR = 6000, APART = 512;

    private SquadTests() {}

    // ── Escenario ─────────────────────────────────────────────────────────────

    /** Un sitio llano para él solo, con su jugador y su campamento. */
    private static final class Field {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos at;
        final ServerPlayer p;
        final Camp camp;

        Field(GameTestHelper helper, int place, int hunter, SquadKind kind) {
            this.helper = helper;
            level = helper.getLevel();
            BlockPos flat = new BlockPos(FAR + place * APART, 0, FAR);
            hold(flat, true);
            level.getChunk(flat);
            at = flat.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, flat.getX(), flat.getZ()) - 1);
            p = HappeningTests.join(helper, hunter);
            NenCapabilityProvider.get(p).setExamCompleted(true);
            stand(0, -60);
            Stances.enter(p, cap(), NenTechnique.ZETSU);
            camp = Camps.summon(p, kind, at, Rotation.values()[place % 4]); // girado de las cuatro maneras
        }

        INenCapability cap() { return NenCapabilityProvider.get(p); }
        void stand(double x, double z) { p.setPos(at.getX() + 0.5 + x, at.getY() + 1, at.getZ() + 0.5 + z); }
        AABB room() { return new AABB(at).inflate(40, 20, 40); }

        void hold(BlockPos c, boolean on) {
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.setChunkForced((c.getX() >> 4) + x, (c.getZ() >> 4) + z, on);
        }

        /** A la vista de quien esté más cerca, sin nada que lo tape. */
        void show() {
            Stances.enter(p, cap(), NenTechnique.TEN);
            WorldNpcEntity e = camp.standing().getFirst();
            Vec3 ahead = e.position().add(Vec3.directionFromRotation(0, e.getYHeadRot()).scale(2.5));
            p.setPos(ahead.x, at.getY() + 1, ahead.z);
        }

        void kill(LivingEntity e) {
            for (int i = 0; i < 40 && e.isAlive(); i++) {
                e.invulnerableTime = 0;
                e.hurt(p.damageSources().playerAttack(p), 100000);
            }
        }

        void bye() {
            Camps.drop(p);
            level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, room()).forEach(e -> e.discard());
            hold(at, false);
            p.server.getPlayerList().remove(p);
        }
    }

    private static void check(GameTestHelper helper, boolean right, String wrong) { if (!right) helper.fail(wrong); }

    // ── Los planos ────────────────────────────────────────────────────────────

    /** Cada campamento usa bloques que existen, cabe en lo que dice ocupar y se llega andando a todos y al cofre. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void campPlansAreSound(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SquadKind kind : SquadKind.values()) for (CampPlans.Cloth cloth : CampPlans.CLOTHS) {
            Map<Long, String> plan = new HashMap<>();
            List<int[]> people = new ArrayList<>();
            List<String> roles = new ArrayList<>();
            int[] chests = new int[2];
            kind.draw(new SitePen(new SitePen.Canvas() {
                @Override
                public void set(int x, int y, int z, String block) {
                    if (Math.abs(x) > kind.reach || Math.abs(z) > kind.reach || y < 0) wrong.add(kind.id + ": " + block + " se sale en " + x + "," + y + "," + z);
                    plan.put(SiteWalk.key(x, y, z), block);
                }

                @Override
                public void npc(int x, int y, int z, String entity, String name, int yaw) {
                    people.add(new int[] {x, y, z});
                    roles.add(entity);
                }

                @Override
                public void chest(int x, int y, int z, String facing, SitePen.Loot loot) {
                    chests[loot == SitePen.Loot.VEILED ? 1 : 0]++;
                    set(x, y, z, "chest[facing=" + facing + "]");
                }
            }), (x, z) -> { }, cloth);
            plan.values().stream().distinct().forEach(block -> {
                try {
                    IslandSitePiece.state(block);
                } catch (IllegalArgumentException e) {
                    wrong.add(kind.id + ": " + block);
                }
            });
            if (people.size() != kind.most) wrong.add(kind.id + ": hay sitio para " + people.size() + " y son hasta " + kind.most);
            if (roles.stream().filter("walk"::equals).count() < kind.most - kind.least) wrong.add(kind.id + ": no hay bastantes que den vueltas");
            if (roles.contains("lead") != kind.isLed()) wrong.add(kind.id + ": quien manda no cuadra");
            if (chests[0] != 1 || chests[1] != (kind.isLed() ? 1 : 0)) wrong.add(kind.id + ": cofres " + chests[0] + " y escondidos " + chests[1]);
            wrong.addAll(SiteWalk.check(kind.id, kind.reach, false, null, plan, people));
        }
        check(helper, wrong.isEmpty(), wrong.size() + " cosas mal: " + wrong.stream().distinct().limit(12).toList());
        helper.succeed();
    }

    /** Para una misma partida, siempre en los mismos sitios; y ninguno más grande de lo que toca a quien lo encuentra. */
    @GameTest(template = FLOOR)
    public static void campsAreWhereTheyAre(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Map<SquadKind, Integer> seen = new HashMap<>();
        int all = 0, cells = 0;
        for (int x = -20; x < 20; x++) for (int z = -20; z < 20; z++) {
            cells++;
            String one = Camps.peek(level, x, z, 7, 5), two = Camps.peek(level, x, z, 7, 5), novice = Camps.peek(level, x, z, 7, 0);
            check(helper, one.equals(two), "En " + x + "," + z + " cambia de sitio: " + one + " y " + two);
            if (one.isEmpty()) continue;
            all++;
            seen.merge(SquadKind.byId(one.split(" ")[0]), 1, Integer::sum);
            check(helper, novice.startsWith(SquadKind.DETAIL.id), "A quien empieza le sale " + novice);
        }
        double share = all / (double) cells, want = NenConfig.COMMON.squadChance.get();
        check(helper, Math.abs(share - want) < 0.08, "Hay en " + share + " de los cuadros y tocaba en " + want);
        check(helper, seen.size() == SquadKind.values().length, "No salen todos los tamaños: " + seen);
        MyHunterXH.LOGGER.info("ESCUADRON reparto: {} de {} cuadros, {}", all, cells, seen);
        helper.succeed();
    }

    // ── Montarlo y recogerlo ──────────────────────────────────────────────────

    /** Al acercarse está; al irse no queda ni un bloque ni nadie. Y quien ha caído no vuelve. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 400)
    public static void campLeavesNoTrace(GameTestHelper helper) {
        Field f = new Field(helper, 0, 45, SquadKind.COMPANY);
        Map<BlockPos, BlockState> before = new HashMap<>();
        BlockPos.betweenClosed(f.at.offset(-20, -3, -20), f.at.offset(20, 10, 20)).forEach(b -> before.put(b.immutable(), f.level.getBlockState(b)));
        int[] people = {0};
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(f.camp.isHere(), "No se monta")).thenExecuteAfter(2, () -> {
            people[0] = f.camp.standing().size();
            check(helper, people[0] >= SquadKind.COMPANY.least && people[0] <= SquadKind.COMPANY.most, "Hay " + people[0]);
            check(helper, f.camp.chest() != null && f.level.getBlockState(f.camp.chest()).is(Blocks.CHEST), "Sin cofre");
            check(helper, f.camp.standing().stream().filter(e -> e.hasCustomName()).count() == 1, "No hay nadie al mando, o hay más de uno");
            check(helper, before.entrySet().stream().filter(e -> f.level.getBlockState(e.getKey()) != e.getValue()).count() > 500, "Casi no ha puesto bloques");
            // Si se guardara el mundo así, al volver no entran: su campamento ya no existe.
            WorldNpcEntity one = f.camp.standing().getFirst();
            check(helper, NeoForge.EVENT_BUS.post(new EntityJoinLevelEvent(one, f.level, true)).isCanceled(), "Alguien de un campamento vuelve del disco");
            f.kill(f.camp.standing().stream().filter(e -> !e.hasCustomName()).findFirst().orElseThrow());
            f.stand(0, -200);
        }).thenWaitUntil(() -> helper.assertTrue(!f.camp.isHere(), "No se recoge")).thenExecuteAfter(1, () -> {
            List<String> left = before.entrySet().stream().filter(e -> f.level.getBlockState(e.getKey()) != e.getValue()).map(e -> e.getKey().toShortString() + " " + f.level.getBlockState(e.getKey())).toList();
            check(helper, left.isEmpty(), "Quedan " + left.size() + " bloques: " + left.stream().limit(6).toList());
            check(helper, f.level.getEntitiesOfClass(WorldNpcEntity.class, f.room()).stream().noneMatch(e -> e.isAlive()), "Queda alguien");
            f.stand(0, -60);
        }).thenWaitUntil(() -> helper.assertTrue(f.camp.isHere(), "No se vuelve a montar")).thenExecute(() -> {
            check(helper, f.camp.standing().size() == people[0] - 1, "Eran " + people[0] + ", ha caído uno y hay " + f.camp.standing().size());
            f.bye();
        }).thenSucceed();
    }

    // ── Que no te vean ────────────────────────────────────────────────────────

    /** Desde lejos y en Zetsu, cada cual sigue a lo suyo. Delante de uno, da la voz, pero le cuesta un momento. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 600)
    public static void nobodyKnowsUntilTheyShout(GameTestHelper helper) {
        Field f = new Field(helper, 1, 45, SquadKind.SQUAD);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(f.camp.isHere(), "No se monta")).thenExecute(() -> f.stand(0, -22)).thenExecuteAfter(80, () -> {
            check(helper, !f.camp.isAlarmed() && f.camp.standing().stream().allMatch(e -> e.getTarget() == null), "Lo ven en Zetsu a veinte bloques");
            for (WorldNpcEntity e : f.camp.standing()) check(helper, e.distanceToSqr(Vec3.atCenterOf(f.at)) < 20 * 20, "Alguien se ha ido del campamento");
            f.show();
        }).thenExecuteAfter(12, () -> {
            check(helper, f.camp.standing().stream().anyMatch(e -> e.getTarget() == f.p), "Nadie se fija en quien tiene delante");
            check(helper, !f.camp.isAlarmed(), "Dan la voz al instante");
        }).thenWaitUntil(() -> helper.assertTrue(f.camp.isAlarmed(), "No dan la voz")).thenExecuteAfter(25, () -> {
            f.p.setHealth(f.p.getMaxHealth());
            List<WorldNpcEntity> on = f.camp.standing().stream().filter(e -> e.getTarget() == f.p).toList();
            check(helper, on.size() > 4, "Con la voz dada solo van " + on.size());
            long strike = on.stream().filter(e -> !f.camp.waits(e)).count();
            int most = NenConfig.COMMON.squadClose.get() + NenConfig.COMMON.squadRanged.get() + 1; // y quien dispara desde arriba
            check(helper, strike > 0 && strike <= most, "Atacan " + strike + " a la vez y caben " + most);
            f.bye();
        }).thenSucceed();
    }

    /** Tumbar a uno por la espalda sin que nadie lo vea no despierta al resto. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 400)
    public static void theyFallOneByOne(GameTestHelper helper) {
        Field f = new Field(helper, 2, 45, SquadKind.DETAIL);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(f.camp.isHere(), "No se monta")).thenExecute(() -> {
            WorldNpcEntity far = f.camp.standing().getLast();
            for (WorldNpcEntity e : f.camp.standing()) if (e != far) e.setNoAi(true);
            far.moveTo(f.at.getX() + 0.5, f.at.getY() + 1, f.at.getZ() - 24.5);
            f.stand(0, -26);
            f.kill(far);
        }).thenExecuteAfter(NenConfig.COMMON.squadShout.get() + 20, () -> {
            check(helper, !f.camp.isAlarmed(), "Se enteran de quien ha caído lejos y sin que nadie mirara");
            f.bye();
        }).thenSucceed();
    }

    // ── Lo que dejan ──────────────────────────────────────────────────────────

    /** El cofre se llena al abrirlo: sin vencerlos, con la mitad. Y lo que quede dentro no se lo lleva nadie. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 400)
    public static void chestCanBeStolen(GameTestHelper helper) {
        Field f = new Field(helper, 3, 30, SquadKind.SQUAD);
        BlockPos[] chest = {null};
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(f.camp.isHere(), "No se monta")).thenExecute(() -> {
            chest[0] = f.camp.chest();
            ChestBlockEntity box = (ChestBlockEntity) f.level.getBlockEntity(chest[0]);
            check(helper, box != null && box.isEmpty(), "El cofre ya está lleno antes de abrirlo");
            f.p.gameMode.useItemOn(f.p, f.level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(chest[0]), Direction.UP, chest[0], false));
            check(helper, !box.isEmpty(), "Al abrirlo no hay nada");
            f.p.closeContainer();
            f.stand(0, -200);
        }).thenWaitUntil(() -> helper.assertTrue(!f.camp.isHere(), "No se recoge")).thenExecuteAfter(1, () -> {
            check(helper, f.level.getBlockEntity(chest[0]) instanceof ChestBlockEntity box && !box.isEmpty(), "Se llevan un cofre con cosas dentro");
            f.level.removeBlockEntity(chest[0]);
            f.level.removeBlock(chest[0], false);
            f.bye();
        }).thenSucceed();
    }

    /** Al caer quien manda, los heridos se rinden. Vencidos todos, el cofre es tuyo, se habla bien de ti y ahí no vuelve a haber nadie. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 600)
    public static void companyFallsWithItsChief(GameTestHelper helper) {
        Field f = new Field(helper, 4, 45, SquadKind.COMPANY);
        int[] before = {0};
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(f.camp.isHere(), "No se monta")).thenExecuteAfter(2, () -> {
            f.camp.standing().forEach(e -> e.setNoAi(true));
            WorldNpcEntity chief = f.camp.standing().stream().filter(e -> e.hasCustomName()).findFirst().orElseThrow();
            List<WorldNpcEntity> others = f.camp.standing().stream().filter(e -> e != chief).toList();
            others.stream().limit(3).forEach(e -> e.setHealth(e.getMaxHealth() * 0.3F));
            before[0] = f.camp.standing().size();
            check(helper, f.camp.isLed(), "Nadie manda");
            f.kill(chief);
        }).thenExecuteAfter(3, () -> {
            check(helper, !f.camp.isLed(), "Sigue mandando");
            check(helper, f.camp.standing().size() == before[0] - 4, "Eran " + before[0] + ", cae quien manda con tres heridos y quedan " + f.camp.standing().size());
            check(helper, !f.camp.isWon(), "Se da por ganado con gente en pie");
            List.copyOf(f.camp.standing()).forEach(f::kill);
        }).thenExecuteAfter(3, () -> {
            check(helper, f.camp.isWon(), "No se da por ganado");
            check(helper, f.cap().talk().word(f.level.getGameTime()) == com.myhunterxh.happening.Talk.Word.GOOD, "No se habla de quien vence a una compañía");
            // Lo escondido: sin Gyo no aparece; con Gyo, al arrimarse.
            BlockPos hidden = f.camp.veiled();
            check(helper, hidden != null && !f.level.getBlockState(hidden).is(Blocks.CHEST), "Lo escondido está a la vista");
            f.p.setPos(hidden.getX() + 0.5, hidden.getY(), hidden.getZ() - 0.8);
        }).thenExecuteAfter(15, () -> {
            check(helper, !f.level.getBlockState(f.camp.veiled()).is(Blocks.CHEST), "Aparece sin mirar con Gyo");
            Stances.enter(f.p, f.cap(), NenTechnique.TEN);
            f.cap().setGyoActiveTicks(100);
        }).thenExecuteAfter(15, () -> {
            check(helper, f.level.getBlockEntity(f.camp.veiled()) instanceof ChestBlockEntity box && !box.isEmpty(), "Con Gyo no aparece lo escondido");
            f.level.removeBlockEntity(f.camp.veiled());
            f.level.removeBlock(f.camp.veiled(), false);
            f.bye();
        }).thenSucceed();
    }

    /** Lo reñido paga más que lo fácil, y ningún cofre pasa de lo que ya se consigue de otras maneras. */
    @GameTest(template = FLOOR)
    public static void spoilsFollowTheDanger(GameTestHelper helper) {
        ServerPlayer p = HappeningTests.join(helper, 45);
        INenCapability cap = NenCapabilityProvider.get(p);
        for (Spoil spoil : Spoil.values()) {
            double[] coins = new double[2];
            int times = 300;
            for (int hard = 0; hard < 2; hard++) for (int i = 0; i < times; i++) {
                List<ItemStack> all = Spoils.roll(spoil, Camp.worth(hard == 0 ? Verdict.PAN_COMIDO : Verdict.HUYE), cap, RandomSource.create(i));
                check(helper, !all.isEmpty() && all.size() <= 8 && all.stream().noneMatch(s -> s.isEmpty() || s.getCount() > s.getMaxStackSize()), spoil + ": " + all);
                for (ItemStack s : all) if (s.is(com.myhunterxh.common.registry.ModItems.JENNY.get())) coins[hard] += s.getCount() / (double) times;
            }
            MyHunterXH.LOGGER.info("ESCUADRON botin {} a nivel 45: {} monedas si es Pan comido, {} si es Huye", spoil, Math.round(coins[0]), Math.round(coins[1]));
            check(helper, spoil == Spoil.VEILED || coins[1] > coins[0] * 2, spoil + " paga casi igual: " + coins[0] + " y " + coins[1]);
        }
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    // ── El aura del grupo ─────────────────────────────────────────────────────

    /** Con el Gyo, un campamento es una sola aura. Uno suelto no cuenta, y quien ya puede con todos lo ve verde. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 400)
    public static void aGroupIsOneAura(GameTestHelper helper) {
        Field f = new Field(helper, 5, 45, SquadKind.SQUAD);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(f.camp.isHere(), "No se monta")).thenExecuteAfter(2, () -> {
            List<Group> seen = GroupAuras.around(f.p);
            check(helper, seen.size() == 1 && seen.getFirst().count() == f.camp.standing().size(), "Ve " + seen + " y son " + f.camp.standing().size());
            Group g = seen.getFirst();
            check(helper, Math.hypot(g.x() - f.at.getX(), g.z() - f.at.getZ()) < 6 && g.radius() < 16, "Descolocada: " + g);
            check(helper, g.verdict() == f.camp.verdict(f.p), "El color no es el del grupo");
            double all = RivalSheets.groupRatio(f.p, f.camp.standing(), false), few = RivalSheets.groupRatio(f.p, f.camp.standing().subList(0, 3), false);
            check(helper, all > few, "Más gente no es más difícil: " + few + " y " + all);
            f.camp.standing().stream().skip(2).toList().forEach(f::kill);
        }).thenExecuteAfter(2, () -> {
            check(helper, GroupAuras.around(f.p).isEmpty(), "Dos no son un grupo");
            f.bye();
        }).thenSucceed();
    }

    // ── Medirlo ───────────────────────────────────────────────────────────────

    /** Una pelea de verdad: va a por el más cercano y pega como quien sabe, sin esquivar, sin Hatsus y sin curarse. */
    private static final class Fight {
        final Field f;
        final int hunter;
        Verdict verdict = Verdict.HUYE;
        double lost, ratio;
        int time, people;
        boolean on, done;

        Fight(GameTestHelper helper, int place, int hunter, SquadKind kind) {
            f = new Field(helper, place, hunter, kind);
            this.hunter = hunter;
        }

        void tick() {
            if (done || !f.camp.isHere()) return;
            if (!on) {
                on = true;
                verdict = f.camp.verdict(f.p);
                ratio = RivalSheets.groupRatio(f.p, f.camp.standing(), false);
                people = f.camp.standing().size();
                f.show();
            }
            time++;
            f.p.doTick();
            // Al ir en línea recta atraviesa la empalizada: eso no cuenta.
            if (f.p.getLastDamageSource() != null && f.p.getLastDamageSource().getEntity() instanceof WorldNpcEntity) lost += Math.max(0, f.p.getMaxHealth() - f.p.getHealth()) / f.p.getMaxHealth();
            f.p.setHealth(f.p.getMaxHealth());
            f.p.getFoodData().setFoodLevel(18); // sin regenerar de más
            WorldNpcEntity next = f.camp.standing().stream().min(Comparator.comparingDouble(f.p::distanceToSqr)).orElse(null);
            if (next == null || f.camp.isWon()) {
                done = true;
                return;
            }
            Vec3 to = next.position().subtract(f.p.position()).multiply(1, 0, 1);
            if (to.length() > 2.5) f.p.setPos(f.p.position().add(to.normalize().scale(0.25)));
            if (time % 14 != 0 || to.length() > 3.5) return;
            next.invulnerableTime = 0;
            next.hurt(f.p.damageSources().playerAttack(f.p), (float) f.p.getAttributeValue(Attributes.ATTACK_DAMAGE));
        }

        String line() {
            return String.format(Locale.ROOT, "ESCUADRON %s nivel %d: son %d, %s (%.2f), dura %d s y le quitan %d %% de la vida en total",
                    f.camp.kind().id, hunter, people, verdict, ratio, time / 20, Math.round(lost * 100));
        }
    }

    /** Lo que cuesta cada tamaño a quien se lo encuentra por primera vez y a quien vuelve más fuerte. Mirar estas líneas antes de tocar un número. */
    @GameTest(template = FLOOR, batch = BATCH, timeoutTicks = 4000)
    public static void campsAreBeatable(GameTestHelper helper) {
        List<Fight> all = List.of(new Fight(helper, 6, 12, SquadKind.DETAIL), new Fight(helper, 7, 30, SquadKind.DETAIL), new Fight(helper, 8, 23, SquadKind.SQUAD),
                new Fight(helper, 9, 45, SquadKind.SQUAD), new Fight(helper, 10, 39, SquadKind.COMPANY), new Fight(helper, 11, 80, SquadKind.COMPANY));
        helper.onEachTick(() -> all.forEach(Fight::tick));
        helper.succeedWhen(() -> {
            if (helper.getTick() > 3900) all.stream().filter(x -> !x.done).forEach(x -> MyHunterXH.LOGGER.warn("{} SIN ACABAR, quedan {}", x.line(), x.f.camp.standing().stream().map(e -> e.getType().toShortString() + " " + e.position()).toList()));
            helper.assertTrue(all.stream().allMatch(x -> x.done), "Alguna pelea no se acaba");
            all.forEach(x -> MyHunterXH.LOGGER.info(x.line()));
            all.forEach(x -> x.f.bye());
        });
    }
}
