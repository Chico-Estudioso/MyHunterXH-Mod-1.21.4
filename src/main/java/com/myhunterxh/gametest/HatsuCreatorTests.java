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
import com.myhunterxh.hatsu.custom.HatsuBalance;
import com.myhunterxh.hatsu.custom.HatsuCreatorUnlock;
import com.myhunterxh.hatsu.custom.HatsuDial;
import com.myhunterxh.hatsu.custom.HatsuDraft;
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

/** Pruebas del Creador de Hatsus: las cuentas, los códigos y lo que hace de verdad una técnica propia. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HatsuCreatorTests {

    private static final String FLOOR = "test_floor";

    private HatsuCreatorTests() {}

    private static HatsuDraft draft(HatsuCastMode mode, CustomEffect... effects) {
        HatsuDraft d = new HatsuDraft(NenType.EMITTER);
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
            if (HatsuBalance.advantageCost(fresh, type) > 0.001 || HatsuBalance.validate(fresh, type, 0) != null) {
                helper.fail("La técnica de partida de " + type + " cuesta " + HatsuBalance.advantageCost(fresh, type));
            }
        }
        for (HatsuDial dial : HatsuDial.values()) {
            for (CustomEffect effect : CustomEffect.values()) {
                HatsuDraft d = draft(HatsuCastMode.CHARGE, effect);
                double cost = HatsuBalance.advantageCost(d.build(), NenType.EMITTER);
                d.set(dial, dial.max);
                boolean used = d.dials().contains(dial);
                if (Math.abs(dial.of(d.build()) - (used ? dial.max : dial.neutral)) > 0.001) {
                    helper.fail(dial + " con " + effect + " vale " + dial.of(d.build()));
                }
                if (!used && Math.abs(HatsuBalance.advantageCost(d.build(), NenType.EMITTER) - cost) > 0.001) {
                    helper.fail(dial + " cuesta puntos sin que " + effect + " lo use");
                }
            }
            if (Math.abs(dial.snap(dial.start()) - dial.start()) > 0.001) helper.fail(dial + " no puede volver a su punto de partida");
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
        if (!mine.equals(HatsuDraft.from(read, NenType.EMITTER).build())) helper.fail("Al seguir editándola cambia sola");

        CustomHatsuData forged = new CustomHatsuData("x".repeat(200), NenType.SPECIALIST, HatsuCastMode.INSTANT,
                java.util.List.of(CustomEffect.PROJECTILE), 9_000F, 500, 80, Float.NaN, 90_000, 400, 90, true, 50F, 90, 60,
                mine.zoneKind(), -30F, -500, 0, java.util.List.of(), mine.animStyle(), 40, 300, 900F, true, 400, 90);
        CustomHatsuData clean = HatsuDraft.from(forged, NenType.EMITTER).build();
        if (clean.type() != NenType.EMITTER || clean.name().length() > HatsuDraft.NAME_LENGTH) helper.fail("Entra con otro tipo o con un nombre enorme");
        for (HatsuDial dial : HatsuDial.values()) {
            double v = dial.of(clean);
            if (!(v == dial.neutral || v >= dial.min && v <= dial.max)) helper.fail(dial + " se cuela con " + v);
        }
        if (HatsuBalance.validate(clean, NenType.EMITTER, 30) == null) helper.fail("Una técnica trucada pasa por equilibrada");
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
