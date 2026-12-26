package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.coliseum.Coliseum;
import com.myhunterxh.coliseum.ColiseumPlan;
import com.myhunterxh.coliseum.ColiseumTravel;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.ClanMemberEntity;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HeavensArena;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.Sparring;
import com.myhunterxh.nen.technique.Stances;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * El Coliseo en un mundo de verdad, cada vez con otra semilla: que se le encuentre sitio, quede como en el plano y sin escalones
 * alrededor, el viaje de ida y vuelta, y un combate en los pisos que piden las pruebas de estrella, con el nivel con el que se llega.
 * Quien pelea va en Ten, solo con la espada y sin esquivar: lo peor que se puede jugar. Parte de {@link IslandCheck}.
 */
final class ColiseumCheck {

    /** Piso y nivel con el que se suele llegar: las dos pruebas de la primera vida y la de la segunda. */
    private static final int[][] BOUTS = {{1, 12}, {5, 18}, {10, 23}, {15, 30}, {20, 39}};
    /** Las veces que se juega cada piso. El rival da de cero a siete golpes en uno solo, así que con uno no se sabe si llega. */
    private static final int TIMES = 4;
    private static final double RUN = 0.26;

    private static ServerPlayer p;
    private static BlockPos site;
    private static Vec3 home;
    private static BiConsumer<Boolean, String> expect;
    private static int ticks, swings, taken, landed, onFloor;
    private static float health, blow, last, worst;

    private ColiseumCheck() {}

    private static INenCapability cap() { return NenCapabilityProvider.get(p); }

    private static BooleanSupplier once(Runnable action) {
        return () -> { action.run(); return true; };
    }

