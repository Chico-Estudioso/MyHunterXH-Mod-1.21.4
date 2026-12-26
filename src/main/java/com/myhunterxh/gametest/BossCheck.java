package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.boss.fight.BossBrain.State;
import com.myhunterxh.boss.fight.Move;
import com.myhunterxh.card.CardUse;
import com.myhunterxh.card.Cards;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.hatsu.HatsuImpact;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.in.Prick;
import com.myhunterxh.nen.in.Unseen;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.EnHandler;
import com.myhunterxh.nen.technique.GyoHandler;
import com.myhunterxh.nen.technique.Stances;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Pelea de verdad con los siete jefes. Primero se queda quieto delante de cada ataque para medir cuánto quita; después juega
 * el combate entero como una persona: tarda en reaccionar, corre lo que corre un jugador y pega con espada en Ten. Así se ve
 * si se puede ganar, cuánto dura y qué sale en {@code BALANCE.md} §6.
 */
final class BossCheck {

    interface Expect { void that(boolean ok, String text); }

    /** Nivel con el que llega cada jugador a cada jefe siguiendo la historia. */
    private static final int[] LEVELS = {39, 42, 45, 47, 49, 52, 55};
    /** Y al volver a por ellos a Pórpora, ya vencido Meruem. */
    private static final int[] EMPOWERED_LEVELS = {64, 66, 68, 70, 72, 74, 76};
    /** Ticks que tarda en reaccionar a un aviso (0,35 s) y bloques por tick corriendo. */
    private static final int REACT = 7;
    private static final double RUN = 0.27;
    /** Ticks como mucho por combate: cinco minutos. */
    private static final int LIMIT = 6_000;

    private static Supplier<ServerPlayer> who;
    private static Expect expect;

    // Combate en curso
    private static Vec3 home;
    private static Vec3 knock = Vec3.ZERO;
    /** Por qué lado rodea los obstáculos: 1 o -1. */
    private static int hand = 1;
    /** Lado por el que bordea lo marcado, aparte del de los pilares: si fuera el mismo, uno le daría la vuelta al otro. */
    private static int bend = 1;
    /** Por dónde ha decidido salir de una zona marcada. */
    private static Vec3 exit;
    private static int ticks, moveAt, moveTicks, tries;
    private static float lost, worst, total;
    private static int hits, swings, staggers, cards, book, knownFor;
    private static Map<BlockPos, BlockState> built = Map.of();
    private static State before;
    /** Cuánto quita cada golpe suyo según cómo pille al jefe. */
    private static final Map<String, double[]> blows = new java.util.TreeMap<>();
    private static final java.util.Set<String> strangers = new java.util.TreeSet<>();
    private static List<Move> moves = List.of();
    /** Por ataque: veces que lo pilla dentro, veces que no había tiempo de salir y golpes que da. */
    private static final Map<String, int[]> tally = new java.util.TreeMap<>();
    /** Lo que ha quitado la espada por tick en cada combate jugado, en partes de la vida del jefe. */
    private static final Map<String, Double> SWORD = new HashMap<>();
    private static BossBrain.Threat lastSeen;
    private static int spent;
    /** Veces que ha encendido el Gyo al notar que le escondían algo. */
    private static int looks;
    /** Golpes escondidos que lleva, y los que le han dado sin nada a la vista donde estaba. */
    private static int veils, blind;
    /** Ticks que lleva con el En, que enciende cuando el Gyo está recargando. */
    private static int open;
    /** Último tick propio del jefe y cuántos lleva peleando sin que Minecraft lo mueva: sus golpes no contarían. */
    private static int bossTick, frozen;

    private BossCheck() {}

