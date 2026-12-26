package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.company.Clan;
import com.myhunterxh.company.ClanActions;
import com.myhunterxh.company.ClanDebug;
import com.myhunterxh.company.Clans;
import com.myhunterxh.company.Escort;
import com.myhunterxh.company.Job;
import com.myhunterxh.company.Member;
import com.myhunterxh.entity.ClanMemberEntity;
import com.myhunterxh.hatsu.element.Element;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.technique.Stances;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.Locale;

/** Alguien del clan va contigo: ayuda sin rematar, no muere, aprende, y lo que lleva no se pierde. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EscortTests {

    private static final String FLOOR = "test_floor";
    /** Lo que tarda en aparecer, y lo que se le da para llegar y pegar. */
    private static final int BEAT = 25;

    private EscortTests() {}

    // ── Escenario ─────────────────────────────────────────────────────────────

    /** Un clan que se está mudando: así no pone nada en el suelo de las demás pruebas. */
    private static Clan clan(GameTestHelper helper, ServerPlayer p) {
        BlockPos at = helper.absolutePos(new BlockPos(0, 2, 0));
        Clan clan = ClanDebug.found(p, at);
        clan.banner = null;
        helper.getLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        return clan;
    }

    private static Member with(ServerPlayer p, Clan clan, NenType type, int power) {
        Member m = ClanDebug.company(p, clan, type);
        Arrays.fill(m.attributes, power);
        return m;
    }

    /** Su figura, puesta en medio de la sala. */
    private static ClanMemberEntity body(GameTestHelper helper, ServerPlayer p) {
        Escort e = Escort.of(p);
        if (e == null || e.body() == null || e.body().isRemoved()) {
            helper.fail("No ha venido");
            throw new IllegalStateException();
        }
        Vec3 at = helper.absoluteVec(new Vec3(3.5, 2, 3.5));
        e.body().moveTo(at.x, at.y, at.z, 0, 0);
        return e.body();
    }

    private static Husk foe(GameTestHelper helper, double x, double z, double health) {
        Husk e = EntityType.HUSK.create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(x, 2, z));
        e.moveTo(at.x, at.y, at.z, 0, 0);
        e.setNoAi(true);
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        e.setHealth((float) health);
        helper.getLevel().addFreshEntity(e);
        return e;
    }

    /** Le pega quien juega. Devuelve lo que le quita. */
    private static float hit(ServerPlayer p, Husk e, float amount) {
        float before = e.getHealth();
        e.invulnerableTime = 0;
        e.hurt(p.damageSources().playerAttack(p), amount);
        return before - e.getHealth();
    }

    private static void bye(GameTestHelper helper, ServerPlayer p) {
        ClanDebug.forget(p);
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean right, String wrong) { if (!right) helper.fail(wrong); }

    // ── Pelear ────────────────────────────────────────────────────────────────

    /** Pega la parte que le toca de lo que pegas tú, a quien peleas tú y a nadie más, y nunca el último golpe. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void helpsAndNeverFinishes(GameTestHelper helper) {
        ServerPlayer p = HappeningTests.join(helper, 40);
        Member m = with(p, clan(helper, p), NenType.EMITTER, 100);
        Husk foe = foe(helper, 5.5, 5.5, 1000), other = foe(helper, 5.5, 1.5, 1000);
        float[] was = new float[2];
        helper.startSequence().thenExecuteAfter(BEAT, () -> {
            body(helper, p);
            check(helper, other.getHealth() == 1000 && foe.getHealth() == 1000, "Empieza peleas");
            was[0] = hit(p, foe, 40);
            was[1] = foe.getHealth();
        }).thenExecuteAfter(BEAT - 6, () -> { // un golpe suyo
            double share = (was[1] - foe.getHealth()) / was[0];
            MyHunterXH.LOGGER.info(String.format(Locale.ROOT, "ESCOLTA nivel 40, entrenamiento 100: pegas %.1f, pega %.1f (%.0f %%)", was[0], was[1] - foe.getHealth(), share * 100));
            check(helper, share > Escort.share(m) * 0.5 && share < Escort.share(m) * 1.02, "Pega un " + share + " de lo tuyo");
            check(helper, other.getHealth() == 1000, "Pega a quien nadie ha tocado");
            foe.setHealth(6);
            hit(p, foe, 0.5F);
        }).thenExecuteAfter(80, () -> {
            check(helper, foe.isAlive() && foe.getHealth() <= 1.01F, "Tenía que dejarlo a punto, y le queda " + foe.getHealth());
            // En Zetsu nadie pelea.
            INenCapability cap = NenCapabilityProvider.get(p);
            Stances.enter(p, cap, NenTechnique.ZETSU);
            hit(p, other, 1);
            was[1] = other.getHealth();
        }).thenExecuteAfter(BEAT, () -> {
            check(helper, other.getHealth() == was[1], "Pelea aunque vayas en Zetsu");
            bye(helper, p);
        });
    }

    /** Se cuentan golpes, no vida; al último se va a casa a descansar, y la mochila se queda como estaba. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void goesHomeInsteadOfDying(GameTestHelper helper) {
        ServerPlayer p = HappeningTests.join(helper, 40);
        Clan clan = clan(helper, p);
        Member m = with(p, clan, NenType.CONJURER, 1);
        Clans.of(p.server).pack(p.getUUID()).setItem(4, Items.DIAMOND.getDefaultInstance());
        Husk foe = foe(helper, 5.5, 3.5, 20);
        int[] blows = new int[1];
        helper.startSequence().thenExecuteAfter(BEAT, () -> {
            ClanMemberEntity e = body(helper, p);
            check(helper, !e.hurt(p.damageSources().playerAttack(p), 10), "Le hace daño su propia gente");
            while (!e.isRemoved() && blows[0] < 100) {
                e.invulnerableTime = 0;
                e.hurt(foe.damageSources().mobAttack(foe), 5000);
                blows[0]++;
            }
            MyHunterXH.LOGGER.info("ESCOLTA recién llegada aguanta {} golpes", blows[0]);
            check(helper, blows[0] >= NenConfig.COMMON.escortBlowsLeast.get() && blows[0] <= NenConfig.COMMON.escortBlowsLeast.get() + 2, "Aguanta " + blows[0]);
            check(helper, clan.members.contains(m) && m.away == 0 && m.hurt > 0, "No se ha ido a casa a descansar: " + m.away + ", " + m.hurt);
            check(helper, Escort.of(p) == null, "Sigue contigo");
            ClanActions.act(p, "escort|" + m.id, BlockPos.ZERO);
            check(helper, m.away == 0, "Vuelve sin haber descansado");
            check(helper, Clans.of(p.server).pack(p.getUUID()).getItem(4).is(Items.DIAMOND), "Se ha perdido lo que llevaba");
            foe.discard();
            bye(helper, p);
        });
    }

    /** Lo suyo, tipo por tipo. */
    @GameTest(template = FLOOR, timeoutTicks = 600)
    public static void eachTypeHasItsOwn(GameTestHelper helper) {
        ServerPlayer p = HappeningTests.join(helper, 40);
        INenCapability cap = NenCapabilityProvider.get(p);
        Member m = with(p, clan(helper, p), NenType.ENHANCER, 50);
        GameTestSequence run = helper.startSequence().thenIdle(BEAT);
        for (NenType type : NenType.hexagon()) {
            Husk[] foe = new Husk[1];
            boolean[] bound = new boolean[1];
            run = run.thenExecute(() -> {
                m.type = type;
                foe[0] = foe(helper, 5.5, 3.5, 1000);
                foe[0].setTarget(p);
                body(helper, p);
                hit(p, foe[0], 1);
                cap.setCurrentAura(0);
                Escort.of(p).hurry();
            }).thenExecuteAfter(6, () -> bound[0] = foe[0].hasEffect(ModEffects.BOUND)).thenExecuteAfter(BEAT, () -> {
                Husk e = foe[0];
                boolean done = switch (type) {
                    case ENHANCER -> e.getTarget() == Escort.of(p).body();
                    case TRANSMUTER -> Element.AGUA.isOn(e);
                    case EMITTER -> e.getHealth() < 999; // su sitio es de lejos; lo demás ya lo mira la otra prueba
                    case CONJURER -> bound[0];
                    case MANIPULATOR -> e.hasEffect(MobEffects.CONFUSION);
                    case SPECIALIST -> cap.getCurrentAura() >= cap.getMaxAura() * NenConfig.COMMON.escortAura.get();
                    default -> false;
                };
                check(helper, done, type + " no hace lo suyo");
                e.discard();
            });
        }
        run.thenExecute(() -> bye(helper, p));
    }

    // ── Ir y venir ────────────────────────────────────────────────────────────

    /** Aprende de lo que cae a su lado, con un tope al día. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void learnsByYourSide(GameTestHelper helper) {
        ServerPlayer p = HappeningTests.join(helper, 40);
        Member m = with(p, clan(helper, p), NenType.ENHANCER, 20);
        helper.startSequence().thenExecuteAfter(BEAT, () -> {
            body(helper, p);
            int each = NenConfig.COMMON.escortLearnFoes.get(), most = NenConfig.COMMON.escortLearnDaily.get(), before = Arrays.stream(m.attributes).sum();
            for (int i = 1; i <= each * (most + 2); i++) {
                hit(p, foe(helper, 5.5, 3.5, 20), 100_000);
                int learnt = Arrays.stream(m.attributes).sum() - before;
                if (learnt != Math.min(most, i / each)) {
                    helper.fail("Con " + i + " enemigos ha aprendido " + learnt);
                    return;
                }
            }
            bye(helper, p);
        });
    }

    /** No está donde no puede estar, vuelve después, espera si se le pide, y al cerrar el mundo no se pierde ni ella ni lo que lleva. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void comesAndGoes(GameTestHelper helper) {
        ServerPlayer p = HappeningTests.join(helper, 40);
        Clan clan = clan(helper, p);
        Member m = with(p, clan, NenType.ENHANCER, 20);
        ClanMemberEntity[] first = new ClanMemberEntity[1];
        helper.startSequence().thenExecuteAfter(BEAT, () -> {
            first[0] = body(helper, p);
            p.setGameMode(GameType.SPECTATOR);
        }).thenExecuteAfter(BEAT, () -> {
            check(helper, first[0].isRemoved() && m.away == Member.ESCORT, "Sigue donde no puede estar");
            p.setGameMode(GameType.SURVIVAL);
        }).thenExecuteAfter(BEAT, () -> {
            body(helper, p);
            ClanActions.act(p, "stay", BlockPos.ZERO);
            check(helper, m.waits, "No espera");
            Clans clans = Clans.of(p.server);
            clans.pack(p.getUUID()).setItem(26, Items.DIAMOND.getDefaultInstance());
            Clans after = ClanDebug.reopened(clans, p.registryAccess());
            check(helper, after.pack(p.getUUID()).getItem(26).is(Items.DIAMOND), "La mochila no se guarda");
            Clan copy = after.owned(p);
            copy.second(p.getRandom());
            check(helper, copy.escort() != null && copy.escort().id.equals(m.id), "Al volver al mundo ya no va contigo");
            ClanActions.act(p, "home", BlockPos.ZERO);
            check(helper, m.away == 0 && Escort.of(p) == null, "No vuelve a casa");
            bye(helper, p);
        });
    }

    /** Su puesto lo cubre otra persona, y al volver no sobra nadie. */
    @GameTest(template = FLOOR)
    public static void theClanGoesOn(GameTestHelper helper) {
        ServerPlayer p = HappeningTests.join(helper, 40);
        Clan clan = clan(helper, p);
        Member builder = clan.members.stream().filter(m -> m.job == Job.CONSTRUCTOR).findFirst().orElseThrow();
        ClanActions.act(p, "escort|" + builder.id, BlockPos.ZERO);
        check(helper, builder.away == 0, "Va sin licencia");
        builder.stars = 0;
        ClanActions.act(p, "escort|" + builder.id, BlockPos.ZERO);
        check(helper, builder.away == Member.ESCORT, "No va con licencia");
        check(helper, clan.members.stream().anyMatch(m -> m != builder && m.job == Job.CONSTRUCTOR), "Nadie cubre su puesto");
        ClanActions.act(p, "home", BlockPos.ZERO);
        check(helper, clan.taken(Job.CONSTRUCTOR) <= clan.places(Job.CONSTRUCTOR) && clan.taken(Job.CONSTRUCTOR) > 0, "Constructores: " + clan.taken(Job.CONSTRUCTOR));
        bye(helper, p);
    }
}
