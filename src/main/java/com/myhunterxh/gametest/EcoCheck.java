package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.dimension.Nameless;
import com.myhunterxh.dimension.nameless.NamelessShape;
import com.myhunterxh.hunt.alpha.AlphaEntity;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nameless.Echoes;
import com.myhunterxh.nameless.NamelessDebug;
import com.myhunterxh.nameless.NamelessState;
import com.myhunterxh.nameless.NamelessTrip;
import com.myhunterxh.nameless.Rifts;
import com.myhunterxh.nameless.Row;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.InnateAbility;
import com.myhunterxh.nen.innate.InnateBuild;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * El Sin Nombre jugado en un servidor de verdad: que el Primero dé la Brújula, entrar, los ecos a cada hondura, caer y levantarse,
 * las cuatro pruebas de una grieta y la Fila entera. Quien juega es alguien a nivel 100 con netherita y los atributos a 70, en Ten,
 * solo con la espada y sin esquivar nada: juega lo peor que se puede. La Fila la hace además sin haber entrenado, como los
 * combates de {@link BossCheck}. Parte de {@link IslandCheck}.
 */
final class EcoCheck {

    private static final int[] DEPTHS = {1, 5, 10, 20};
    private static final int GROUPS = 4, EACH = 3;
    private static final double RUN = 0.26;
    /** Atributos con los que se llega: a ese nivel no hay puntos para tenerlos todos al máximo. */
    private static final int TRAINED = 70;

    private static Supplier<ServerPlayer> who;
    private static BiConsumer<Boolean, String> expect;

    /** Terreno que se retiene: la prueba va tan deprisa que se descargaría antes de llegar. */
    private static int heldX = Integer.MIN_VALUE, heldZ;
    private static int ticks, swings, had, falls, shield;
    private static float lost, worst;

    private EcoCheck() {}

    private static BooleanSupplier once(Runnable action) {
        return () -> { action.run(); return true; };
    }

    private static BooleanSupplier until(String what, int most, BooleanSupplier done) {
        int[] left = {most};
        return () -> {
            boolean ok = done.getAsBoolean();
            if (!ok && left[0]-- > 0) return false;
            expect.accept(ok, "Sin Nombre: " + what);
            return true;
        };
    }

    private static ServerPlayer p() { return who.get(); }
    private static INenCapability cap() { return NenCapabilityProvider.get(p()); }
    private static NamelessState state() { return cap().nameless(); }
    private static ServerLevel land() { return Objects.requireNonNull(p().server.getLevel(Nameless.DIM)); }

    static void plan(List<BooleanSupplier> steps, Supplier<ServerPlayer> player, BiConsumer<Boolean, String> check) {
        who = player;
        expect = check;
        steps.add(once(EcoCheck::prepare));
        steps.add(until("el Primero no da la Brújula", 1_200, () -> state().hasCompass()));
        steps.add(once(() -> {
            expect.accept(p().getInventory().countItem(ModItems.NAMELESS_COMPASS.get()) == 1, "Sin Nombre: la Brújula no llega a la mano");
            StoryDialogue.clear(p());
            hold(0, 0);
        }));
        steps.add(EcoCheck::isLoaded);
        steps.add(once(EcoCheck::enter));
        for (int depth : DEPTHS) echoes(steps, depth);
        steps.add(once(() -> hold(NamelessDebug.spot(3), 0)));
        steps.add(EcoCheck::isLoaded);
        wild(steps);
        for (Rifts.Trial trial : Rifts.Trial.values()) rift(steps, trial);
        row(steps);
        steps.add(once(EcoCheck::home));
    }

    // ── Llegar ────────────────────────────────────────────────────────────────

    private static void prepare() {
        StoryDialogue.clear(p());
        p().setLastHurtByMob(null);
        cap().innate().setRebirths(NenConfig.COMMON.namelessRebirths.get());
        cap().innate().setBuild(new InnateBuild(InnateAbility.DEVORADOR, new int[] {2, 1, 0}, Set.of(), ElementAffinity.NONE));
        train(TRAINED);
        BossCheck.dress(100, true);
        NamelessTrip.again(p()); // puede que ya se la diera en el cuarto acto, y la mochila se acaba de vaciar
        p().setNoGravity(false);
        BossCheck.settle();
    }

    private static void train(int value) {
        int trained = Math.min(value, NenConfig.COMMON.attrTrainedMax.get());
        for (HunterAttribute a : HunterAttribute.values()) {
            cap().setAttributeEffort(a, HunterAttributes.effortFor(trained));
            cap().setAttributePoints(a, value - trained);
        }
    }

