package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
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
        player.hurtServer(helper.getLevel(), player.damageSources().generic(), 10.0F);
        return before - player.getHealth();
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