    static void plan(List<BooleanSupplier> steps, Supplier<ServerPlayer> player, Expect check) {
        who = player;
        expect = check;
        List<BossDef> defs = Bosses.ordered();
        for (int i = 0; i < defs.size(); i++) {
            BossDef def = defs.get(i);
            int level = LEVELS[i];
            steps.add(once(() -> { dress(level, false); begin(def, BossMode.NORMAL); }));
            steps.add(BossCheck::ready);
            steps.add(once(() -> solid(def)));
            steps.add(wait(30));
            steps.add(once(() -> whole(def)));
            steps.add(() -> stand(def));
            steps.add(once(() -> stances(def, BossMode.NORMAL)));
            steps.add(once(() -> BossArena.forfeit(p())));
            steps.add(wait(5));
            steps.add(once(() -> back(def, false)));
            steps.add(once(() -> { dress(level, false); begin(def, BossMode.NORMAL); }));
            steps.add(BossCheck::ready);
            steps.add(() -> fight(def, BossMode.NORMAL));
            steps.add(wait(70));
            steps.add(once(() -> back(def, true)));
        }
        for (int i = 0; i < defs.size(); i++) {
            BossDef def = defs.get(i);
            int level = EMPOWERED_LEVELS[i];
            steps.add(once(() -> { dress(level, true); begin(def, BossMode.EMPOWERED); }));
            steps.add(BossCheck::ready);
            steps.add(() -> fight(def, BossMode.EMPOWERED));
            steps.add(wait(70));
        }
    }

    static BooleanSupplier once(Runnable action) {
        return () -> { action.run(); return true; };
    }

    static BooleanSupplier wait(int n) {
        int[] left = {n};
        return () -> {
            settle();
            return left[0]-- <= 0;
        };
    }

    private static ServerPlayer p() { return who.get(); }

    /** Lo que hace el juego de verdad cuando el cliente avisa de que ya ha cargado. */
    static void settle() {
        p().hasChangedDimension();
        MockPlayers.ready(p());
    }

    static void dress(int level, boolean netherite) {
        ServerPlayer p = p();
        p.server.setDifficulty(Difficulty.NORMAL, true); // en Fácil quitarían la mitad
        p.setGameMode(GameType.SURVIVAL);
        p.setInvulnerable(false);
        p.removeAllEffects();
        p.getInventory().clearContent();
        Item[] gear = netherite
                ? new Item[] {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.NETHERITE_SWORD}
                : new Item[] {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.DIAMOND_SWORD};
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        for (int i = 0; i < gear.length; i++) p.setItemSlot(slots[i], new ItemStack(gear[i]));
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setHunterXP(NenProgression.xpForLevel(level));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        cap.setNenActivated(true);
        Stances.enter(p, cap, NenTechnique.TEN);
        HunterAttributes.apply(p, cap);
        p.setHealth(p.getMaxHealth());
    }

    /** Nivel con el que se llega a ese combate. */
    static int level(BossDef def, BossMode mode) { return (mode == BossMode.NORMAL ? LEVELS : EMPOWERED_LEVELS)[Bosses.ordered().indexOf(def)]; }

    /** Lo que quita solo la espada en ese rato, de media en todo el combate. Cuenta también lo que el jefe se cura y hay que volver a quitarle, como Neferpitou. */
    static double sword(BossDef def, BossMode mode, int time) { return time * SWORD.getOrDefault(def.id() + mode, 1.0 / LIMIT); }

    static void begin(BossDef def, BossMode mode) {
        ServerPlayer p = p();
        home = p.position();
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.getDefeatedBosses().clear();
        expect.that(BossArena.start(p, def, mode), def.id() + ": el combate no empieza");
        BossArena.paidWith(p, Cards.bossCardId(def.id()));
        cards = cap.getCardCount(Cards.bossCardId(def.id()));
        book = size(cap);
        follow(def);
    }

    /** Lo que ha durado el último combate, en ticks. */
    static int time() { return ticks; }

    /** Empieza a contar un combate que ha empezado otro. */
    static void follow(BossDef def) {
        ServerPlayer p = p();
        settle();
        p.serverLevel().getChunkSource().move(p);
        knock = Vec3.ZERO;
        exit = null;
        ticks = moveAt = moveTicks = tries = hits = swings = staggers = knownFor = 0;
        lost = worst = total = 0;
        tally.clear();
        blows.clear();
        lastSeen = null;
        spent = frozen = looks = veils = blind = 0;
        bossTick = -1;
        before = State.INTRO;
        BossBrain brain = brain();
        moves = brain == null ? List.of() : List.copyOf(brain.kit.moves());
    }

