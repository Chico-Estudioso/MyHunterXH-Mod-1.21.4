package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.mission.MafiaMissions;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.story.underworld.UnderworldStory;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Pruebas que la CI ejecuta en un servidor de Minecraft de verdad ({@code gradlew runGameTestServer}).
 * Que el servidor llegue a arrancar ya valida los JSON de dimensiones, biomas y estructuras, que la
 * compilación no mira. En una partida normal no se ejecutan.
 */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ServerSmokeTests {

    private static final String FLOOR = "test_floor";

    private ServerSmokeTests() {}

    /** F1: los enemigos del Corazón Carmesí conservan su nivel al aparecer. */
    @GameTest(template = FLOOR)
    public static void enemyNenLevels(GameTestHelper helper) {
        checkLevel(helper, ModWorldNpcs.CARMESI_PURPURA, 8);
        checkLevel(helper, ModWorldNpcs.CARMESI_VERDUGO, 8);
        checkLevel(helper, ModWorldNpcs.CARMESI_ARTERIA, 23);
        checkLevel(helper, ModWorldNpcs.CARMESI_CORAZON, 39);
        checkLevel(helper, ModWorldNpcs.FORZADO, 5);
        checkLevel(helper, ModWorldNpcs.CARMESI_VENA, 20);
        checkLevel(helper, ModWorldNpcs.CARMESI_SANGRADOR, 22);
        helper.succeed();
    }

    private static void checkLevel(GameTestHelper helper, Supplier<EntityType<WorldNpcEntity>> type, int level) {
        WorldNpcEntity npc = type.get().spawn(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 3)),
                EntitySpawnReason.EVENT);
        if (npc == null) {
            helper.fail("No aparece: " + type.get());
            return;
        }
        INenCapability cap = npc.getData(ModCapabilities.NEN);
        int got = cap.getHunterLevel();
        npc.discard();
        if (got != level) helper.fail(type.get() + ": nivel " + got + ", se esperaba " + level);
    }

    /** F2: al empezar el arco 2 las familias te dan trabajo con la reputación de partida; antes, no. */
    @GameTest(template = FLOOR)
    public static void mafiaJobsReachable(GameTestHelper helper) {
        INenCapability cap = new NenCapability();
        if (MafiaMissions.welcomes(cap)) helper.fail("La mafia da trabajo antes de empezar el arco 2");
        cap.setStoryStage(UnderworldStory.START_STAGE);
        if (!MafiaMissions.welcomes(cap)) helper.fail("La mafia no da trabajo al empezar el arco 2");
        helper.succeed();
    }

    /** Todas las técnicas tienen su icono en el jar. */
    @GameTest(template = FLOOR)
    public static void everyTechniqueHasIcon(GameTestHelper helper) {
        List<String> missing = new ArrayList<>();
        for (HatsuTechnique tech : HatsuRegistry.all()) {
            String path = "/assets/" + MyHunterXH.MOD_ID + "/textures/gui/hatsu/" + tech.id() + ".png";
            if (ServerSmokeTests.class.getResource(path) == null) missing.add(tech.id());
        }
        if (!missing.isEmpty()) helper.fail("Técnicas sin icono: " + missing);
        helper.succeed();
    }

    /** F4: cada estructura del mod se genera de verdad, sin errores. */
    @GameTest(template = FLOOR, timeoutTicks = 1200)
    public static void structuresGenerate(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<ResourceLocation> ids = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).listElements()
                .map(holder -> holder.key().location())
                .filter(id -> MyHunterXH.MOD_ID.equals(id.getNamespace()))
                .toList();
        if (ids.isEmpty()) helper.fail("No se ha registrado ninguna estructura del mod");

        List<String> failed = new ArrayList<>();
        int x = 4000;
        for (ResourceLocation id : ids) {
            // Lejos unas de otras y con el terreno ya cargado, como exige /place.
            for (int cx = -6; cx <= 6; cx++) {
                for (int cz = -6; cz <= 6; cz++) level.getChunk((x >> 4) + cx, cz);
            }
            boolean[] ok = {false};
            CommandSourceStack source = level.getServer().createCommandSourceStack().withLevel(level)
                    .withCallback((success, result) -> ok[0] = success);
            level.getServer().getCommands().performPrefixedCommand(source,
                    "place structure " + id + " " + x + " " + level.getSeaLevel() + " 0");
            if (!ok[0]) failed.add(id.getPath());
            x += 512;
        }
        if (!failed.isEmpty()) helper.fail("No se generan: " + failed);
        helper.succeed();
    }
}
