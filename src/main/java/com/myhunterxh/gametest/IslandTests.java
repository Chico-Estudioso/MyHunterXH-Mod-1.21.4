package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.card.Cards;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.dimension.island.RaceTrack;
import com.myhunterxh.dimension.island.SitePlan;
import com.myhunterxh.island.IslandAccess;
import com.myhunterxh.island.training.IslandTraining;
import com.myhunterxh.island.training.Trainings;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.shop.ShopCatalog;
import com.myhunterxh.shop.ShopEntry;
import com.myhunterxh.story.underworld.UnderworldChapter;
import com.myhunterxh.story.underworld.UnderworldEnding;
import com.myhunterxh.story.underworld.UnderworldStory;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.Set;

/**
 * Reglas de la isla de Pórpora que no necesitan el mundo: el servidor de pruebas arranca sin las dimensiones del mod.
 * Lo que sí lo necesita (terreno, vecinos, entrenamientos jugados) lo mira {@link IslandCheck}.
 */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IslandTests {

    private static final String FLOOR = "test_floor";

    private IslandTests() {}

    /** Todos los bloques y habitantes de los planos existen y hay sitio donde aparecer. */
    @GameTest(template = FLOOR)
    public static void sitePlansAreValid(GameTestHelper helper) {
        for (IslandSite site : IslandSite.values()) {
            Set<Long> solid = new HashSet<>();
            SitePlan.draw(site, new SitePlan.Canvas() {
                @Override
                public void set(int x, int y, int z, String block) {
                    long key = key(x, y, z);
                    if (IslandSitePiece.state(block).blocksMotion()) solid.add(key);
                    else solid.remove(key);
                }

                @Override
                public void npc(int x, int y, int z, String entity, String role, String name, int yaw) {
                    if (!BuiltInRegistries.ENTITY_TYPE.containsKey(MyHunterXH.id(entity))) {
                        helper.fail(site + ": no existe la entidad " + entity);
                    }
                }

                @Override
                public void chest(int x, int y, int z, String facing) {
                    IslandSitePiece.state("chest[facing=" + facing + "]");
                }
            });
            int[] a = SitePlan.arrival(site);
            if (solid.contains(key(a[0], 0, a[1])) || solid.contains(key(a[0], 1, a[1]))) {
                helper.fail(site + ": se aparece dentro de un bloque");
            }
            if (!solid.contains(key(a[0], -1, a[1]))) helper.fail(site + ": se aparece sin suelo");
        }
        helper.succeed();
    }

    private static long key(int x, int y, int z) {
        return (x + 512L) << 40 | (y + 512L) << 20 | z + 512L;
    }

    /** Se entra al cerrar el arco 2 y cada zona se abre con su jefe; el centro, con el último. */
    @GameTest(template = FLOOR)
    public static void zonesOpenWithBosses(GameTestHelper helper) {
        INenCapability cap = new NenCapability();
        cap.setNenUnlocked(true);
        if (IslandAccess.canEnter(cap)) helper.fail("Se entra en la isla sin haber hecho el arco 2");
        cap.setStoryStage(UnderworldStory.STAGE_RESOLVED);
        cap.setStoryChapter(UnderworldChapter.FIN.id());
        cap.setStoryChoice(UnderworldEnding.PROPIO.id);
        if (!IslandAccess.canEnter(cap)) helper.fail("No se entra en la isla con el arco 2 terminado");
        INenCapability veteran = new NenCapability();
        veteran.setNenUnlocked(true);
        veteran.markBossDefeated("illumi");
        if (!IslandAccess.canEnter(veteran)) helper.fail("Una partida anterior con un jefe vencido se queda fuera");
        for (IslandZone zone : IslandZone.sectors()) {
            if (zone != IslandZone.PRADERA) {
                if (IslandAccess.isOpen(cap, zone)) helper.fail(zone + " abierta sin vencer a " + zone.boss);
                cap.markBossDefeated(zone.boss);
            }
            if (!IslandAccess.isOpen(cap, zone)) helper.fail(zone + " sigue cerrada");
        }
        if (IslandAccess.isOpen(cap, IslandZone.CENTRO)) helper.fail("El centro se abre sin vencer a Meruem");
        cap.markBossDefeated("meruem");
        if (!IslandAccess.isOpen(cap, IslandZone.CENTRO)) helper.fail("El centro sigue cerrado después de Meruem");
        helper.succeed();
    }

    /** La carrera se puede correr sin pisar una zona cerrada ni el agua, y cada zona tiene su entrenamiento. */
    @GameTest(template = FLOOR)
    public static void trainingsFitTheirZone(GameTestHelper helper) {
        double[] from = {IslandSite.CARRERA.x, 0, IslandSite.CARRERA.z};
        for (int i = 0; i < RaceTrack.POINTS; i++) {
            double[] to = RaceTrack.point(i);
            for (int s = 0; s <= 20; s++) {
                double x = from[0] + (to[0] - from[0]) * s / 20, z = from[2] + (to[2] - from[2]) * s / 20;
                if (IslandShape.zoneAt(x, z) != IslandZone.PRADERA) helper.fail("La carrera sale de la pradera en el punto " + i);
                if (!IslandShape.isLand(x, z)) helper.fail("La carrera pasa por el agua en el punto " + i);
            }
            from = to;
        }
        for (IslandZone zone : IslandZone.sectors()) {
            IslandTraining t = IslandTraining.of(zone);
            if (t == null || t.site() == null) helper.fail(zone + " no tiene entrenamiento");
            else if (Cards.byId(t.card) == null || !ModItems.UTILITY_CARDS.containsKey(t.card)) helper.fail("No existe la carta " + t.card);
        }
        helper.succeed();
    }

    /** El premio sube el atributo, se cobra una vez al día y la carta llega con el primer oro. */
    @GameTest(template = FLOOR)
    public static void trainingPaysOnce(GameTestHelper helper) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        IslandTraining t = IslandTraining.SIERRA;
        int jenny = cap.getJenny();
        Trainings.reward(p, t, 0, 1);
        if (cap.getJenny() != jenny || cap.getTrainingDay(t.zone.id) >= 0) helper.fail("Se cobra sin llegar a bronce");
        Trainings.reward(p, t, 1, 6);
        int paid = cap.getJenny() - jenny;
        int effort = NenConfig.COMMON.trainEffort[0].get();
        if (paid <= 0) helper.fail("El bronce no paga Jenny");
        if (cap.getAttributeEffort(t.attribute) != effort) helper.fail("Esfuerzo " + cap.getAttributeEffort(t.attribute) + ", se esperaba " + effort);
        if (HunterAttributes.value(cap, t.attribute) <= 0) helper.fail("El entrenamiento no sube el atributo");
        Trainings.reward(p, t, 3, 14);
        if (cap.getJenny() - jenny != paid) helper.fail("Se cobra dos veces el mismo día");
        if (cap.getCardCount(t.card) != 1) helper.fail("El primer oro no da la carta");
        Trainings.reward(p, t, 3, 14);
        if (cap.getCardCount(t.card) != 1) helper.fail("La carta se repite");
        NenCapability copy = new NenCapability();
        copy.deserializeNBT(helper.getLevel().registryAccess(), ((NenCapability) cap).serializeNBT(helper.getLevel().registryAccess()));
        if (copy.getTrainingBest(t.zone.id) != 3 || copy.getTrainingDay(t.zone.id) != cap.getTrainingDay(t.zone.id)) {
            helper.fail("Los resultados no se guardan");
        }
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** Naipe nunca compra una carta por más de lo que la vende, ni con el mayor descuento. */
    @GameTest(template = FLOOR)
    public static void cardShopLosesNothing(GameTestHelper helper) {
        for (ShopEntry sold : ShopCatalog.sellListFor("naipe")) {
            for (ShopEntry bought : ShopCatalog.forVendor("naipe")) {
                if (bought.stack().is(sold.stack().getItem()) && sold.basePriceJenny() >= bought.finalPrice(100_000)) {
                    helper.fail("Comprar y vender da dinero: " + sold.stack());
                }
            }
        }
        if (ShopCatalog.forVendor("naipe").isEmpty()) helper.fail("Naipe no vende nada");
        helper.succeed();
    }
}
