package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.party.Duels;
import com.myhunterxh.party.Parties;
import com.myhunterxh.party.Party;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Jugar con amigos: formar grupo, no hacerse daño, repartir lo que se gana y el duelo. La historia en compañía, en {@code StoryGameTests}. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PartyTests {

    private static final String FLOOR = "test_floor", PREY = "maton_callejero";

    private PartyTests() {}

    private static ServerPlayer join(GameTestHelper helper, double z) {
        helper.getLevel().getServer().setPvpAllowed(true);
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        p.setGameMode(GameType.SURVIVAL);
        MockPlayers.ready(p);
        p.setPos(helper.absoluteVec(new Vec3(3.5, 2, z)));
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.EMITTER);
        cap.setHunterXP(NenProgression.xpForLevel(20));
        NenProgression.recalculate(cap);
        p.setHealth(p.getMaxHealth());
        return p;
    }

    private static void group(ServerPlayer first, ServerPlayer... rest) {
        Parties parties = Parties.of(first.server);
        for (ServerPlayer p : rest) {
            parties.invite(first, p);
            parties.accept(p);
        }
    }

    private static void part(ServerPlayer... all) {
        for (ServerPlayer p : all) {
            Parties.of(p.server).leave(p);
            p.server.getPlayerList().remove(p);
        }
    }

    /** Lo que le quita {@code from} de un golpe. */
    private static float hit(ServerPlayer from, ServerPlayer to, float amount) {
        float before = to.getHealth();
        to.invulnerableTime = 0;
        to.hurt(from.damageSources().playerAttack(from), amount);
        return before - to.getHealth();
    }

    private static INenCapability cap(ServerPlayer p) { return NenCapabilityProvider.get(p); }

    // ── Formarlo ──────────────────────────────────────────────────────────────

    /** Caben cuatro, se guarda con el mundo, lo hereda quien más tiempo lleva y con una sola persona se deshace. */
    @GameTest(template = FLOOR)
    public static void aGroupIsFormedAndKept(GameTestHelper helper) {
        int size = NenConfig.COMMON.partySize.get();
        ServerPlayer[] all = new ServerPlayer[size + 1];
        for (int i = 0; i <= size; i++) all[i] = join(helper, 1 + i);
        Parties parties = Parties.of(all[0].server);
        parties.accept(all[1]);
        if (parties.groupOf(all[1].getUUID()) != null) helper.fail("Se entra en un grupo sin que nadie invite");
        group(all[0], List.of(all).subList(1, size + 1).toArray(new ServerPlayer[0]));
        Party party = parties.groupOf(all[0].getUUID());
        if (party == null || party.size() != size || party.has(all[size].getUUID())) {
            helper.fail("Tenían que ser " + size + " y son " + (party == null ? 0 : party.size()));
            return;
        }
        Party again = Parties.load(parties.save(new CompoundTag(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess()).groupOf(all[1].getUUID());
        if (again == null || !again.ids().equals(party.ids()) || !again.leads(all[0].getUUID())) helper.fail("El grupo no se guarda como estaba");
        parties.leave(all[0]);
        if (!party.leads(all[1].getUUID())) helper.fail("Al irse quien lo lleva, no lo hereda quien más tiempo lleva");
        for (int i = 1; i < size; i++) parties.leave(all[i]);
        if (parties.groupOf(all[size - 1].getUUID()) != null) helper.fail("Queda un grupo de una sola persona");
        part(all);
        helper.succeed();
    }

    // ── Ir juntos ─────────────────────────────────────────────────────────────

    @GameTest(template = FLOOR)
    public static void companionsDoNotHurtEachOther(GameTestHelper helper) {
        ServerPlayer a = join(helper, 2), b = join(helper, 4);
        if (Aim.friend(a, b) || hit(a, b, 6) <= 0) helper.fail("Sin ir juntos ya no se pueden hacer daño");
        group(a, b);
        if (!Aim.friend(a, b) || !Aim.friend(b, a)) helper.fail("Los Hatsus no saben que van juntos");
        if (hit(a, b, 6) > 0 || hit(b, a, 6) > 0) helper.fail("Yendo juntos se hacen daño");
        Parties.of(a.server).leave(b);
        if (Aim.friend(a, b) || hit(a, b, 6) <= 0) helper.fail("Al separarse siguen sin poder hacerse daño");
        part(a, b);
        helper.succeed();
    }

    /** A quien está cerca le toca su parte; a quien está lejos, nada. */
    @GameTest(template = FLOOR)
    public static void whatOneDoesCountsForThoseNearby(GameTestHelper helper) {
        ServerPlayer a = join(helper, 2), near = join(helper, 4), far = join(helper, 5);
        far.setPos(far.position().add(NenConfig.COMMON.partyReach.get() + 10, 0, 0));
        group(a, near, far);
        for (ServerPlayer p : List.of(a, near, far)) {
            cap(p).setMissionType("caza");
            cap(p).setMissionTarget(PREY);
            cap(p).setMissionRequired(5);
            cap(p).setMissionProgress(0);
        }
        int before = cap(near).getHunterXP(), beforeFar = cap(far).getHunterXP();
        Parties.share(a, 1000);
        int got = cap(near).getHunterXP() - before;
        if (got <= 0 || got > 1000) helper.fail("De 1000 de experiencia, a quien está cerca le tocan " + got);
        if (cap(far).getHunterXP() != beforeFar) helper.fail("A quien está lejos también le toca");
        Parties.countKill(a, PREY);
        if (cap(a).getMissionProgress() != 1 || cap(near).getMissionProgress() != 1 || cap(far).getMissionProgress() != 0) {
            helper.fail("El encargo cuenta " + cap(a).getMissionProgress() + " a quien vence, " + cap(near).getMissionProgress() + " cerca y " + cap(far).getMissionProgress() + " lejos");
        }
        part(a, near, far);
        helper.succeed();
    }

    /** Compartir un encargo pide más, y no sirve con los que son de cada cual. */
    @GameTest(template = FLOOR)
    public static void aHuntingJobCanBeShared(GameTestHelper helper) {
        ServerPlayer a = join(helper, 2), b = join(helper, 4);
        group(a, b);
        cap(a).setMissionType("entrega");
        cap(a).setMissionTarget("minecraft:iron_ingot");
        cap(a).setMissionRequired(8);
        Parties.handle(a, "job");
        if (cap(b).hasMission()) helper.fail("Se comparte un encargo de entregar");
        cap(a).setMissionType("caza");
        cap(a).setMissionTarget(PREY);
        cap(a).setMissionRequired(4);
        cap(a).setMissionProgress(1);
        Parties.handle(a, "job");
        int asks = (int) Math.ceil(4 * (1 + NenConfig.COMMON.partyJobMore.get()));
        if (!PREY.equals(cap(b).getMissionTarget()) || cap(b).getMissionRequired() != asks || cap(a).getMissionRequired() != asks || cap(b).getMissionProgress() != 1) {
            helper.fail("Al compartir tenía que pedir " + asks + ": a uno le pide " + cap(a).getMissionRequired() + " y al otro " + cap(b).getMissionRequired());
        }
        part(a, b);
        helper.succeed();
    }

    // ── El duelo ──────────────────────────────────────────────────────────────

    /** Espera a la cuenta atrás, solo se pelea entre dos, nadie muere y la vida vuelve. También entre quienes van juntos. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void aDuelEndsWithNobodyDead(GameTestHelper helper) {
        ServerPlayer a = join(helper, 2), b = join(helper, 4), other = join(helper, 5);
        group(a, b);
        b.setHealth(b.getMaxHealth() - 3);
        float whole = b.getHealth();
        Duels.challenge(a, b);
        Duels.accept(b);
        if (!Duels.isDueling(a) || !Duels.isDueling(b)) {
            helper.fail("Aceptar un duelo no lo empieza");
            return;
        }
        if (hit(a, b, 6) > 0) helper.fail("Se puede pegar antes de que acabe la cuenta atrás");
        helper.runAfterDelay(70, () -> {
            if (hit(other, b, 6) > 0 || hit(b, other, 6) > 0) helper.fail("Alguien de fuera se mete en el duelo");
            if (hit(a, b, 2) <= 0) helper.fail("En el duelo no se pueden hacer daño");
            hit(a, b, 10_000);
            if (!b.isAlive() || Duels.isDueling(a) || Duels.isDueling(b)) helper.fail("El último golpe no acaba el duelo, o mata");
            if (Math.abs(b.getHealth() - whole) > 0.01F) helper.fail("Empieza con " + whole + " de vida y acaba con " + b.getHealth());
            if (hit(a, b, 6) > 0) helper.fail("Después del duelo siguen haciéndose daño, y van juntos");
            Duels.challenge(a, b);
            Duels.accept(b);
            Vec3 home = b.position();
            helper.runAfterDelay(70, () -> {
                b.setPos(home.add(NenConfig.COMMON.duelRadius.get() + 6, 0, 0));
                helper.runAfterDelay(3, () -> {
                    if (Duels.isDueling(a)) helper.fail("Salir del círculo no acaba el duelo");
                    b.setPos(home);
                    part(a, b, other);
                    helper.succeed();
                });
            });
        });
    }
}