    private static void hold(int x, int z) {
        for (int on = 0; on < 2; on++) {
            if (on == 1) {
                heldX = x >> 4;
                heldZ = z >> 4;
            } else if (heldX == Integer.MIN_VALUE) continue;
            for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) land().setChunkForced(heldX + i, heldZ + j, on == 1);
        }
    }

    /** Aquí el tiempo va tan deprisa que hay que darle un respiro para generar el terreno. */
    private static boolean isLoaded() {
        boolean all = true;
        for (int i = -2; i <= 2 && all; i++) {
            for (int j = -2; j <= 2 && all; j++) all = land().isPositionEntityTicking(new BlockPos((heldX + i) * 16 + 8, 90, (heldZ + j) * 16 + 8));
        }
        if (all) return true;
        try {
            Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return false;
    }

    private static void enter() {
        NamelessTrip.handle(p(), "enter");
        BossCheck.settle();
        expect.accept(Nameless.isHere(p().level()), "Sin Nombre: la Brújula no lleva a ninguna parte");
        double[] at = NamelessShape.ARRIVAL;
        expect.accept(p().position().distanceTo(new Vec3(at[0], at[1], at[2])) < 1, "Sin Nombre: se llega a " + p().position());
        expect.accept(NamelessShape.depthAt(p().getX(), p().getZ()) == 0, "Sin Nombre: la llegada no está a hondura 0");
        BlockPos feet = p().blockPosition();
        expect.accept(land().getBlockState(feet.below()).blocksMotion() && !land().getBlockState(feet).blocksMotion(), "Sin Nombre: en la llegada no se puede estar de pie");
        expect.accept(StoryEncounters.current(p()) == null, "Sin Nombre: hay un combate al llegar");
    }

    // ── Los ecos ──────────────────────────────────────────────────────────────

    /** Cuatro grupos de tres a cada hondura, con los doce que hay, en el suelo llano de la llegada. */
    private static void echoes(List<BooleanSupplier> steps, int depth) {
        int[] time = {0}, blows = {0}, slow = {0}, down = {0};
        float[] took = {0}, most = {0};
        for (int g = 0; g < GROUPS; g++) {
            int group = g;
            steps.add(once(() -> {
                clear();
                BossCheck.dress(100, true);
                arrive();
                for (int i = 0; i < EACH; i++) {
                    Echoes.Kind kind = Echoes.Kind.values()[(group * EACH + i) % Echoes.Kind.values().length];
                    WorldNpcEntity foe = kind.type().spawn(land(), BlockPos.containing(-6 + 6 * i, NamelessShape.ARRIVAL[1], 14), EntitySpawnReason.EVENT);
                    expect.accept(foe != null, "Sin Nombre: no aparece " + kind);
                    if (foe == null) continue;
                    Echoes.make(foe, kind, depth, false);
                    foe.setTarget(p());
                }
                had = state().ash();
                begin();
            }));
            steps.add(() -> {
                if (!fight(4_000)) return false;
                int left = foes().size();
                expect.accept(left == 0, "Sin Nombre: a hondura " + depth + " el grupo " + group + " no cae en " + ticks / 20 + " s, quedan " + left + whereabouts());
                time[0] += ticks;
                blows[0] += swings;
                down[0] += falls;
                took[0] += lost;
                most[0] = Math.max(most[0], worst);
                slow[0] = Math.max(slow[0], ticks);
                expect.accept(state().ash() > had, "Sin Nombre: los ecos no dejan ceniza");
                return true;
            });
        }
        steps.add(once(() -> {
            float whole = p().getMaxHealth();
            MyHunterXH.LOGGER.info("ECO hondura {}: grupos de {} en {} s (el más largo {} s), {} golpes por eco, quitan {} vidas por grupo, el mayor golpe {} %, cae {} veces de un golpe, vida {}, golpe {}", depth, EACH,
                    time[0] / 20 / GROUPS, slow[0] / 20, one(blows[0] / (double) (GROUPS * EACH)), one(took[0] / whole / GROUPS), percent(most[0]), down[0],
                    (int) Echoes.health(Echoes.Kind.DELINCUENTE, depth, false), one(Echoes.attack(Echoes.Kind.DELINCUENTE, depth)));
            expect.accept(most[0] < whole * 0.7F, "Sin Nombre: a hondura " + depth + " un golpe quita " + percent(most[0]) + " %");
            clear();
        }));
    }

    /** Que salgan solos, que caer no quite nada y que la racha se vaya. */
    private static void wild(List<BooleanSupplier> steps) {
        int seconds = NenConfig.COMMON.echoSeconds.get();
        steps.add(once(() -> {
            clear();
            BossCheck.dress(100, true);
            state().setStreak(0);
            NamelessDebug.go(p(), 3);
            BossCheck.settle();
            p().setInvulnerable(true);
            NenConfig.COMMON.echoSeconds.set(1);
        }));
        steps.add(until("no aparecen ecos solos", 1_200, () -> foes().size() >= 2));
        steps.add(once(() -> {
            for (LivingEntity foe : foes()) {
                WorldNpcEntity echo = (WorldNpcEntity) foe;
                expect.accept(NenCapabilityProvider.get(echo).getHunterLevel() == 100, "Sin Nombre: un eco sale a nivel " + NenCapabilityProvider.get(echo).getHunterLevel());
                expect.accept(!echo.shouldBeSaved(), "Sin Nombre: los ecos se guardan con el mundo");
            }
        }));
        steps.add(until("no se llega al tope de ecos", 1_200, () -> {
            int n = foes().size(), most = NenConfig.COMMON.echoMost.get();
            if (n > most) expect.accept(false, "Sin Nombre: hay " + n + " ecos a la vez");
            return n >= most - 1;
        }));
        steps.add(once(() -> {
            NenConfig.COMMON.echoSeconds.set(seconds);
            p().setInvulnerable(false);
            int ash = state().ash(), xp = cap().getHunterXP(), n = foes().size();
            for (LivingEntity foe : foes()) foe.hurtServer(land(), p().damageSources().playerAttack(p()), 100_000);
            expect.accept(state().ash() > ash && state().streak() == n, "Sin Nombre: " + n + " ecos dejan " + (state().ash() - ash) + " de ceniza y racha " + state().streak());
            expect.accept(cap().getHunterXP() == xp, "Sin Nombre: los ecos dan experiencia");
            expect.accept(state().best() >= 3, "Sin Nombre: la hondura no se apunta: " + state().best());
            p().getInventory().add(new net.minecraft.world.item.ItemStack(Items.DIAMOND, 7));
            for (int i = 0; i < 2; i++) { // con la Resistencia alta, el primero deja a uno de vida
                if (state().streak() == 0) break;
                p().invulnerableTime = 0;
                p().hurtServer(land(), p().damageSources().generic(), 100_000);
            }
            expect.accept(p().isAlive() && p().getHealth() >= p().getMaxHealth() - 0.01F, "Sin Nombre: caer allí mata de verdad");
            expect.accept(p().getInventory().countItem(Items.DIAMOND) == 7 && p().getItemBySlot(EquipmentSlot.CHEST).is(Items.NETHERITE_CHESTPLATE), "Sin Nombre: al caer se pierde el inventario");
            expect.accept(state().streak() == 0, "Sin Nombre: la racha sigue tras caer");
            expect.accept(Math.hypot(p().getX(), p().getZ()) < 20, "Sin Nombre: al caer se levanta en " + p().position());
            p().getInventory().clearOrCountMatchingItems(s -> s.is(Items.DIAMOND), -1, p().inventoryMenu.getCraftSlots());
        }));
    }

    // ── Las grietas ───────────────────────────────────────────────────────────

    private static void rift(List<BooleanSupplier> steps, Rifts.Trial trial) {
        NamelessShape.Rift[] at = {null};
        steps.add(once(() -> {
            clear();
            BossCheck.dress(100, true);
            at[0] = NamelessDebug.nearest(p());
            expect.accept(at[0] != null, "Sin Nombre: no hay ninguna grieta cerca");
            if (at[0] != null) hold(at[0].x(), at[0].z());
        }));
        steps.add(EcoCheck::isLoaded);
        steps.add(once(() -> {
            if (at[0] == null) return;
            NamelessShape.Rift r = at[0];
            expect.accept(land().getBlockState(new BlockPos(r.x(), r.floor(), r.z())).is(ModBlocks.ECHO_RIFT.get()), "Sin Nombre: en la grieta " + r + " no está su corazón");
            had = state().ash();
            boolean started = NamelessDebug.rift(p(), trial.id);
            BossCheck.settle();
            expect.accept(started, "Sin Nombre: la prueba " + trial + " no empieza");
            begin();
        }));
        steps.add(() -> {
            if (at[0] == null) return true;
            if (trial == Rifts.Trial.MEMORY ? !bout() : !fight(6_100)) return false;
            MyHunterXH.LOGGER.info("ECO grieta {} a hondura {}: {} s, {} golpes, quita {} vidas, el mayor golpe {} %, cae {} veces de un golpe", trial.id, at[0].depth(), ticks / 20, swings,
                    one(lost / p().getMaxHealth()), percent(worst), falls);
            return true;
        });
        steps.add(until("la grieta " + trial + " no se cierra", 200, () -> at[0] == null || state().isClosed(at[0].id())));
        steps.add(once(() -> {
            if (at[0] == null) return;
            expect.accept(state().anchor(at[0].id()) != null, "Sin Nombre: la grieta " + trial + " no deja ancla");
            expect.accept(state().ash() - had >= 15 + 3 * at[0].depth(), "Sin Nombre: la grieta " + trial + " deja " + (state().ash() - had) + " de ceniza");
            expect.accept(Nameless.isHere(p().level()), "Sin Nombre: tras la prueba " + trial + " no se vuelve");
            following = null;
        }));
    }

    // ── La Fila ───────────────────────────────────────────────────────────────

    private static BossBrain following;
    private static boolean done;

    /** Un combate de jefe hasta que cae, sin contar lo que se celebra. */
    private static boolean bout() {
        BossBrain b = BossArena.brainOf(p().getUUID());
        if (b == null) return done || !BossArena.isInFight(p().getUUID());
        if (b != following) {
            following = b;
            done = false;
            BossDef def = def(b);
            BossCheck.follow(def);
            return false;
        }
        if (done) return true;
        if (!BossArena.isRunning(p().getUUID())) {
            BossCheck.ready();
            return false;
        }
        done = BossCheck.fight(def(b), BossMode.EMPOWERED);
        ticks = BossCheck.time();
        return done;
    }

    private static BossDef def(BossBrain b) {
        return Bosses.ordered().stream().filter(d -> d.type().get() == b.boss.getType()).findFirst().orElseThrow();
    }

    private static void row(List<BooleanSupplier> steps) {
        steps.add(once(() -> {
            clear();
            following = null;
            train(0);
            BossCheck.dress(100, true);
            had = state().ash();
            expect.accept(NamelessDebug.row(p(), Row.Mode.LINE), "La Fila no empieza");
            BossCheck.settle();
        }));
        for (int i = 0; i < Bosses.ordered().size(); i++) {
            int n = i;
            steps.add(EcoCheck::bout);
            steps.add(until("la Fila no sigue tras el " + (n + 1), 300, () -> Row.of(p()) == null || Row.of(p()).isChoosing()));
            steps.add(once(() -> {
                Row row = Row.of(p());
                if (n == Bosses.ordered().size() - 1) {
                    expect.accept(row == null, "La Fila no se acaba en el séptimo");
                    return;
                }
                expect.accept(row != null, "La Fila se corta en el " + (n + 1));
                if (row == null) return;
                var offer = row.view().getList("offer", Tag.TAG_STRING);
                expect.accept(offer.size() == 3, "La Fila ofrece " + offer.size() + " favores");
                expect.accept(row.view().getInt("beaten") == n + 1, "La Fila cuenta mal: " + row.view().getInt("beaten"));
                NamelessTrip.handle(p(), "favor:" + offer.getString(0));
                BossCheck.settle();
            }));
        }
        steps.add(once(() -> {
            int medal = state().medal(Row.Mode.LINE), record = state().record(Row.Mode.LINE);
            MyHunterXH.LOGGER.info("ECO la Fila: {} con la espada y en Ten, medalla {}, {} de ceniza", Row.time(record), medal, state().ash() - had);
            expect.accept(record > 0 && record < 30_000, "La Fila no apunta la marca: " + record);
            expect.accept(state().trophies().size() == Bosses.ordered().size(), "La Fila da " + state().trophies().size() + " trofeos");
            for (var trophy : ModBlocks.TROPHIES.values()) {
                expect.accept(p().getInventory().countItem(trophy.asItem()) == 1, "La Fila no entrega " + trophy.getId());
            }
            expect.accept(!BossArena.isInFight(p().getUUID()) && Nameless.isHere(p().level()), "La Fila no devuelve a donde se estaba");
            // Empezar otra y rendirse en el acto.
            expect.accept(NamelessDebug.row(p(), Row.Mode.TWISTED), "La Fila torcida no empieza");
            expect.accept(Row.of(p()) != null && !Row.of(p()).view().getString("burden").isEmpty(), "La Fila torcida empieza sin carga");
            NamelessTrip.handle(p(), "giveup");
        }));
        steps.add(until("rendirse no saca de la Fila", 200, () -> Row.of(p()) == null && !BossArena.isInFight(p().getUUID()) && Nameless.isHere(p().level())));
    }

    private static void home() {
        clear();
        NamelessTrip.handle(p(), "leave");
        BossCheck.settle();
        expect.accept(!Nameless.isHere(p().level()), "Sin Nombre: no se puede salir");
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) land().setChunkForced(heldX + i, heldZ + j, false);
        heldX = Integer.MIN_VALUE;
    }

    // ── Pelear ────────────────────────────────────────────────────────────────

    private static void arrive() {
        p().teleportTo(land(), NamelessShape.ARRIVAL[0], NamelessShape.ARRIVAL[1], NamelessShape.ARRIVAL[2], Set.of(), 0, 0, false);
        land().getChunkSource().move(p());
    }

    private static void begin() {
        ticks = swings = falls = 0;
        shield = p().invulnerableTime;
        lost = worst = 0;
        p().setHealth(p().getMaxHealth());
    }

    /** Dónde está quien juega y dónde el que queda, para saber por qué no se alcanzan. */
    private static String whereabouts() {
        StringBuilder out = new StringBuilder(": quien juega en ").append(p().position());
        for (LivingEntity foe : foes()) out.append("; ").append(foe.getType().toShortString()).append(" en ").append(foe.position()).append(" con ").append((int) foe.getHealth());
        return out.toString();
    }

    private static void clear() {
        land().getEntitiesOfClass(Mob.class, p().getBoundingBox().inflate(200)).forEach(m -> m.discard());
        p().setLastHurtByMob(null);
    }

    private static List<LivingEntity> foes() {
        return land().getEntitiesOfClass(LivingEntity.class, p().getBoundingBox().inflate(90), e -> e.isAlive() && (Echoes.isEcho(e) || e instanceof AlphaEntity));
    }

    /** Va a por el más cercano y le da cuando la espada está lista. No esquiva nada. Acaba cuando no queda nadie o se pasa el tiempo. */
    private static boolean fight(int most) {
        ServerPlayer p = p();
        ticks++;
        float now = p.getMaxHealth() - p.getHealth();
        // Recién caído se levanta con toda la vida y tres segundos sin que le entre nada: solo por la vida no se notaría.
        if (p.invulnerableTime > 50 && shield <= 50) {
            falls++;
            now = p.getMaxHealth();
        }
        shield = p.invulnerableTime;
        if (now > 0.01F) {
            lost += now;
            worst = Math.max(worst, now);
            p.setHealth(p.getMaxHealth());
        }
        p.getFoodData().setFoodLevel(20);
        for (EquipmentSlot slot : EquipmentSlot.values()) p.getItemBySlot(slot).setDamageValue(0);
        List<LivingEntity> foes = foes();
        boolean trial = StoryEncounters.isFighting(p);
        if (ticks > 5 && !trial && foes.isEmpty() || ticks > most) return true;
        LivingEntity near = null;
        for (LivingEntity foe : foes) if (near == null || foe.distanceTo(p) < near.distanceTo(p)) near = foe;
        Vec3 goal = NamelessDebug.goal(p);
        Vec3 to = goal != null ? goal : near != null ? near.position() : null;
        p.setDeltaMovement(Vec3.ZERO);
        if (to != null) {
            Vec3 way = to.subtract(p.position()).multiply(1, 0, 1);
            // Si entre los dos hay un escalón (alguien encima de una piedra), hay que ir hasta su misma columna.
            double stop = goal != null ? 0.5 : Math.abs(near.getY() - p.getY()) > 2 ? 0 : 2.2, step = Math.min(RUN * p.getSpeed() / 0.1F, way.length() - stop);
            if (step > 0) {
                Vec3 at = p.position().add(way.normalize().scale(step));
                p.setPos(at.x, ground(at), at.z);
            }
        }
        if (near != null && near.distanceTo(p) < 3.4 && p.getAttackStrengthScale(0.5F) >= 0.95F) {
            p.attack(near);
            p.resetAttackStrengthTicker();
            swings++;
        }
        return false;
    }

    private static double ground(Vec3 at) {
        return land().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z));
    }

    private static String one(double n) { return String.format(Locale.ROOT, "%.1f", n); }
    private static String percent(float amount) { return String.format(Locale.ROOT, "%.0f", 100 * amount / p().getMaxHealth()); }
}
