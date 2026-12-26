package com.myhunterxh.gametest;

import com.google.gson.JsonParser;
import com.myhunterxh.hatsu.CastFocus;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.system.NenRegeneration;
import com.myhunterxh.nen.technique.EnHandler;
import com.myhunterxh.nen.technique.KenHandler;
import com.myhunterxh.nen.technique.KoHandler;
import com.myhunterxh.nen.technique.RenHandler;
import com.myhunterxh.nen.technique.Stances;
import com.myhunterxh.nen.technique.TenHandler;
import com.myhunterxh.nen.technique.ZetsuHandler;
import net.minecraft.world.entity.ai.attributes.Attributes;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.RivalSheet;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.RivalSheets;
import com.myhunterxh.network.SyncNenDataPacket;
import com.myhunterxh.phone.Bestiary;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.Arrays;

/** Pruebas de los atributos del Cazador y de la comparación con el enemigo. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AttributeTests {

    private static final String FLOOR = "test_floor";

    private AttributeTests() {}

    /** Todos los atributos a {@code value}: lo que se pueda entrenado y el resto en puntos. */
    private static void setAll(INenCapability cap, int value) {
        int trained = Math.min(value, NenConfig.COMMON.attrTrainedMax.get());
        for (HunterAttribute a : HunterAttribute.values()) {
            cap.setAttributeEffort(a, HunterAttributes.effortFor(trained));
            cap.setAttributePoints(a, value - trained);
        }
    }

    /** A1: sobreviven al guardado, a la muerte (copyFrom) y al viaje por la red. */
    @GameTest(template = FLOOR)
    public static void attributesPersist(GameTestHelper helper) {
        INenCapability cap = new NenCapability();
        int i = 1;
        for (HunterAttribute a : HunterAttribute.values()) {
            cap.setAttributeEffort(a, 100 * i);
            cap.setAttributePoints(a, i);
            cap.setAttributeEffortToday(a, 10 * i);
            i++;
        }
        cap.setAttributePointsEarned(33);
        cap.setAttributeDay(7);
        var registries = helper.getLevel().registryAccess();

        NenCapability loaded = new NenCapability();
        loaded.deserializeNBT(registries, ((NenCapability) cap).serializeNBT(registries));
        same(helper, "guardar y cargar", cap, loaded);
        if (loaded.getAttributeDay() != 7) helper.fail("No se guarda el día del tope diario");

        INenCapability copied = new NenCapability();
        copied.copyFrom(cap);
        same(helper, "copiar al morir", cap, copied);

        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries, ConnectionType.NEOFORGE);
        SyncNenDataPacket.CODEC.encode(buf, SyncNenDataPacket.of(1, cap));
        INenCapability synced = new NenCapability();
        SyncNenDataPacket.CODEC.decode(buf).applyTo(synced);
        same(helper, "sincronizar", cap, synced);
        if (buf.isReadable()) helper.fail("El paquete de sincronización deja bytes sin leer");
        helper.succeed();
    }

    private static void same(GameTestHelper helper, String step, INenCapability a, INenCapability b) {
        if (!HunterAttributes.pack(a).equals(HunterAttributes.pack(b))) {
            helper.fail("Atributos distintos al " + step + ": " + HunterAttributes.pack(a) + " -> " + HunterAttributes.pack(b));
        }
    }

    /** A2: la curva encaja con su inversa, y los topes diario y total se respetan. */
    @GameTest(template = FLOOR)
    public static void trainingIsCapped(GameTestHelper helper) {
        int max = NenConfig.COMMON.attrTrainedMax.get();
        for (int n = 0; n <= max; n++) {
            if (HunterAttributes.trainedFor(HunterAttributes.effortFor(n)) != n) helper.fail("La curva falla en " + n);
            if (n > 0 && HunterAttributes.trainedFor(HunterAttributes.effortFor(n) - 1) != n - 1) {
                helper.fail("La curva regala el punto " + n);
            }
        }
        INenCapability cap = new NenCapability();
        int daily = NenConfig.COMMON.attrEffortDailyCap.get();
        for (int i = 0; i < daily + 50; i++) HunterAttributes.addEffort(cap, HunterAttribute.AURA, 1);
        if (cap.getAttributeEffort(HunterAttribute.AURA) != daily) helper.fail("El tope diario no se respeta");
        for (int day = 0; day < 200; day++) {
            cap.setAttributeEffortToday(HunterAttribute.AURA, 0);
            HunterAttributes.addEffort(cap, HunterAttribute.AURA, daily);
        }
        if (HunterAttributes.trained(cap, HunterAttribute.AURA) != max) helper.fail("No llega al máximo entrenable");
        if (cap.getAttributeEffort(HunterAttribute.AURA) != HunterAttributes.effortFor(max)) {
            helper.fail("Sigue acumulando esfuerzo por encima del máximo");
        }
        helper.succeed();
    }

    /** A3: con Ten, la Resistencia decide el daño que recibe el jugador. Sin atributos nada cambia. */
    @GameTest(template = FLOOR)
    public static void enduranceDecidesTen(GameTestHelper helper) {
        INenCapability none = new NenCapability();
        if (HunterAttributes.meleeMult(none) != 1.0F || HunterAttributes.costMult(none) != 1.0F
                || HunterAttributes.maxAuraMult(none) != 1.0F || HunterAttributes.regenMult(none) != 1.0F) {
            helper.fail("Sin atributos los efectos deberían ser neutros");
        }
        float weak = damageTaken(helper, 0);
        float trained = damageTaken(helper, 100);
        // Nivel 39: Ten frena el 90 %. Sin entrenar se aprovecha el 55 % de eso.
        close(helper, "Resistencia 0", weak, 10.0F * (1.0F - 0.90F * 0.55F));
        close(helper, "Resistencia 100", trained, 10.0F * (1.0F - 0.90F));
        helper.succeed();
    }

    /** Las posturas: Ken aguanta más que Ryu y Ryu más que Ten; Ren defiende como Ten y es la que más pega. */
    @GameTest(template = FLOOR)
    public static void everyStanceHasItsPlace(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setNenUnlocked(true);
        cap.setHunterXP(NenProgression.xpForLevel(50));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        float maxAura = cap.getMaxAura();
        float[] defense = new float[NenTechnique.values().length], offense = new float[defense.length];
        for (NenTechnique t : NenTechnique.values()) {
            if (t == NenTechnique.NONE || t == NenTechnique.ZETSU) continue;
            Stances.enter(player, cap, t);
            defense[t.ordinal()] = Stances.defense(player, cap);
            offense[t.ordinal()] = Stances.offense(cap);
        }
        int ten = NenTechnique.TEN.ordinal(), ren = NenTechnique.REN.ordinal(), ken = NenTechnique.KEN.ordinal(),
                ryu = NenTechnique.RYU.ordinal();
        if (!(defense[ken] > defense[ryu] && defense[ryu] > defense[ten] && defense[ren] == defense[ten])) {
            helper.fail("Defensas fuera de orden: " + Arrays.toString(defense));
        }
        if (!(offense[ren] > offense[ryu] && offense[ryu] > offense[ten] && offense[ten] > 1 && offense[ken] == 0)) {
            helper.fail("Golpes fuera de orden: " + Arrays.toString(offense));
        }

        // Cambiar de postura con el Ren puesto lo termina de verdad: antes seguía ampliando el aura sin gastar.
        if (!RenHandler.activate(player, cap)) helper.fail("El Ren no se activa a nivel 50");
        for (int i = 0; i < 100; i++) RenHandler.tick(player, cap);
        if (cap.getMaxAura() <= maxAura) helper.fail("El Ren no amplía el aura");
        KenHandler.activate(player, cap);
        if (cap.getRenActiveTicks() != 0 || cap.getMaxAura() > maxAura + 0.01F) helper.fail("El Ren sigue contando en Ken");
        if (cap.getRenCooldownTicks() != RenHandler.cooldownFor(101)) {
            helper.fail("Recarga del Ren: " + cap.getRenCooldownTicks());
        }
        if (RenHandler.cooldownFor(20) >= RenHandler.cooldownFor(600)) helper.fail("La recarga no depende de lo aguantado");

        // El Zetsu suelta su velocidad al cambiar de postura y recupera más que el Ten.
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        float inTen;
        TenHandler.activate(player, cap);
        cap.setCurrentAura(10.0F);
        inTen = NenRegeneration.computeAuraDeltaPerTick(player, cap);
        ZetsuHandler.activate(player, cap);
        if (NenRegeneration.computeAuraDeltaPerTick(player, cap) <= inTen || inTen <= 0) helper.fail("Zetsu no recupera más que Ten");
        KenHandler.activate(player, cap);
        if (Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) > 1.0E-6) {
            helper.fail("La velocidad del Zetsu se queda puesta");
        }

        // El nivel manda en todas, también en En.
        cap.setHunterXP(0);
        NenProgression.recalculate(cap);
        if (EnHandler.activate(player, cap)) helper.fail("En se puede usar a nivel 1");
        helper.succeed();
    }

    /** Ko: el golpe armado se deshace a los 10 segundos y devuelve la mitad del aura. */
    @GameTest(template = FLOOR)
    public static void koFadesAndPaysBack(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setNenUnlocked(true);
        cap.setHunterXP(NenProgression.xpForLevel(40));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        if (!KoHandler.activate(player, cap)) helper.fail("El Ko no se activa a nivel 40");
        float spent = cap.getMaxAura() - cap.getCurrentAura();
        KoHandler.tick(player, cap);
        if (!cap.isKoArmed()) helper.fail("El Ko se deshace en el acto");
        cap.getHatsuCooldowns().clear(); // pasan los diez segundos
        KoHandler.tick(player, cap);
        if (cap.isKoArmed()) helper.fail("El Ko no se deshace nunca");
        close(helper, "Aura tras deshacerse el Ko", cap.getMaxAura() - cap.getCurrentAura(), spent / 2);
        helper.succeed();
    }

    /** Toda técnica tiene su postura, y toda postura su animación en tercera y en primera persona. */
    @GameTest(template = FLOOR)
    public static void everyTechniqueHasAPose(GameTestHelper helper) {
        for (HatsuTechnique t : HatsuRegistry.all()) {
            if (!CastFocus.isMapped(t.id())) helper.fail("Técnica sin postura en CastFocus: " + t.id());
        }
        for (String mau : com.myhunterxh.nen.mau.MauRegistry.allIds()) {
            if (!CastFocus.isMauMapped(mau)) helper.fail("Mau sin gesto en CastFocus: " + mau);
        }
        for (String file : new String[] {"nen_cast", "nen_cast_fp"}) {
            String path = "/assets/myhunterxh/player_animations/" + file + ".animation.json";
            try (var in = AttributeTests.class.getResourceAsStream(path)) {
                var clips = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
                        .getAsJsonObject("animations");
                for (CastFocus f : CastFocus.values()) {
                    for (String part : f.isQuick() ? new String[] {".release"} : new String[] {".charge", ".release"}) {
                        if (!clips.has(f.id + part)) helper.fail(file + " no tiene " + f.id + part);
                    }
                }
            } catch (IOException | RuntimeException e) {
                helper.fail("No se puede leer " + path + ": " + e);
            }
        }
        helper.succeed();
    }

    private static float damageTaken(GameTestHelper helper, int endurance) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setNenUnlocked(true);
        cap.setHunterXP(NenProgression.xpForLevel(39));
        setAll(cap, endurance);
        NenProgression.recalculate(cap);
        cap.setNenActivated(true);
        cap.setActiveTechnique(NenTechnique.TEN);
        float before = player.getHealth();
        player.hurt(player.damageSources().generic(), 10.0F);
        return before - player.getHealth();
    }

    /** Un jefe escondido en Zetsu, como Illumi, recibe lo mismo que aturdido: sin guardia, un golpe suelto le quitaba más de un tercio de la vida. */
    @GameTest(template = FLOOR)
    public static void hiddenBossIsOnlyStunned(GameTestHelper helper) {
        NenMentor boss = Teacher.ILLUMI.entity().create(helper.getLevel());
        INenCapability cap = NenCapabilityProvider.get(boss);
        cap.setNenUnlocked(true);
        cap.setHunterXP(NenProgression.xpForLevel(40));
        NenProgression.recalculate(cap);
        NenConfig cfg = NenConfig.COMMON;
        Stances.enter(boss, cap, NenTechnique.TEN);
        float whole = strike(helper, boss, cfg.bossGuard.get()), stunned = strike(helper, boss, cfg.bossStaggerGuard.get());
        if (!ZetsuHandler.activate(boss, cap)) helper.fail("El jefe no entra en Zetsu");
        float hidden = strike(helper, boss, cfg.bossGuard.get());
        if (whole <= 0 || hidden <= whole) helper.fail("Escondido no está más expuesto: " + hidden + " frente a " + whole);
        close(helper, "Escondido en Zetsu", hidden, stunned);
        helper.succeed();
    }

    /** Lo que le quita a ese jefe un golpe con aura, con esa guardia. */
    private static float strike(GameTestHelper helper, NenMentor boss, double guard) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setNenUnlocked(true);
        cap.setHunterXP(NenProgression.xpForLevel(40));
        NenProgression.recalculate(cap);
        Stances.enter(player, cap, NenTechnique.TEN);
        boss.setAuraGuard((float) guard);
        boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        boss.setHealth(1000);
        boss.invulnerableTime = 0;
        boss.hurt(player.damageSources().playerAttack(player), 10.0F);
        return 1000 - boss.getHealth();
    }

    private static void close(GameTestHelper helper, String what, float got, float expected) {
        if (Math.abs(got - expected) > 0.05F) helper.fail(what + ": recibe " + got + ", se esperaba " + expected);
    }

    /** A5: todo rival del Bestiario existe, se puede comparar y su hexágono crece con su peligro. */
    @GameTest(template = FLOOR)
    public static void everyRivalCompares(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setNenUnlocked(true);
        setAll(cap, 100); // sin «?» en los vértices
        NenProgression.recalculate(cap);
        for (Bestiary.Entry e : Bestiary.all()) {
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(MyHunterXH.id(e.id()))) {
                helper.fail("El Bestiario nombra a una entidad que no existe: " + e.id());
            }
            RivalSheet s = RivalSheets.read(player, e);
            if (e.id().equals("el_primero")) {
                if (Arrays.stream(s.values()).anyMatch(v -> v != RivalSheet.BEYOND)) helper.fail("El Primero cabe en la ficha");
                continue;
            }
            if (Arrays.stream(s.values()).anyMatch(v -> v < 0 || v > 100) || s.maxHealth() <= 0) {
                helper.fail("Ficha imposible de " + e.id() + ": " + Arrays.toString(s.values()));
            }
        }
        int member = power(player, "carmesi_purpura");
        int artery = power(player, "carmesi_arteria");
        int heart = power(player, "carmesi_corazon");
        if (!(member < artery && artery < heart)) {
            helper.fail("El Corazón Carmesí no crece en poder: " + member + ", " + artery + ", " + heart);
        }
        setAll(cap, 0);
        if (RivalSheets.read(player, Bestiary.byId("meruem")).verdict() != RivalSheet.Verdict.HUYE) {
            helper.fail("Un novato debería huir de Meruem");
        }
        helper.succeed();
    }

    private static int power(Player player, String id) {
        return Arrays.stream(RivalSheets.read(player, Bestiary.byId(id)).values()).sum();
    }
}
