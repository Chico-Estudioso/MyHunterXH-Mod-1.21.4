package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.boss.fight.ArenaPlan;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.boss.fight.BossKit;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.entity.NenProjectile;
import com.myhunterxh.entity.SmokeSoldierEntity;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.in.InHandler;
import com.myhunterxh.nen.in.Prick;
import com.myhunterxh.nen.in.Unseen;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.GyoHandler;
import com.myhunterxh.nen.technique.Stances;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Objects;

/**
 * El In y el Gyo: lo escondido no se ve ni se sabe de quién es, no se gasta para nada, y mirar a tiempo se premia. Cada prueba va sola: las
 * salas están a doce bloques y se verían unas a otras.
 */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InTests {

    private static final String FLOOR = "test_floor";
    private static final int LEVEL = 60;

    private InTests() {}

    /** Quien esconde, con dos enemigos delante: el primero no sabe que está ahí. */
    private static final class Yard {
        final GameTestHelper helper;
        final ServerLevel level;
        final ServerPlayer p;
        final INenCapability cap;
        final Vec3 spot;
        Mob a, b;

        Yard(GameTestHelper helper, NenType type) {
            this.helper = helper;
            level = helper.getLevel();
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
            spot = helper.absoluteVec(new Vec3(3.5, 2, 0.5));
            p = join(spot);
            cap = NenCapabilityProvider.get(p);
            cap.setNenType(type);
        }

        ServerPlayer join(Vec3 at) {
            ServerPlayer who = MockPlayers.connect(level);
            who.setGameMode(GameType.SURVIVAL);
            MockPlayers.ready(who);
            who.setPos(at);
            INenCapability his = NenCapabilityProvider.get(who);
            his.setNenUnlocked(true);
            his.setNenType(NenType.ENHANCER);
            his.setHunterXP(NenProgression.xpForLevel(LEVEL));
            NenProgression.recalculate(his);
            his.setNenActivated(true);
            his.setCurrentAura(his.getMaxAura());
            return who;
        }

        /** Todo a cero, con la técnica aprendida. */
        HatsuTechnique ready(String id) {
            clear();
            HatsuTechnique tech = HatsuRegistry.get(id);
            cap.learnHatsu(id);
            cap.getHatsuCooldowns().clear();
            cap.setCurrentAura(cap.getMaxAura());
            Stances.enter(p, cap, NenTechnique.TEN);
            p.setPos(spot);
            a = foe(spot.add(0, 0, 5));
            b = foe(spot.add(2, 0, 4.6));
            p.lookAt(EntityAnchorArgument.Anchor.EYES, a.getBoundingBox().getCenter());
            return tech;
        }

        Mob foe(Vec3 at) {
            Mob mob = Objects.requireNonNull(EntityType.HUSK.create(level));
            mob.setPos(at);
            mob.setNoAi(true);
            mob.setOnGround(true);
            mob.setPersistenceRequired();
            Objects.requireNonNull(mob.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(1000);
            mob.setHealth(1000);
            level.addFreshEntity(mob);
            return mob;
        }

        List<NenProjectile> balls() { return level.getEntitiesOfClass(NenProjectile.class, p.getBoundingBox().inflate(24)); }

        void clear() {
            SmokeSoldierEntity.dismiss(p);
            for (Entity e : level.getEntities(p, p.getBoundingBox().inflate(32), e -> !(e instanceof Player))) e.discard();
        }

        void check(boolean ok, String text) { if (!ok) helper.fail(text); }

        void done(ServerPlayer... others) {
            clear();
            for (ServerPlayer o : others) o.server.getPlayerList().remove(o);
            p.server.getPlayerList().remove(p);
            helper.succeed();
        }
    }

    /** Un golpe a la vista le dice a quién mirar. Escondido, no: ni quién ha sido ni a por quién ir durante tres segundos. */
    @GameTest(template = FLOOR, batch = "in_quien", timeoutTicks = 400)
    public static void theyDoNotKnowWhoItWas(GameTestHelper helper) {
        Yard y = new Yard(helper, NenType.EMITTER);
        int lost = NenConfig.COMMON.inLostTicks.get();
        int[] clock = {0}, hit = {-1};
        helper.onEachTick(() -> {
            int t = clock[0]++;
            if (t == 0) {
                HatsuTests.press(y.p, y.ready("nen_ball"), false);
                y.check(y.balls().stream().noneMatch(NenProjectile::isHiddenAura), "Una bola a la vista sale escondida");
            }
            if (t == 40) {
                y.check(y.a.getHealth() < 1000 && y.a.getLastHurtByMob() == y.p, "Una bola a la vista no dice de quién es");
                HatsuTechnique tech = y.ready("nen_ball");
                y.check(InHandler.toggle(y.p, y.cap) && InHandler.isReady(y.cap), "El In no se prepara");
                float before = y.cap.getCurrentAura();
                HatsuTests.press(y.p, tech, false);
                float spent = before - y.cap.getCurrentAura(), usual = tech.usualCost(y.cap);
                y.check(spent > usual * 1.2F && spent < usual * 1.4F, "Escondida cuesta " + spent + " y a la vista " + usual);
                y.check(!InHandler.isReady(y.cap) && y.cap.getHatsuCooldown(InHandler.REST) > 0, "Lanzar no gasta el In");
                y.check(!InHandler.toggle(y.p, y.cap), "Se puede volver a preparar enseguida");
                y.check(!y.balls().isEmpty() && y.balls().stream().allMatch(NenProjectile::isHiddenAura), "La bola no sale escondida");
            }
            if (t > 40 && hit[0] < 0 && y.a.getHealth() < 1000) {
                hit[0] = t;
                y.check(y.a.getLastHurtByMob() != y.p, "Sabe quién le ha dado con algo que no ha visto");
                y.a.setTarget(y.p);
                y.check(y.a.getTarget() == null, "Va a por quien no ha visto");
                y.a.setPos(y.p.position().add(0, 0, 2));
                y.a.setTarget(y.p);
                y.check(y.a.getTarget() == y.p, "A dos bloques tampoco lo encuentra");
                y.a.setTarget(null);
                y.a.setPos(y.p.position().add(0, 0, 5));
            }
            if (hit[0] >= 0 && t == hit[0] + lost + 2) {
                y.a.setTarget(y.p);
                y.check(y.a.getTarget() == y.p, "Pasado el rato sigue sin encontrarlo");
                y.done();
            }
            if (t == 110 && hit[0] < 0) helper.fail("La bola escondida no llega");
        });
    }

    /** Las partículas de lo escondido solo le llegan a quien lo lanza y a quien mira con Gyo. */
    @GameTest(template = FLOOR, batch = "in_verlo", timeoutTicks = 100)
    public static void onlyGyoSeesIt(GameTestHelper helper) {
        Yard y = new Yard(helper, NenType.EMITTER);
        ServerPlayer other = y.join(y.spot.add(1, 0, 1));
        int open = reached(y), hidden = reached(y, y.p);
        y.check(open >= 2 && hidden == open - 1, "Lo ven " + hidden + " de " + open + ", y solo no debería verlo uno");
        y.check(!Unseen.pierces(other, y.p), "Sin Gyo ve lo escondido");
        GyoHandler.activate(other, NenCapabilityProvider.get(other));
        y.check(reached(y, y.p) == open && Unseen.pierces(other, y.p), "Con Gyo no lo ve");
        y.done(other);
    }

    /** A cuántos jugadores les llega una partícula, escondida por {@code by} o a la vista. */
    private static int reached(Yard y, ServerPlayer... by) {
        int[] n = {0};
        Unseen.by(by.length == 0 ? null : by[0], () -> n[0] = y.level.sendParticles(ParticleTypes.FLAME, y.spot.x, y.spot.y, y.spot.z, 1, 0, 0, 0, 0));
        return n[0];
    }

    /** No se gasta para nada: ni al soltarlo, ni si ya van a por ti, ni con lo que solo te toca a ti, ni con el primer toque de dos. */
    @GameTest(template = FLOOR, batch = "in_gasto", timeoutTicks = 100)
    public static void itIsNeverWasted(GameTestHelper helper) {
        Yard y = new Yard(helper, NenType.ENHANCER);
        HatsuTechnique self = y.ready("muscle_reinforce");
        InHandler.toggle(y.p, y.cap);
        InHandler.toggle(y.p, y.cap);
        y.check(!InHandler.isReady(y.cap) && y.cap.getHatsuCooldown(InHandler.REST) == 0, "Soltarlo cuesta algo");
        InHandler.toggle(y.p, y.cap);
        HatsuTests.press(y.p, self, false);
        y.check(y.cap.getHatsuCooldown(self.id()) > 0 && InHandler.isReady(y.cap), "Se gasta en un Hatsu que solo te toca a ti");

        HatsuTechnique ball = y.ready("nen_ball");
        y.a.setTarget(y.p);
        InHandler.toggle(y.p, y.cap);
        HatsuTests.press(y.p, ball, false);
        y.check(!y.balls().isEmpty() && InHandler.isReady(y.cap), "Se gasta con quien ya va a por ti");

        y.cap.setNenType(NenType.TRANSMUTER);
        HatsuTechnique pull = y.ready("bungee_pull");
        InHandler.toggle(y.p, y.cap);
        HatsuTests.press(y.p, pull, false);
        y.check(InHandler.isReady(y.cap), "El primer toque de una técnica de dos ya lo gasta");
        HatsuTests.press(y.p, pull, false);
        y.check(!InHandler.isReady(y.cap) && y.cap.getHatsuCooldown(InHandler.REST) > 0, "El segundo toque no lo gasta");
        y.done();
    }

    /** Quien manipula deja un doble suyo, y quien iba a por él va a por el doble. */
    @GameTest(template = FLOOR, batch = "in_doble", timeoutTicks = 100)
    public static void aDoubleStaysBehind(GameTestHelper helper) {
        Yard y = new Yard(helper, NenType.MANIPULATOR);
        HatsuTechnique ball = y.ready("nen_ball");
        y.b.setTarget(y.p);
        InHandler.toggle(y.p, y.cap);
        HatsuTests.press(y.p, ball, false);
        y.check(!InHandler.isReady(y.cap), "No se gasta con alguien delante que no lo ha visto");
        y.check(y.b.getTarget() instanceof SmokeSoldierEntity, "Quien iba a por él va a por " + y.b.getTarget());
        y.done();
    }

    /** Encender el Gyo nada más notar la punzada deja abierto a quien engaña. Tarde, solo sirve para ver. */
    @GameTest(template = FLOOR, batch = "in_gyo", timeoutTicks = 200)
    public static void lookingInTimePays(GameTestHelper helper) {
        Yard y = new Yard(helper, NenType.ENHANCER);
        int late = NenConfig.COMMON.inTimelyTicks.get() + 5;
        y.ready("nen_ball");
        Prick.warn(y.p, y.a);
        y.check(Prick.felt(y.p) >= 0, "No se nota");
        y.check(Prick.delay(y.p) >= NenConfig.COMMON.inPrickTicks.get(), "Avisa con menos de lo prometido");
        GyoHandler.activate(y.p, y.cap);
        y.check(y.a.hasEffect(ModEffects.EXPOSED) && Prick.felt(y.p) < 0, "Mirar a tiempo no deja abierto a quien engaña");
        y.cap.setGyoActiveTicks(0);
        y.cap.setGyoCooldownTicks(0);
        Prick.warn(y.p, y.b);
        helper.runAfterDelay(late, () -> {
            GyoHandler.activate(y.p, y.cap);
            y.check(!y.b.hasEffect(ModEffects.EXPOSED), "Mirar tarde también lo deja abierto");
            y.done();
        });
    }

    /**
     * Pouf suelta el polen cuando al jugador se le acaba el Gyo: la nube que cae después sigue a la vista. Y si al soltarlo ya no tiene con qué
     * mirar, va todo a la vista y sin punzada.
     */
    @GameTest(template = FLOOR, batch = "in_visto", timeoutTicks = 300)
    public static void whatYouSawStaysInSight(GameTestHelper helper) {
        Yard y = new Yard(helper, NenType.ENHANCER);
        y.clear();
        MentorEntity pouf = Objects.requireNonNull(ModEntities.POUF.get().spawn(y.level, BlockPos.containing(y.spot.add(0, 0, 5)), MobSpawnType.EVENT));
        pouf.setNoAi(true);
        BossBrain brain = new BossBrain("pouf", pouf, y.p, BossKit.of("pouf"), BossMode.NORMAL, ArenaPlan.bare(BlockPos.containing(y.spot).below()));
        int[] clock = {0}, struck = {-1};
        boolean[] again = {false};
        Runnable round = () -> {
            clock[0] = 0;
            struck[0] = -1;
            y.p.setPos(y.spot);
            y.check(brain.force("hidden_pollen"), "Pouf no tiene polen escondido");
        };
        y.cap.setGyoCooldownTicks(0);
        y.cap.setGyoActiveTicks(brain.ticks(14) + 6);
        round.run();
        helper.onEachTick(() -> {
            y.p.setHealth(y.p.getMaxHealth());
            y.p.doTick();
            y.p.setPos(y.spot);
            y.p.setDeltaMovement(Vec3.ZERO);
            brain.tick(y.p);
            clock[0]++;
            boolean inSight = brain.threats().stream().anyMatch(t -> t.area().contains(y.p.position()));
            if (struck[0] < 0) {
                if (brain.state() == BossBrain.State.ACTIVE) struck[0] = clock[0];
                return;
            }
            y.check(inSight, (again[0] ? "Sin tener con qué mirar" : "Con el Gyo recién apagado") + " no ve el polen a los " + (clock[0] - struck[0]) + " ticks");
            y.check(Prick.felt(y.p) < 0, "Nota una punzada que no puede contestar");
            if (clock[0] < struck[0] + Prick.delay(y.p) + 10) return;
            y.check(!Unseen.looks(y.p), "Sigue mirando, y así no se prueba nada");
            if (!again[0]) {
                again[0] = true;
                y.cap.setHunterXP(NenProgression.xpForLevel(SkillTree.EN.getRequiredLevel() - 1));
                NenProgression.recalculate(y.cap);
                y.check(!Prick.canAnswer(y.p), "Con el Gyo recargando y sin En aún podría mirar");
                round.run();
                return;
            }
            brain.close();
            y.done();
        });
    }

    /** Un cazador renegado esconde el golpe, avisa con la punzada y da en el sitio. A quien aún no tiene Gyo no se le hace. */
    @GameTest(template = FLOOR, batch = "in_enemigos", timeoutTicks = 600)
    public static void someFoesHideTheirs(GameTestHelper helper) {
        Yard y = new Yard(helper, NenType.ENHANCER);
        double chance = NenConfig.COMMON.inFoeChance.get();
        NenConfig.COMMON.inFoeChance.set(1.0);
        y.check(Prick.canAnswer(y.p), "A nivel " + LEVEL + " no podría destaparlo");
        INenCapability young = NenCapabilityProvider.get(y.p);
        young.setHunterXP(NenProgression.xpForLevel(SkillTree.GYO.getRequiredLevel() - 1));
        NenProgression.recalculate(young);
        y.check(!Prick.canAnswer(y.p), "Se le esconden cosas a quien no tiene Gyo");
        young.setHunterXP(NenProgression.xpForLevel(LEVEL));
        NenProgression.recalculate(young);
        WorldNpcEntity foe = Objects.requireNonNull(ModWorldNpcs.CAZADOR_RENEGADO.get().spawn(y.level, BlockPos.containing(y.spot.add(0, 0, 5)), MobSpawnType.EVENT));
        Objects.requireNonNull(foe.getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(0); // que no llegue a pegar con la mano
        int[] clock = {0}, felt = {-1};
        helper.onEachTick(() -> {
            int t = clock[0]++;
            foe.setTarget(y.p);
            foe.setHealth(foe.getMaxHealth());
            y.p.doTick();
            if (felt[0] < 0) {
                y.p.setHealth(y.p.getMaxHealth());
                if (Prick.felt(y.p) >= 0) felt[0] = t;
                else if (t > 500) {
                    NenConfig.COMMON.inFoeChance.set(chance);
                    helper.fail("En 25 segundos no esconde ningún golpe");
                }
                return;
            }
            boolean hurt = y.p.getHealth() < y.p.getMaxHealth();
            if (!hurt && t < felt[0] + Prick.delay(y.p) + 10) return;
            NenConfig.COMMON.inFoeChance.set(chance);
            y.check(hurt, "El golpe escondido no le da a quien no se mueve");
            y.check(t - felt[0] >= NenConfig.COMMON.inPrickTicks.get() - 2, "Cae a los " + (t - felt[0]) + " ticks de la punzada");
            y.done();
        });
    }
}