    /** El combate espera al terreno, y aquí el tiempo va tan deprisa que hay que darle un respiro para generarlo. */
    static boolean ready() {
        if (brain() == null || BossArena.isRunning(p().getUUID())) return true;
        try {
            Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return false;
    }

    private static BossBrain brain() { return BossArena.brainOf(p().getUUID()); }

    /** Lo que ha perdido desde la última vez, y otra vez a tope para que no muera midiendo. */
    private static float bleed() {
        ServerPlayer p = p();
        float now = p.getMaxHealth() - p.getHealth();
        p.setHealth(p.getMaxHealth());
        if (now > 0.01F) {
            hits++;
            worst = Math.max(worst, now);
        }
        lost += now;
        total += now;
        return now;
    }

    // ── Quieto ────────────────────────────────────────────────────────────────

    /** Cada ataque, uno a uno, contra alguien que no se mueve. */
    private static boolean stand(BossDef def) {
        BossBrain b = brain();
        if (b == null) {
            expect.that(false, def.id() + ": el combate se corta solo");
            return true;
        }
        ServerPlayer p = p();
        p.setDeltaMovement(Vec3.ZERO);
        p.getFoodData().setFoodLevel(20);
        if (ticks == 0) {
            // De lo que no ve venir se cubre peor. A Neferpitou no se le esconde nada.
            INenCapability his = NenCapabilityProvider.get(b.boss);
            float open = Stances.defense(b.boss, his);
            float[] hidden = {0};
            Unseen.by(p, () -> hidden[0] = Stances.defense(b.boss, his));
            boolean sees = def.id().equals("neferpitou");
            expect.that(sees ? hidden[0] == open : hidden[0] < open, def.id() + ": a la vista aguanta " + open + " y de lo escondido " + hidden[0]);
        }
        if (ticks++ < 3 || moveAt >= moves.size()) return moveAt >= moves.size();
        Move m = moves.get(moveAt);
        if (moveTicks == 0) {
            lost = worst = 0;
            hits = 0;
            // Si no le toca, prueba desde más lejos: la supernova de Meruem no alcanza a quien está pegado a él.
            double d = Math.min(13.0, Math.max(m.min + 1.0, Math.min(3.0, m.max)) + tries % 3 * 2.0);
            Vec3 c = b.arena.center();
            b.boss.setHealth(b.boss.getMaxHealth());
            b.boss.setPos(c.add(0, 0, -d / 2));
            p.setPos(c.add(0, 0, d / 2));
            p.invulnerableTime = 0;
            b.face(b.yawToPlayer());
            expect.that(b.force(m.id), def.id() + ": no existe " + m.id);
        }
        bleed();
        moveTicks++;
        boolean ended = b.current() == m && (b.state() == State.IDLE || b.state() == State.STAGGER);
        if (!ended && moveTicks < 260) return false;
        expect.that(ended, def.id() + ": " + m.id + " no termina");
        MyHunterXH.LOGGER.info("JEFE {} {} quieto: {} golpes, el mayor {} %, en total {} %", def.id(), m.id, hits, percent(worst), percent(lost));
        expect.that(worst < p.getMaxHealth() * 0.62F, def.id() + ": " + m.id + " quita de un golpe " + percent(worst) + " %");
        // El amago pega por delante o por detrás: puede tocar el lado bueno. Y hay ataques con el hueco al lado del jefe.
        if (hits == 0 && ++tries < 20 && !HARMLESS.contains(m.id)) {
            moveTicks = 0;
            return false;
        }
        expect.that(hits > 0 || HARMLESS.contains(m.id), def.id() + ": " + m.id + " no le da a quien está quieto");
        moveAt++;
        moveTicks = tries = 0;
        return false;
    }

    /** Los que no hacen daño por sí mismos. */
    private static final List<String> HARMLESS = List.of("read_stance", "doctor_blythe", "puppets", "decoys");

    private static String percent(float amount) {
        return String.format(Locale.ROOT, "%.0f", 100 * amount / p().getMaxHealth());
    }

    /** El mismo golpe fuerte en cada postura. */
    private static void stances(BossDef def, BossMode mode) {
        ServerPlayer p = p();
        INenCapability cap = NenCapabilityProvider.get(p);
        BossBrain b = brain();
        if (b == null) return;
        float[] took = new float[3];
        NenTechnique[] stance = {NenTechnique.KEN, NenTechnique.TEN, NenTechnique.REN};
        for (int i = 0; i < 3; i++) {
            Stances.enter(p, cap, stance[i]);
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
            b.hit(2.0, true);
            took[i] = p.getMaxHealth() - p.getHealth();
        }
        Stances.enter(p, cap, NenTechnique.TEN);
        p.setHealth(p.getMaxHealth());
        MyHunterXH.LOGGER.info("JEFE {} golpe fuerte: Ken {} %, Ten {} %, Ren {} %, con {} de vida", def.id(),
                percent(took[0]), percent(took[1]), percent(took[2]), (int) p.getMaxHealth());
        // Ten y Ren aguantan lo mismo; entre un golpe y otro la Resistencia se entrena un poco, de ahí el margen.
        expect.that(took[0] > 0 && took[0] < took[1] * 0.7F && Math.abs(took[1] - took[2]) < p.getMaxHealth() * 0.03F,
                def.id() + ": Ken no aguanta más que Ten");
        expect.that(took[1] < p.getMaxHealth() * 0.6F, def.id() + ": un golpe fuerte quita " + percent(took[1]) + " %");
    }

    private static void back(BossDef def, boolean won) {
        ServerPlayer p = p();
        INenCapability cap = NenCapabilityProvider.get(p);
        expect.that(!BossArena.isInFight(p.getUUID()), def.id() + ": el combate no se cierra");
        expect.that(p.position().distanceTo(home) < 2, def.id() + ": no vuelve a donde estaba");
        expect.that(p.getHealth() >= p.getMaxHealth() - 0.01F || won, def.id() + ": perder no cura");
        expect.that(cap.hasDefeatedBoss(def.id()) == won, def.id() + ": la victoria no se guarda bien");
        int back = cap.getCardCount(Cards.bossCardId(def.id())) - cards;
        int prize = size(cap) - book - back, due = won ? NenConfig.COMMON.cardBossReward.get() : 0;
        expect.that(prize == due, def.id() + ": da " + prize + " cartas y deberían ser " + due);
        expect.that(back == (won ? 0 : 1), def.id() + ": al " + (won ? "ganar" : "perder") + " se devuelven " + back + " cartas");
    }

    private static int size(INenCapability cap) {
        return cap.getOwnedCards().values().stream().mapToInt(Integer::intValue).sum();
    }

    // ── Jugando ───────────────────────────────────────────────────────────────

    /** El combate entero. Si se le acaba la vida, cuenta una vida gastada y sigue. */
    static boolean fight(BossDef def, BossMode mode) {
        ServerPlayer p = p();
        BossBrain b = brain();
        ticks++;
        if (b != null) {
            if (b.boss.tickCount == bossTick) frozen++;
            bossTick = b.boss.tickCount;
        }
        if (b != null && ticks % 40 == 0) {
            // Nadie más pinta nada ahí: en Pórpora se colaban centinelas en mitad del combate.
            for (Mob mob : b.level.getEntitiesOfClass(Mob.class, new AABB(b.arena.center(), b.arena.center()).inflate(15))) {
                if (mob != b.boss && !b.spawned().contains(mob)) strangers.add(mob.getType().toShortString());
            }
        }
        if (b == null || !b.boss.isAlive() || ticks >= LIMIT) {
            expect.that(strangers.isEmpty(), def.id() + " " + mode + ": se cuelan en la arena " + strangers);
            strangers.clear();
            SWORD.putIfAbsent(def.id() + mode, (b == null ? 1 : b.damageTaken()) / ticks);
            expect.that(frozen == 0, def.id() + " " + mode + ": pelea " + frozen + " ticks sin que Minecraft lo mueva");
            MyHunterXH.LOGGER.info("JEFE {} {} jugado a nivel {}: {} s, {} golpes suyos, {} recibidos, el mayor {} %, vidas {}, aturdido {} veces, {}",
                    def.id(), mode, NenCapabilityProvider.get(p).getHunterLevel(), ticks / 20, swings, hits, percent(worst),
                    String.format(Locale.ROOT, "%.2f", total / p.getMaxHealth()), staggers,
                    b == null ? "PERDIDO" : "le queda " + (int) (b.health() * 100) + " %, fase " + b.phase());
            StringBuilder each = new StringBuilder();
            tally.forEach((id, n) -> each.append(' ').append(id).append(' ').append(n[0]).append('/').append(n[1]).append('/').append(n[2]));
            // Los golpes son los que caen mientras dura el ataque, vengan de él o de lo que quede del anterior. Lo escondido se cuenta aparte.
            int veiled = b == null ? 0 : b.veiledHits();
            MyHunterXH.LOGGER.info("JEFE {} {} ataques (dentro/sin salida/golpes):{}; {} s sin aura, Gyo {} veces, lo escondido le da {} ({} sin verlo)", def.id(), mode, each, spent / 20,
                    looks, veiled, blind);
            expect.that(veiled <= 3, def.id() + " " + mode + ": lo escondido le da " + veiled + " veces a quien enciende el Gyo a tiempo, " + blind + " sin verlo");
            StringBuilder dealt = new StringBuilder();
            blows.forEach((k, n) -> dealt.append(String.format(Locale.ROOT, " %s %d×%.1f", k, (int) n[0], n[1] / n[0])));
            MyHunterXH.LOGGER.info("JEFE {} {} golpes suyos (guardia y postura, cuántos×daño):{}; ataque {}, cadencia {}; quitado {}",
                    def.id(), mode, dealt, String.format(Locale.ROOT, "%.2f", p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)),
                    String.format(Locale.ROOT, "%.2f", p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED)),
                    b == null ? "?" : String.format(Locale.ROOT, "%.2f de %.0f", b.damageTaken(), b.boss.getMaxHealth()));
            // La vida vuelve a tope cada tick, así que perder es que un solo golpe se la quita entera.
            expect.that(b != null, def.id() + " " + mode + ": mata de un solo golpe");
            expect.that(ticks < LIMIT, def.id() + " " + mode + ": no se le gana en cinco minutos");
            if (b != null && b.boss.isAlive()) b.boss.kill();
            return true;
        }
        p.getFoodData().setFoodLevel(20);
        // Gasta muchas vidas en un combate y la armadura no: sin esto acabaría midiendo a alguien desnudo.
        for (EquipmentSlot slot : EquipmentSlot.values()) p.getItemBySlot(slot).setDamageValue(0);
        judge(p, b);
        if (b.veiledHits() > veils && b.threats().stream().noneMatch(t -> t.area().contains(p.position()))) blind++;
        veils = b.veiledHits();
        if (bleed() > 0.01F && b.current() != null) tally.computeIfAbsent(b.current().id, k -> new int[3])[2]++;
        if (NenCapabilityProvider.get(p).getCollapseLockout() > 0) spent++;
        if (b.state() == State.STAGGER && before != State.STAGGER) staggers++;
        before = b.state();
        look(p);
        change(p, b);
        walk(p, b);
        strike(p, b);
        return false;
    }

    /** Un tick de quien sabe pelear, sin pegar: se aparta de lo marcado, se arrima y cambia de postura si hace falta. */
    static void dodge(ServerPlayer p, BossBrain b) {
        ticks++;
        p.getFoodData().setFoodLevel(20);
        for (EquipmentSlot slot : EquipmentSlot.values()) p.getItemBySlot(slot).setDamageValue(0);
        judge(p, b);
        bleed();
        look(p);
        change(p, b);
        walk(p, b);
    }

    /**
     * Nota la punzada y enciende el Gyo, o el En si aún está recargando, con el mismo retraso con el que hace todo lo demás. La que notó mientras
     * se medía quieto sigue pendiente: el primer combate lo empieza con el Gyo puesto, y así se prueba también que se le acabe a mitad de un ataque.
     */
    private static void look(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (cap.isEnActive() && ++open > 80) EnHandler.deactivate(p, cap);
        long felt = Prick.felt(p);
        if (felt < 0 || p.level().getGameTime() - felt < REACT || Unseen.looks(p)) return;
        open = 0;
        if (GyoHandler.activate(p, cap) || EnHandler.activate(p, cap)) looks++;
    }

    /** Pouf se aprende la postura: a los dos segundos de verlo escrito, cambia; cuando se le olvida, vuelve a Ten. */
    private static void change(ServerPlayer p, BossBrain b) {
        INenCapability cap = NenCapabilityProvider.get(p);
        boolean known = b.knows() != NenTechnique.NONE && b.knows() == cap.getActiveTechnique();
        knownFor = known ? knownFor + 1 : 0;
        if (known && knownFor > 40) {
            Stances.enter(p, cap, cap.getActiveTechnique() == NenTechnique.TEN ? NenTechnique.REN : NenTechnique.TEN);
        } else if (b.knows() == NenTechnique.NONE && cap.getActiveTechnique() != NenTechnique.TEN && ticks % 60 == 0) {
            Stances.enter(p, cap, NenTechnique.TEN);
        }
    }

    // ── La arena ──────────────────────────────────────────────────────────────

    /** Intenta romper la arena de todas las formas que hay: a mano, con dinamita, con fuego, con lava y con Hatsus. */
    private static void solid(BossDef def) {
        BossBrain b = brain();
        if (b == null) return;
        ServerPlayer p = p();
        ServerLevel level = b.level;
        BlockPos floor = BlockPos.containing(b.arena.center()).atY((int) Math.floor(b.arena.floor() - 0.5));
        built = blocks(b);
        expect.that(built.size() > 31 * 31 * 2, def.id() + ": la arena solo tiene " + built.size() + " bloques");
        p.setInvulnerable(true);
        b.boss.setInvulnerable(true);
        p.gameMode.destroyBlock(floor);
        level.destroyBlock(floor.east(), true);
        level.removeBlock(floor.west(), false);
        level.setBlockAndUpdate(floor.north(), Blocks.AIR.defaultBlockState());
        for (BlockPos at : new BlockPos[] {floor.above(), floor.offset(14, 3, 0), floor.offset(0, 2, -14), floor.offset(14, 2, 14)}) {
            level.explode(null, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 6.0F, true, Level.ExplosionInteraction.TNT);
        }
        HatsuImpact.crater(level, floor, 4);
        level.setBlockAndUpdate(floor.offset(3, 1, 3), Blocks.FIRE.defaultBlockState());
        level.setBlockAndUpdate(floor.offset(-3, 1, 3), Blocks.LAVA.defaultBlockState());
        expect.that(!level.getBlockState(floor.offset(3, 1, 3)).is(Blocks.FIRE), def.id() + ": el suelo de la arena arde");
        // Lo que se ponga en el aire, en cambio, se puede quitar.
        BlockPos air = floor.offset(1, 5, 1);
        expect.that(level.setBlockAndUpdate(air, Blocks.STONE.defaultBlockState()) && level.removeBlock(air, false),
                def.id() + ": no se puede poner y quitar un bloque en el aire");
        p.setInvulnerable(false);
        b.boss.setInvulnerable(false);
        // Un teletransporte que lo deja fuera, sobre el vacío.
        Vec3 out = b.arena.center().add(25, 3, 0);
        p.setPos(out.x, out.y, out.z);
    }

    private static void whole(BossDef def) {
        BossBrain b = brain();
        if (b == null) return;
        Map<BlockPos, BlockState> now = blocks(b);
        int broken = 0;
        for (var e : built.entrySet()) if (now.get(e.getKey()) != e.getValue()) broken++;
        expect.that(broken == 0, def.id() + ": se han roto " + broken + " bloques de la arena");
        ServerPlayer p = p();
        int items = b.level.getEntitiesOfClass(ItemEntity.class, new AABB(b.arena.center(), b.arena.center()).inflate(20)).size();
        expect.that(items == 0, def.id() + ": la arena suelta " + items + " objetos");
        // Y nadie se queda fuera: el combate lo devuelve dentro.
        expect.that(b.arena.contains(p.position()), def.id() + ": el jugador está fuera de la arena");
        MyHunterXH.LOGGER.info("JEFE {} arena: {} bloques, {} rotos", def.id(), built.size(), broken);
        // Cartas en combate: de ahí no te saca ninguna, y hay un tope.
        INenCapability cap = NenCapabilityProvider.get(p);
        int most = NenConfig.COMMON.cardBossLimit.get();
        cap.addCard("return", 1);
        expect.that(!CardUse.use(p, "return"), def.id() + ": la carta de Regreso saca del combate");
        cap.consumeCard("return", 1);
        // Distintas, porque la misma no se puede repetir seguida. Las de combates anteriores se dan por recargadas.
        List<String> cards = List.of("swiftness", "beast_wolf", "beast_ox", "beast_falcon", "beast_salamander").subList(0, Math.min(5, most + 1));
        for (String id : cards) {
            cap.setHatsuCooldown(CardUse.rechargeKey(id), 0);
            cap.addCard(id, 1);
        }
        for (int i = 0; i < cards.size(); i++) {
            boolean used = CardUse.use(p, cards.get(i));
            expect.that(used == i < most, def.id() + (used ? ": deja usar más de " + most + " cartas" : ": no deja usar la carta " + (i + 1)));
            if (!used) cap.consumeCard(cards.get(i), 1); // solo la que sobra: puede haber ganado otras a un jefe anterior
        }
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
    }

    /** Todo lo que no es aire dentro de la arena. */
    private static Map<BlockPos, BlockState> blocks(BossBrain b) {
        Map<BlockPos, BlockState> out = new HashMap<>();
        BlockPos c = BlockPos.containing(b.arena.center()).atY((int) Math.floor(b.arena.floor() - 0.5));
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-15, -1, -15), c.offset(15, 12, 15))) {
            BlockState s = b.level.getBlockState(pos);
            if (!s.isAir()) out.put(pos.immutable(), s);
        }
        return out;
    }

    /** Mira cada aviso nuevo: si lo pilla dentro, ¿daba tiempo a salir corriendo? */
    private static void judge(ServerPlayer p, BossBrain b) {
        BossBrain.Threat newest = b.threats().isEmpty() ? null : b.threats().getLast();
        if (newest == null || newest == lastSeen || b.current() == null) return;
        lastSeen = newest;
        Vec3 at = p.position();
        if (!newest.area().contains(new Vec3(at.x, b.arena.floor(), at.z))) return;
        int[] n = tally.computeIfAbsent(b.current().id, k -> new int[3]);
        n[0]++;
        double reach = (newest.until() - newest.since() - REACT) * RUN * p.getSpeed() / 0.1F;
        for (int i = 0; i < 16; i++) {
            double a = Math.PI / 8 * i;
            Vec3 to = at.add(Math.cos(a) * reach, 0, Math.sin(a) * reach);
            if (!newest.area().contains(new Vec3(to.x, b.arena.floor(), to.z)) && b.arena.clamp(to, 0.8).distanceTo(to) < 0.01) return;
        }
        n[1]++;
    }

    /** Se aparta de lo marcado y, si no hay nada, se arrima al jefe. */
    private static void walk(ServerPlayer p, BossBrain b) {
        if (p.hurtMarked) {
            knock = p.getDeltaMovement().multiply(1, 0, 1);
            p.hurtMarked = false;
        }
        p.setDeltaMovement(Vec3.ZERO);
        Vec3 at = p.position(), step = Vec3.ZERO;
        double run = RUN * p.getSpeed() / 0.1F;
        if (danger(b, at)) {
            // Elegida una salida, va a por ella: si la volviera a pensar a cada paso, entre un seto y la nube iría y vendría sin salir.
            Vec3 best = exit != null && !danger(b, exit) && clear(p, at, exit) ? exit : null;
            for (double r = 0.5; r <= 9 && best == null; r += 0.5) {
                for (int i = 0; i < 16; i++) {
                    double a = Math.PI / 8 * i;
                    Vec3 to = at.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                    if (b.arena.clamp(to, 0.8).distanceTo(to) < 0.01 && !danger(b, to) && clear(p, at, to)) { best = to; break; }
                }
            }
            exit = best;
            if (best != null) step = best.subtract(at);
        } else {
            exit = null;
            Vec3 to = b.boss.position().subtract(at).multiply(1, 0, 1);
            if (to.length() > 2.4) step = to.subtract(to.normalize().scale(2.2));
            if (danger(b, at.add(cut(step, run * 3)))) step = skirt(b, at, cut(step, run * 3));
        }
        Vec3 next = b.arena.clamp(at.add(cut(step, run)).add(knock), 0.8);
        knock = knock.length() < 0.05 ? Vec3.ZERO : knock.scale(0.8);
        if (!fits(p, next)) next = around(p, b, cut(step, run));
        p.setPos(next.x, b.arena.floor(), next.z);
    }

    /** Una zona marcada en el camino: la bordea por fuera, por el lado que ya llevaba, y solo se para si no hay por dónde. */
    private static Vec3 skirt(BossBrain b, Vec3 at, Vec3 ahead) {
        for (int side : new int[] {bend, -bend}) {
            for (int turn = 20; turn <= 100; turn += 20) {
                Vec3 step = ahead.yRot((float) Math.toRadians(turn * side)), to = at.add(step);
                if (danger(b, to) || b.arena.clamp(to, 0.8).distanceTo(to) > 0.01) continue;
                bend = side;
                return step;
            }
        }
        return Vec3.ZERO;
    }

    /** Rodea lo que haya en medio, siempre por el mismo lado mientras se pueda: si no, se queda yendo y viniendo tras un pilar pegado al muro. */
    private static Vec3 around(ServerPlayer p, BossBrain b, Vec3 step) {
        Vec3 at = p.position();
        for (int side : new int[] {hand, -hand}) {
            for (int turn = 20; turn <= 100; turn += 20) {
                Vec3 to = b.arena.clamp(at.add(step.yRot((float) Math.toRadians(turn * side))), 0.8);
                if (to.distanceTo(at) > step.length() * 0.6 && fits(p, to)) {
                    hand = side;
                    return to;
                }
            }
        }
        return at;
    }

    private static Vec3 cut(Vec3 v, double max) {
        return v.length() <= max ? v : v.normalize().scale(max);
    }

    private static boolean fits(ServerPlayer p, Vec3 at) {
        return p.serverLevel().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at.x, p.getY(), at.z).deflate(0.05));
    }

    /** ¿Puede ir derecho hasta ahí, sin nada en medio? */
    private static boolean clear(ServerPlayer p, Vec3 at, Vec3 to) {
        int steps = (int) Math.ceil(at.distanceTo(to) / 0.25);
        for (int i = 1; i <= steps; i++) if (!fits(p, at.lerp(to, (double) i / steps))) return false;
        return true;
    }

    /** ¿Ve ya ahí una zona marcada? Con un pie de margen, como quien no se fía. */
    private static boolean danger(BossBrain b, Vec3 at) {
        for (BossBrain.Threat t : b.threats()) {
            if (b.age() - t.since() < REACT) continue;
            for (int i = 0; i < 5; i++) {
                double a = Math.PI / 2 * i, r = i == 4 ? 0 : 0.35;
                if (t.area().contains(new Vec3(at.x + Math.cos(a) * r, b.arena.floor(), at.z + Math.sin(a) * r))) return true;
            }
        }
        return false;
    }

    private static void strike(ServerPlayer p, BossBrain b) {
        for (Entity e : List.copyOf(b.spawned())) {
            if (e instanceof NenProjectile ball && ball.isReturnable() && ball.getOwner() == b.boss && ball.distanceTo(p) < 3.2) {
                p.attack(ball);
                return;
            }
        }
        if (p.getAttackStrengthScale(0.5F) < 0.95F) return;
        Entity target = b.distance() < 3.2 ? b.boss : null;
        for (Entity e : List.copyOf(b.spawned())) {
            if (target == null && !(e instanceof NenProjectile) && e.distanceTo(p) < 3.2) target = e;
        }
        if (target == null) return;
        double had = b.damageTaken();
        String when = (int) Math.round(b.boss.getAuraGuard() * 100) + "%" + NenCapabilityProvider.get(p).getActiveTechnique().name().charAt(0)
                + (p.fallDistance > 0 && !p.onGround() ? "c" : "") + (p.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS) ? "d" : "");
        p.attack(target);
        p.resetAttackStrengthTicker();
        if (target != b.boss) return;
        swings++;
        double did = (b.damageTaken() - had) * b.boss.getMaxHealth();
        double[] sum = blows.computeIfAbsent(did <= 0 ? when + "-nada" : when, k -> new double[2]);
        sum[0]++;
        sum[1] += did;
    }
}