    /** Espera en tiempo de verdad: la prueba va tan deprisa que el terreno no llegaría a generarse. */
    private static BooleanSupplier until(String what, int seconds, BooleanSupplier done) {
        long[] start = {0};
        return () -> {
            if (start[0] == 0) start[0] = System.currentTimeMillis();
            if (done.getAsBoolean()) return true;
            if (System.currentTimeMillis() - start[0] > seconds * 1000L) {
                expect.accept(false, "Coliseo: " + what);
                return true;
            }
            try {
                Thread.sleep(5);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return false;
        };
    }

    static void plan(List<BooleanSupplier> steps, MinecraftServer server, Consumer<ServerPlayer> join, BiConsumer<Boolean, String> check) {
        expect = check;
        ServerLevel level = server.overworld();
        Coliseum.of(server).want();
        steps.add(until("no se levanta", 25, () -> Coliseum.of(server).site() != null));
        steps.add(once(() -> {
            site = Coliseum.of(server).site();
            if (site == null) return;
            hold(level, true);
        }));
        steps.add(until("no se carga", 25, () -> site == null || isLoaded(level)));
        steps.add(once(() -> { if (site != null) built(level); }));
        steps.add(once(() -> {
            p = MockPlayers.connect(level);
            join.accept(p);
            home = Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, level.getSharedSpawnPos()));
            p.teleportTo(home.x, home.y, home.z);
            cap().setNenUnlocked(true);
            cap().setNenType(NenType.ENHANCER);
            dress(12);
            ColiseumTravel.handle(p, "go");
            expect.accept(p.position().distanceTo(home) < 2, "Coliseo: se puede viajar sin haber ido nunca");
            ColiseumTravel.bring(p);
        }));
        steps.add(until("no se apunta la visita", 10, () -> cap().coliseum().hasVisited()));
        steps.add(until("no hay nadie en el mostrador", 10, () -> !level.getEntitiesOfClass(ClanMemberEntity.class, AABB.ofSize(at(ColiseumPlan.DESK), 3, 3, 3)).isEmpty()));
        steps.add(once(() -> {
            expect.accept(level.getEntitiesOfClass(ClanMemberEntity.class, tower()).size() == 5, "Coliseo: en el vestíbulo hay " + level.getEntitiesOfClass(ClanMemberEntity.class, tower()).size());
            trip(level);
            guarded(level);
        }));
        steps.add(once(() -> landed = 0));
        for (int[] bout : BOUTS) {
            steps.add(once(() -> onFloor = 0));
            for (int i = 0; i < TIMES; i++) bout(steps, level, bout[0], bout[1]);
            steps.add(once(() -> expect.accept(onFloor > 0, "Coliseo: en el piso " + bout[0] + " el rival no llega a pegar en " + TIMES + " combates")));
        }
        // Lo normal son entre tres y cuatro por combate.
        steps.add(once(() -> expect.accept(landed >= BOUTS.length * TIMES * 2, "Coliseo: en " + BOUTS.length * TIMES + " combates los rivales solo dan " + landed + " golpes")));
        lose(steps, level);
        steps.add(once(() -> {
            hold(level, false);
            server.getPlayerList().remove(p);
            join.accept(null);
        }));
    }

    private static Vec3 at(Vec3 of) { return new Vec3(site.getX() + of.x, site.getY() + of.y, site.getZ() + of.z); }

    private static AABB tower() { return AABB.ofSize(site.getCenter().add(0, 32, 0), 36, 66, 36); }

    private static void hold(ServerLevel level, boolean on) {
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.setChunkForced((site.getX() >> 4) + x, (site.getZ() >> 4) + z, on);
    }

    private static boolean isLoaded(ServerLevel level) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (!level.isPositionEntityTicking(site.offset(x * 16, 0, z * 16))) return false;
        return true;
    }

    // ── La torre ──────────────────────────────────────────────────────────────

    private static void built(ServerLevel level) {
        int wrong = 0, hollow = 0;
        String first = "";
        for (int i = 0; i < ColiseumPlan.cells(); i++) {
            BlockPos off = ColiseumPlan.offset(i);
            BlockState want = ColiseumPlan.at(off.getX(), off.getY(), off.getZ()), now = level.getBlockState(site.offset(off));
            if (want == null || want.isAir()) continue; // en el aire puede haber caído nieve
            if (off.getY() < 0) {
                if (!now.blocksMotion() && !level.isOutsideBuildHeight(site.offset(off))) hollow++; // el mundo de la prueba es plano: debajo no hay sitio
            } else if (!now.is(want.getBlock())) {
                if (wrong++ == 0) first = want.getBlock() + " en " + off + " y hay " + now.getBlock();
            }
        }
        expect.accept(wrong == 0, "Coliseo: " + wrong + " bloques no son los del plano; el primero, " + first);
        expect.accept(hollow == 0, "Coliseo: " + hollow + " huecos en los cimientos");
        // Alrededor no queda un corte: de la explanada al terreno se baja o se sube poco a poco.
        int cliff = 0, most = 0;
        for (int k = 0; k < 64; k++) {
            double a = Math.PI * 2 * k / 64;
            int last = site.getY();
            for (int r = ColiseumPlan.APRON + 1; r <= ColiseumPlan.APRON + 8; r++) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, site.getX() + (int) Math.round(Math.cos(a) * r), site.getZ() + (int) Math.round(Math.sin(a) * r)) - 1;
                if (Math.abs(y - last) > 3) cliff++;
                most = Math.max(most, Math.abs(y - site.getY()));
                last = y;
            }
        }
        BlockPos spawn = level.getSharedSpawnPos();
        MyHunterXH.LOGGER.info("COLISEO en {} {} {}, a {} bloques de la aparición, en {}: escalones {}, desnivel {}", site.getX(), site.getY(), site.getZ(),
                (int) Math.hypot(site.getX() - spawn.getX(), site.getZ() - spawn.getZ()), level.getBiome(site).unwrapKey().map(b -> b.location().getPath()).orElse("?"), cliff, most);
        expect.accept(cliff < 40, "Coliseo: hay " + cliff + " cortes alrededor de la explanada"); // un árbol o dos cuentan
        expect.accept(most <= 24, "Coliseo: la explanada queda a " + most + " bloques del terreno de al lado");
    }

    /** No se le puede quitar un bloque ni a mano ni a explosiones. */
    private static void guarded(ServerLevel level) {
        BlockPos wall = site.offset(0, 0, 0);
        BlockState before = level.getBlockState(wall);
        p.setGameMode(GameType.CREATIVE);
        p.gameMode.destroyBlock(wall);
        expect.accept(level.getBlockState(wall) == before, "Coliseo: se puede romper el suelo a mano");
        p.setGameMode(GameType.SURVIVAL);
        level.explode(null, site.getX() + 0.5, site.getY() + 1.5, site.getZ() + 0.5, 4, Level.ExplosionInteraction.TNT);
        expect.accept(level.getBlockState(wall) == before && level.getBlockState(site.offset(0, 0, 3)).is(Blocks.GOLD_BLOCK), "Coliseo: una explosión rompe el suelo");
        p.setHealth(p.getMaxHealth());
    }

    // ── El viaje ──────────────────────────────────────────────────────────────

    private static void trip(ServerLevel level) {
        ColiseumTravel.handle(p, "back");
        expect.accept(ColiseumTravel.isInside(p), "Coliseo: se vuelve sin haber viajado");
        p.teleportTo(home.x, home.y, home.z);
        ColiseumTravel.handle(p, "go");
        expect.accept(ColiseumTravel.isInside(p), "Coliseo: no se puede viajar después de haber ido");
        cap().coliseum().setStreak(4);
        ColiseumTravel.handle(p, "back");
        expect.accept(p.position().distanceTo(home) < 1.5, "Coliseo: se vuelve a " + p.position() + " y se salió de " + home);
        ColiseumTravel.handle(p, "go");
        expect.accept(ColiseumTravel.isInside(p), "Coliseo: con una racha de cuatro hay que esperar");
        ColiseumTravel.handle(p, "back");
        int wait = cap().coliseum().waitSeconds(level.getGameTime());
        expect.accept(wait == NenConfig.COMMON.arenaTripSeconds.get(), "Coliseo: sin ganar se esperan " + wait + " s");
        ColiseumTravel.handle(p, "go");
        expect.accept(!ColiseumTravel.isInside(p), "Coliseo: se viaja sin esperar");
        ColiseumTravel.bring(p);
    }

    // ── Los combates ──────────────────────────────────────────────────────────

    /** Con lo que llevaría a ese nivel. */
    private static void dress(int level) {
        p.server.setDifficulty(Difficulty.NORMAL, true);
        p.setGameMode(GameType.SURVIVAL);
        MockPlayers.ready(p);
        p.removeAllEffects();
        Item[] gear = level >= 23 ? new Item[] {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.DIAMOND_SWORD}
                : new Item[] {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.IRON_SWORD};
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        for (int i = 0; i < gear.length; i++) p.setItemSlot(slots[i], new ItemStack(gear[i]));
        cap().setHunterXP(NenProgression.xpForLevel(level));
        for (HunterAttribute a : HunterAttribute.values()) cap().setAttributeEffort(a, HunterAttributes.effortFor(Math.min(level, NenConfig.COMMON.attrTrainedMax.get())));
        NenProgression.recalculate(cap());
        cap().setCurrentAura(cap().getMaxAura());
        cap().setNenActivated(true);
        Stances.enter(p, cap(), NenTechnique.TEN);
        NenAttributes.update(p, cap());
        HunterAttributes.apply(p, cap());
        p.setHealth(p.getMaxHealth());
    }

    private static MentorEntity rival(ServerLevel level) { return level.getEntitiesOfClass(MentorEntity.class, tower()).stream().findFirst().orElse(null); }

    /** Se apunta en el mostrador y sube a la pista. */
    private static void start(ServerLevel level, int floor, int at) {
        for (MentorEntity m : level.getEntitiesOfClass(MentorEntity.class, tower())) expect.accept(false, "Coliseo: queda en la torre " + m.getDisplayName().getString());
        ColiseumTravel.bring(p);
        dress(at);
        cap().setArenaFloor(floor - 1);
        cap().setSparCooldownTicks(0);
        HeavensArena.requestBout(p);
        ticks = swings = taken = 0;
        health = blow = worst = 0;
        last = p.getHealth();
        MentorEntity foe = rival(level);
        expect.accept(Sparring.isSparring(p) && ColiseumTravel.ringOf(p) >= 0 && foe != null, "Coliseo: en el piso " + floor + " no empieza el combate");
        if (foe == null) return;
        health = foe.getMaxHealth() * foe.toughness();
        blow = (float) foe.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    /** Va a por él y le da con la espada en cuanto puede. True cuando se acaba. */
    private static boolean fight(ServerLevel level) {
        MentorEntity foe = rival(level);
        if (foe == null || !Sparring.isSparring(p)) return true;
        ticks++;
        if (p.getHealth() < last - 0.01F) {
            taken++;
            worst = Math.max(worst, (last - p.getHealth()) / p.getMaxHealth());
        }
        last = p.getHealth();
        p.getFoodData().setFoodLevel(20);
        p.setDeltaMovement(Vec3.ZERO);
        Vec3 way = foe.position().subtract(p.position()).multiply(1, 0, 1);
        double step = Math.min(RUN * p.getSpeed() / 0.1F, way.length() - 2.2);
        if (step > 0) {
            Vec3 next = p.position().add(way.normalize().scale(step));
            p.setPos(next.x, site.getY() + ColiseumPlan.ringY(ColiseumTravel.ringOf(p)), next.z);
        }
        if (foe.distanceTo(p) < 3.4 && p.getAttackStrengthScale(0.5F) >= 0.95F) {
            p.attack(foe);
            p.resetAttackStrengthTicker();
            swings++;
        }
        return false;
    }

    private static void bout(List<BooleanSupplier> steps, ServerLevel level, int floor, int at) {
        float[] left = {0};
        int[] jenny = {0};
        steps.add(once(() -> {
            start(level, floor, at);
            jenny[0] = cap().getJenny();
        }));
        steps.add(() -> {
            left[0] = Sparring.isSparring(p) ? p.getHealth() / p.getMaxHealth() : left[0];
            return fight(level);
        });
        steps.add(once(() -> {
            boolean won = cap().getArenaFloor() == floor;
            MyHunterXH.LOGGER.info("COLISEO piso {} a nivel {}: {} en {} s y {} golpes, recibe {} y el mayor quita el {} %, quedan {} % de vida; rival con {} de vida y {} de golpe; paga {} Jenny", floor, at, won ? "gana" : "NO gana",
                    ticks / 20, swings, taken, (int) (worst * 100), (int) (left[0] * 100), (int) health, (int) (blow * 10) / 10.0, cap().getJenny() - jenny[0]);
            expect.accept(won, "Coliseo: a nivel " + at + " no se gana en el piso " + floor);
            expect.accept(ticks > 100 && ticks < 1_200, "Coliseo: el combate del piso " + floor + " dura " + ticks / 20.0 + " s");
            landed += taken;
            onFloor += taken;
            expect.accept(worst < 0.25F, "Coliseo: en el piso " + floor + " un golpe quita el " + (int) (worst * 100) + " %");
            expect.accept(!won || cap().getJenny() - jenny[0] == HeavensArena.jenny(floor), "Coliseo: el piso " + floor + " paga " + (cap().getJenny() - jenny[0]));
        }));
        steps.add(until("nadie baja de la pista", 10, () -> p.getY() < site.getY() + 5));
    }

    /** Perder no quita el piso, corta la racha y deja en pie. */
    private static void lose(List<BooleanSupplier> steps, ServerLevel level) {
        steps.add(once(() -> {
            start(level, 6, 18);
            cap().coliseum().setStreak(2);
            p.setHealth(1);
        }));
        steps.add(until("perder no acaba el combate", 10, () -> !Sparring.isSparring(p)));
        steps.add(once(() -> {
            expect.accept(cap().getArenaFloor() == 5 && cap().coliseum().streak() == 0, "Coliseo: tras perder, piso " + cap().getArenaFloor() + " y racha " + cap().coliseum().streak());
            expect.accept(p.isAlive() && p.getHealth() >= p.getMaxHealth() * 0.45F, "Coliseo: tras perder quedan " + p.getHealth() + " de vida");
        }));
        steps.add(until("quien pierde no baja de la pista", 10, () -> p.getY() < site.getY() + 5));
    }
}
