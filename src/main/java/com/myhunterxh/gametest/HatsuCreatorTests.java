package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.CastAnim;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuCasting;
import com.myhunterxh.hatsu.custom.Counterpart;
import com.myhunterxh.hatsu.custom.CustomEffect;
import com.myhunterxh.hatsu.custom.CustomHatsuData;
import com.myhunterxh.hatsu.custom.CustomHatsuTechnique;
import com.myhunterxh.hatsu.custom.Craft;
import com.myhunterxh.hatsu.custom.HatsuBalance;
import com.myhunterxh.hatsu.custom.HatsuCreatorUnlock;
import com.myhunterxh.hatsu.custom.HatsuDial;
import com.myhunterxh.hatsu.custom.HatsuDraft;
import com.myhunterxh.hatsu.custom.Teaching;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.EnumSet;

/** Pruebas del Creador de Hatsus: las cuentas, los códigos y lo que hace de verdad una técnica propia. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HatsuCreatorTests {

    private static final String FLOOR = "test_floor";

    /** Quien ha superado las ocho Calamidades. */
    private static final Craft MASTER = new Craft(40, EnumSet.allOf(Teaching.class), 0);

    private HatsuCreatorTests() {}

    private static HatsuDraft draft(HatsuCastMode mode, CustomEffect... effects) {
        return draft(Craft.NOVICE, mode, effects);
    }

    private static HatsuDraft draft(Craft craft, HatsuCastMode mode, CustomEffect... effects) {
        HatsuDraft d = new HatsuDraft(NenType.EMITTER, craft);
        d.setCastMode(mode);
        for (CustomEffect e : effects) if (!d.effects().contains(e)) d.toggle(e);
        for (CustomEffect e : CustomEffect.values()) if (d.effects().contains(e) && !java.util.List.of(effects).contains(e)) d.toggle(e);
        return d;
    }

    /** La de partida es gratis; cada ajuste llega a su sitio; lo que no se usa ni cuenta ni se guarda. */
    @GameTest(template = FLOOR)
    public static void creatorCountsOnlyWhatIsUsed(GameTestHelper helper) {
        for (NenType type : NenType.values()) {
            CustomHatsuData fresh = new HatsuDraft(type).build();
            if (HatsuBalance.advantageCost(fresh, type) > 0.001 || HatsuBalance.validate(fresh, type, Craft.NOVICE) != null) {
                helper.fail("La técnica de partida de " + type + " cuesta " + HatsuBalance.advantageCost(fresh, type));
            }
        }
        for (HatsuDial dial : HatsuDial.values()) {
            for (CustomEffect effect : CustomEffect.values()) {
                HatsuDraft d = draft(MASTER, HatsuCastMode.CHARGE, effect);
                double most = MASTER.most(dial);
                double cost = HatsuBalance.advantageCost(d.build(), NenType.EMITTER);
                d.set(dial, most);
                boolean used = d.dials().contains(dial);
                if (Math.abs(dial.of(d.build()) - (used ? most : dial.neutral)) > 0.001) {
                    helper.fail(dial + " con " + effect + " vale " + dial.of(d.build()));
                }
                if (!used && Math.abs(HatsuBalance.advantageCost(d.build(), NenType.EMITTER) - cost) > 0.001) {
                    helper.fail(dial + " cuesta puntos sin que " + effect + " lo use");
                }
            }
            if (Math.abs(dial.snap(dial.start(), MASTER) - dial.start()) > 0.001) helper.fail(dial + " no puede volver a su punto de partida");
        }
        // Una contraparte que no quita nada no da puntos ni se guarda; dos que se anulan no van juntas.
        HatsuDraft d = draft(HatsuCastMode.INSTANT, CustomEffect.PROJECTILE);
        d.toggle(Counterpart.SHORT_RANGE);
        d.toggle(Counterpart.LONG_CHARGE);
        if (HatsuBalance.counterpartCredit(d.build()) != 0) helper.fail("Dan puntos contrapartes que no quitan nada");
        d.toggle(Counterpart.NIGHT_ONLY);
        d.toggle(Counterpart.DAY_ONLY);
        if (d.oaths().contains(Counterpart.NIGHT_ONLY) || !d.oaths().contains(Counterpart.DAY_ONLY)) helper.fail("De noche y de día a la vez");
        if (d.toggle(CustomEffect.PROJECTILE)) helper.fail("Se puede quedar sin efectos");
        helper.succeed();
    }

    /** Un código va y vuelve igual, y uno retocado no cuela valores imposibles ni otro tipo. */
    @GameTest(template = FLOOR)
    public static void creatorCodesCannotCheat(GameTestHelper helper) {
        HatsuDraft d = draft(HatsuCastMode.CHANNELED, CustomEffect.BEAM, CustomEffect.ZONE);
        d.setName("Aliento");
        d.set(HatsuDial.DAMAGE, 11);
        d.set(HatsuDial.BEAM_ANGLE, 34);
        d.toggle(Counterpart.STORM_ONLY);
        CustomHatsuData mine = d.build(), read = CustomHatsuData.importFrom(mine.export());
        if (!mine.equals(read)) helper.fail("El código no devuelve la misma técnica: " + read);
        if (!mine.equals(HatsuDraft.from(read, NenType.EMITTER, Craft.NOVICE).build())) helper.fail("Al seguir editándola cambia sola");

        CustomHatsuData forged = new CustomHatsuData("x".repeat(200), NenType.SPECIALIST, HatsuCastMode.INSTANT,
                java.util.List.of(CustomEffect.PROJECTILE), 9_000F, 500, 80, Float.NaN, 90_000, 400, 90, true, 50F, 90, 60,
                mine.zoneKind(), -30F, -500, 0, java.util.List.of(), mine.animStyle(), 40, 300, 900F, true, 400, 90, 30F, 9F, 80, 7F, true);
        CustomHatsuData clean = HatsuDraft.from(forged, NenType.EMITTER, MASTER).build();
        if (clean.type() != NenType.EMITTER || clean.name().length() > HatsuDraft.NAME_LENGTH) helper.fail("Entra con otro tipo o con un nombre enorme");
        for (HatsuDial dial : HatsuDial.values()) {
            double v = dial.of(clean);
            if (!(v == dial.neutral || v >= dial.min && v <= MASTER.most(dial) + 0.001)) helper.fail(dial + " se cuela con " + v);
        }
        if (HatsuBalance.validate(clean, NenType.EMITTER, new Craft(30, EnumSet.allOf(Teaching.class), 0)) == null) helper.fail("Una técnica trucada pasa por equilibrada");
        helper.succeed();
    }

    /** Cada Calamidad enseña una cosa; sin ella no se puede usar, ni aunque llegue en un código. */
    @GameTest(template = FLOOR)
    public static void calamitiesTeachTheCreator(GameTestHelper helper) {
        for (Teaching t : Teaching.values()) {
            INenCapability cap = new com.myhunterxh.nen.capability.NenCapability();
            if (Craft.of(cap).knows(t)) helper.fail(t + " se sabe sin haber salido");
            cap.expedition().addBreath(t.realm);
            Craft one = Craft.of(cap);
            if (one.taught().size() != 1 || !one.knows(t)) helper.fail("El Aliento de " + t.realm + " enseña " + one.taught());
            if (one.budget() <= Craft.NOVICE.budget() || one.most(HatsuDial.DAMAGE) > HatsuDial.DAMAGE.max == t.isOuter()) helper.fail(t + " no da puntos, o sube el daño cuando no toca");
            int opens = 0;
            for (CustomEffect e : CustomEffect.values()) if (e.teaching == t) opens++;
            for (HatsuDial d : HatsuDial.values()) if (d.teaching == t) opens++;
            for (Counterpart c : Counterpart.values()) if (c.teaching == t) opens++;
            if (opens != 1) helper.fail(t + " abre " + opens + " cosas");
        }
        HatsuDraft all = draft(MASTER, HatsuCastMode.CHARGE, CustomEffect.SEED);
        all.set(HatsuDial.ECHO, 0.4);
        all.set(HatsuDial.MARK, 0.3);
        all.set(HatsuDial.SHIELD, 4);
        all.set(HatsuDial.DAMAGE, 99);
        all.set(HatsuDial.EMBER, 9);
        all.toggle(Counterpart.BLOOD);
        all.toggle(Counterpart.COMPASS);
        CustomHatsuData full = all.build();
        if (!full.effects().contains(CustomEffect.SEED) || full.echo() < 0.39F || full.mark() < 0.29F || full.shield() != 4
                || full.damage() != 50 || Math.abs(full.ember() - 0.2F) > 0.001 || !full.counterparts().contains(Counterpart.COMPASS) || !full.counterparts().contains(Counterpart.BLOOD)) helper.fail("Quien lo sabe todo no puede usarlo: " + full);
        CustomHatsuData bare = HatsuDraft.from(CustomHatsuData.importFrom(full.export()), NenType.EMITTER, Craft.NOVICE).build();
        if (bare.effects().contains(CustomEffect.SEED) || bare.effects().isEmpty() || bare.echo() > 0 || bare.mark() > 0 || bare.shield() > 0 || bare.ember() > 0 || bare.mirror() || bare.counterparts().contains(Counterpart.COMPASS)
                || bare.damage() > 40 || bare.counterparts().contains(Counterpart.BLOOD)) helper.fail("Un código enseña lo que no se sabe: " + bare);
        // Los que ya estaban guardados antes de esto se leen igual.
        var old = new HatsuDraft(NenType.EMITTER).build().toNbt();
        for (String key : new String[] {"echo", "mark", "shield", "ember", "mirror"}) old.remove(key);
        if (!CustomHatsuData.fromNbt(old).equals(new HatsuDraft(NenType.EMITTER).build())) helper.fail("Los Hatsus guardados antes cambian al leerlos");
        helper.succeed();
    }

    /** Un jugador de prueba mirando a un gólem y con otro a la espalda. */
    private static ServerPlayer between(GameTestHelper helper, net.minecraft.world.entity.LivingEntity[] foes) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        Vec3 spot = helper.absoluteVec(new Vec3(3.5, 2, 3.5));
        p.moveTo(spot.x, spot.y, spot.z, 0, 0);
        foes[0] = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.IRON_GOLEM, new Vec3(3.5, 2, 6));
        foes[1] = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.IRON_GOLEM, new Vec3(3.5, 2, 1));
        for (var foe : foes) ((net.minecraft.world.entity.Mob) foe).setNoAi(true); // si no, caen al suelo durante la espera y se salen del rayo
        return p;
    }

    /** Lo que enseñan las tres de fuera: el reflejo da también al de detrás, la brasa premia repetir y el compás, entrar a tiempo. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void outerCalamitiesTeachTricks(GameTestHelper helper) {
        var foes = new net.minecraft.world.entity.LivingEntity[2];
        ServerPlayer p = between(helper, foes);
        INenCapability cap = NenCapabilityProvider.get(p);
        String id = HatsuLookup.slotId(0);
        HatsuDraft d = draft(MASTER, HatsuCastMode.INSTANT, CustomEffect.BEAM);
        d.set(HatsuDial.RANGE, 4);
        d.set(HatsuDial.MIRROR, 1);
        d.set(HatsuDial.EMBER, 0.2);
        cap.setCustomHatsu(id, d.build());
        CustomHatsuTechnique tech = new CustomHatsuTechnique(id, d.build());
        float yaw = p.getYRot();
        float[] first = hits(p, cap, tech, foes);
        if (first[0] <= 0 || Math.abs(first[0] - first[1]) > 0.01) helper.fail("El reflejo quita " + first[1] + ", y de frente " + first[0]);
        if (p.getYRot() != yaw) helper.fail("Se queda mirando hacia atrás");
        float[] again = hits(p, cap, tech, foes);
        if (Math.abs(again[0] - first[0]) > 0.01) helper.fail("La brasa prende con la misma tanda: " + first[0] + " y " + again[0]);
        d.set(HatsuDial.EMBER, 0);
        d.set(HatsuDial.MIRROR, 0);
        d.toggle(Counterpart.COMPASS);
        CustomHatsuTechnique song = new CustomHatsuTechnique(HatsuLookup.slotId(1), d.build());
        helper.runAfterDelay(com.myhunterxh.hatsu.custom.Marks.KINDLE + 5, () -> {
            float[] ember = hits(p, cap, tech, foes);
            if (Math.abs(ember[0] / first[0] - 1.2) > 0.02) helper.fail("Con la brasa quita " + ember[0] + ", y sin ella " + first[0]);
            float[] late = hits(p, cap, song, foes);
            if (Math.abs(late[0] / first[0] - com.myhunterxh.hatsu.custom.Compass.LATE) > 0.02 || late[1] > 0) helper.fail("Fuera de compás quita " + late[0] + " y " + late[1]);
            helper.runAfterDelay(10, () -> {
                float[] onTime = hits(p, cap, song, foes);
                if (Math.abs(onTime[0] - first[0]) > 0.02) helper.fail("A tiempo quita " + onTime[0] + " en vez de " + first[0]);
                for (var foe : foes) foe.discard();
                p.server.getPlayerList().remove(p);
                helper.succeed();
            });
        });
    }

    /** Lo que le quita a cada uno un lanzamiento. */
    private static float[] hits(ServerPlayer p, INenCapability cap, CustomHatsuTechnique tech, net.minecraft.world.entity.LivingEntity[] foes) {
        float[] before = {foes[0].getHealth(), foes[1].getHealth()};
        for (var foe : foes) foe.invulnerableTime = 0;
        com.myhunterxh.hatsu.HatsuTechnique.asHatsu(tech.id(), () -> tech.execute(p, cap));
        return new float[] {before[0] - foes[0].getHealth(), before[1] - foes[1].getHealth()};
    }

    /** El pacto de sangre cobra en vida y nunca mata. */
    @GameTest(template = FLOOR)
    public static void bloodIsPaidWithLife(GameTestHelper helper) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        Vec3 spot = helper.absoluteVec(new Vec3(3.5, 2, 1.5));
        p.moveTo(spot.x, spot.y, spot.z, 0, 0);
        HatsuDraft d = draft(MASTER, HatsuCastMode.CHARGE, CustomEffect.BEAM);
        d.set(HatsuDial.RANGE, 4);
        d.toggle(Counterpart.BLOOD);
        CustomHatsuTechnique tech = new CustomHatsuTechnique(HatsuLookup.slotId(0), d.build());
        INenCapability cap = NenCapabilityProvider.get(p);
        if (tech.costFor(NenType.EMITTER) > 0) helper.fail("El pacto de sangre gasta aura");
        p.setHealth(20);
        if (!tech.executeCharged(p, cap, 1) || p.getHealth() >= 19 || p.getHealth() < 4) helper.fail("Con 20 de vida se queda en " + p.getHealth());
        p.setHealth(1.5F);
        if (tech.executeCharged(p, cap, 1) || p.getHealth() != 1.5F) helper.fail("Sale sin vida para pagarla: queda " + p.getHealth());
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** Esperar tiene premio: el conjuro pega más que al instante, y menos que una carga completa. */
    @GameTest(template = FLOOR)
    public static void waitingPaysOff(GameTestHelper helper) {
        float instant = damageOf(helper, HatsuCastMode.INSTANT, 0), tap = damageOf(helper, HatsuCastMode.CHARGE, 0);
        float incantation = damageOf(helper, HatsuCastMode.CAST_TIME, 0), full = damageOf(helper, HatsuCastMode.CHARGE, 1);
        if (instant <= 0 || Math.abs(instant - tap) > 0.01) helper.fail("Al instante " + instant + ", un toque " + tap);
        if (!(incantation > instant && incantation < full)) {
            helper.fail("Al instante " + instant + ", conjuro " + incantation + ", carga completa " + full);
        }
        helper.succeed();
    }

    /** El Creador se abre al vencer a uno de los tres primeros jefes, y no antes ni con los demás. */
    @GameTest(template = FLOOR)
    public static void creatorOpensWithAFirstBoss(GameTestHelper helper) {
        var order = com.myhunterxh.boss.Bosses.ordered();
        for (int i = 0; i < order.size(); i++) {
            INenCapability cap = new com.myhunterxh.nen.capability.NenCapability();
            cap.setNenUnlocked(true);
            cap.setHunterXP(NenProgression.xpForLevel(20));
            NenProgression.recalculate(cap);
            if (HatsuCreatorUnlock.slotsFor(cap) != 0) helper.fail("El Creador está abierto sin vencer a nadie");
            cap.markBossDefeated(order.get(i).id());
            int slots = HatsuCreatorUnlock.slotsFor(cap);
            if (slots != (i < 3 ? 3 : 0)) helper.fail("Al vencer a " + order.get(i).id() + " hay " + slots + " huecos");
        }
        // Quien ya tenía un Hatsu propio de antes no lo pierde.
        INenCapability old = new com.myhunterxh.nen.capability.NenCapability();
        old.setCustomHatsu(HatsuLookup.slotId(0), new HatsuDraft(NenType.EMITTER).build());
        if (HatsuCreatorUnlock.slotsFor(old) != 1) helper.fail("Se cierra el Creador a quien ya tenía un Hatsu propio");
        helper.succeed();
    }

    /** Lo que quita de verdad un rayo propio a un muñeco que está delante. */
    private static float damageOf(GameTestHelper helper, HatsuCastMode mode, float charge) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        Vec3 spot = helper.absoluteVec(new Vec3(3.5, 2, 1.5));
        p.moveTo(spot.x, spot.y, spot.z, 0, 0);
        var dummy = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.IRON_GOLEM, new Vec3(3.5, 2, 4.5));
        float before = dummy.getHealth();
        HatsuDraft beam = draft(mode, CustomEffect.BEAM);
        beam.set(HatsuDial.RANGE, 4); // que no llegue a las pruebas de al lado
        CustomHatsuTechnique tech = new CustomHatsuTechnique(HatsuLookup.slotId(0), beam.build());
        INenCapability cap = NenCapabilityProvider.get(p);
        if (mode == HatsuCastMode.CHARGE) tech.executeCharged(p, cap, charge);
        else tech.execute(p, cap);
        float taken = before - dummy.getHealth();
        dummy.discard();
        p.server.getPlayerList().remove(p);
        return taken;
    }

    /** Canalizada: golpea a pulsos, cura una sola vez y paga sus contrapartes al soltar. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void channelledOwnHatsuIsFair(GameTestHelper helper) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        Vec3 spot = helper.absoluteVec(new Vec3(3.5, 2, 3.5));
        p.moveTo(spot.x, spot.y, spot.z, 0, 0);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.EMITTER);
        cap.setHunterXP(NenProgression.xpForLevel(30));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());

        HatsuDraft d = draft(HatsuCastMode.CHANNELED, CustomEffect.PULL);
        d.set(HatsuDial.SELF_HEAL, 4);
        d.toggle(Counterpart.POST_LOCK);
        d.toggle(Counterpart.LONG_COOLDOWN);
        String id = HatsuLookup.slotId(0);
        cap.setCustomHatsu(id, d.build());
        cap.learnHatsu(id);
        int pulse = NenConfig.COMMON.customChannelPulse.get();

        CustomHatsuTechnique tech = new CustomHatsuTechnique(id, d.build());
        p.setHealth(4);
        for (int t = 0; t < pulse * 4; t++) tech.onChannelTick(p, cap, t);
        if (Math.abs(p.getHealth() - 8) > 0.01) helper.fail("Cuatro pulsos curan hasta " + p.getHealth() + " en vez de 8");

        cap.setCastingHatsu(id);
        cap.setCastProgress(pulse * 2);
        HatsuCasting.release(p, cap);
        if (cap.getHatsuCooldown(id) < d.build().cooldownTicks()) helper.fail("La recarga larga no se suma: " + cap.getHatsuCooldown(id));
        CustomHatsuTechnique other = new CustomHatsuTechnique(HatsuLookup.slotId(1), new HatsuDraft(NenType.EMITTER).build());
        if (com.myhunterxh.hatsu.custom.CustomHatsuCast.canCast(p, cap, other) == null) helper.fail("No se paga «te bloquea» al canalizar");
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** Francotirador clava al jugador también mientras carga, que es como se lanzan casi todas. */
    @GameTest(template = FLOOR)
    public static void sniperRootsWhileCharging(GameTestHelper helper) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.EMITTER);
        HatsuDraft d = draft(HatsuCastMode.CHARGE, CustomEffect.PROJECTILE);
        d.toggle(Counterpart.SNIPER);
        String id = HatsuLookup.slotId(0);
        cap.setCustomHatsu(id, d.build());
        cap.learnHatsu(id);
        HatsuCasting.serverTick(p, cap);
        if (p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) helper.fail("Clavado sin estar cargando");
        CastAnim.beginCharge(p, new CustomHatsuTechnique(id, d.build()));
        HatsuCasting.serverTick(p, cap);
        if (!p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) helper.fail("Francotirador deja moverse mientras se carga");
        CastAnim.cancelCharge(p);
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }
}
