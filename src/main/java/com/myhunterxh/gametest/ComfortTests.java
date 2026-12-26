package com.myhunterxh.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.company.Clans;
import com.myhunterxh.dimension.Landing;
import com.myhunterxh.events.ModSpawns;
import com.myhunterxh.events.NenSpawnGate;
import com.myhunterxh.events.PlayerNenEvents;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.HatsuMastery;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.items.Origins;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Lo que hace el juego más cómodo: dominar un Hatsu, el buscador del Libro, que nadie aparezca en tu casa y viajar sin caerse. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ComfortTests {

    private static final String FLOOR = "test_floor";
    private static final String TECH = "nen_ball";

    private ComfortTests() {}

    private static void uses(INenCapability cap, int level) {
        cap.getAbilityUsage().put(TECH, level == 0 ? 0 : NenConfig.COMMON.masteryUses[level - 1].get());
    }

    private static boolean near(double a, double b) { return Math.abs(a - b) < 0.02 * Math.max(1, Math.abs(b)); }

    /** Dominar da sobre todo comodidad, llega más lejos desde el nivel 3, sale gratis de vez en cuando al 5, y morir no lo quita. */
    @GameTest(template = FLOOR, skyAccess = true)
    public static void masteryIsFelt(GameTestHelper helper) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.EMITTER);
        NenProgression.recalculate(cap);
        HatsuTechnique tech = HatsuRegistry.get(TECH);
        for (int level = 0; level <= HatsuMastery.MAX_LEVEL; level++) {
            uses(cap, level);
            if (HatsuMastery.level(cap, TECH) != level) helper.fail("Con " + cap.getAbilityUsage(TECH) + " usos el nivel es " + HatsuMastery.level(cap, TECH));
        }
        if (HatsuMastery.damageMult(5) > 1.16F) helper.fail("Dominarla da demasiado daño: x" + HatsuMastery.damageMult(5));
        if (HatsuMastery.cooldownMult(5) > 0.71F) helper.fail("Dominarla apenas quita recarga: x" + HatsuMastery.cooldownMult(5));

        // Más lejos y con las mejoras más largas. Se apunta al cielo, que no tiene paredes.
        BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
        p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, -90);
        for (int level : new int[] {2, HatsuMastery.FAR}) {
            uses(cap, level);
            double more = level >= HatsuMastery.FAR ? 1 + NenConfig.COMMON.masteryReach.get() : 1;
            HatsuTechnique.beginCast(1, TECH);
            try {
                double far = Aim.point(p, 20).y - p.getEyeY();
                if (!near(far, 20 * more)) helper.fail("A nivel " + level + " llega a " + far);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200));
                p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200));
            } finally {
                HatsuTechnique.endCast();
            }
            int good = p.getEffect(MobEffects.MOVEMENT_SPEED).getDuration(), bad = p.getEffect(MobEffects.WEAKNESS).getDuration();
            if (!near(good, 200 * more) || bad != 200) helper.fail("A nivel " + level + " la mejora dura " + good + " y lo malo, " + bad);
            p.removeAllEffects();
        }
        if (!near(Aim.point(p, 20).y - p.getEyeY(), 20)) helper.fail("Llega más lejos sin estar lanzando nada");

        // Gratis una vez, y a esperar.
        uses(cap, HatsuMastery.MAX_LEVEL);
        if (tech.realCost(cap) != 0 || tech.usualCost(cap) <= 0) helper.fail("Dominada del todo cuesta " + tech.realCost(cap) + " de " + tech.usualCost(cap));
        HatsuMastery.used(p, cap, tech);
        if (tech.realCost(cap) <= 0) helper.fail("Sale gratis dos veces seguidas");
        cap.getHatsuCooldowns().clear();
        if (tech.realCost(cap) != 0) helper.fail("Pasado el tiempo no vuelve a salir gratis");

        int before = cap.getAbilityUsage(TECH);
        PlayerNenEvents.onRespawn(new PlayerEvent.PlayerRespawnEvent(p, false));
        if (cap.getAbilityUsage(TECH) != before) helper.fail("Al morir se pierde la maestría: " + cap.getAbilityUsage(TECH));
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** El Libro dice de dónde sale cada objeto, en los dos idiomas, y lo que dice que se fabrica se puede fabricar. */
    @GameTest(template = FLOOR)
    public static void everyItemSaysWhereItComesFrom(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        JsonObject es = lang("es_es"), en = lang("en_us");
        for (Item item : Origins.all()) {
            String id = BuiltInRegistries.ITEM.getKey(item).getPath();
            List<Component> ways = Origins.of(item);
            if (ways.isEmpty()) wrong.add(id + " no dice de dónde sale");
            for (Component way : ways) {
                if (!(way.getContents() instanceof TranslatableContents t)) continue;
                if (!es.has(t.getKey()) || !en.has(t.getKey())) wrong.add(id + ": falta " + t.getKey());
            }
        }
        Set<String> made = new TreeSet<>();
        for (var holder : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
            var id = holder.id();
            if (!id.getNamespace().equals(MyHunterXH.MOD_ID)) continue;
            // La Gema de Nen tiene cuatro recetas y el Cristal refinado, dos: todas empiezan por su nombre.
            String of = id.getPath();
            made.add(of.contains("_from_") ? of.substring(0, of.indexOf("_from_")) : of);
        }
        Set<String> says = new TreeSet<>(Origins.CRAFTED);
        if (!says.equals(made)) {
            Set<String> both = new TreeSet<>(says);
            both.retainAll(made);
            says.removeAll(both);
            made.removeAll(both);
            wrong.add("dice que se fabrica y no: " + says + "; se fabrica y no lo dice: " + made);
        }
        if (!wrong.isEmpty()) helper.fail(wrong.size() + ": " + String.join(" | ", wrong));
        helper.succeed();
    }

    private static JsonObject lang(String code) {
        try (var in = new InputStreamReader(ComfortTests.class.getResourceAsStream("/assets/" + MyHunterXH.MOD_ID + "/lang/" + code + ".json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Bajo techo no sale nadie por su cuenta, y junto a una cama, ningún enemigo. */
    @GameTest(template = FLOOR, skyAccess = true)
    public static void homeIsSafe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(2, 2, 2), at = helper.absolutePos(rel);
        if (!ModSpawns.isOpen(level, MobSpawnType.NATURAL, at)) helper.fail("A cielo abierto no puede aparecer nadie");
        helper.setBlock(rel.above(3), Blocks.OAK_PLANKS);
        if (ModSpawns.isOpen(level, MobSpawnType.NATURAL, at)) helper.fail("Aparece gente bajo techo");
        if (!ModSpawns.isOpen(level, MobSpawnType.COMMAND, at)) helper.fail("El techo para también a quien se invoca");
        helper.setBlock(rel.above(3), Blocks.OAK_LEAVES);
        if (!ModSpawns.isOpen(level, MobSpawnType.NATURAL, at)) helper.fail("Un árbol cuenta como techo");
        helper.setBlock(rel.above(3), Blocks.AIR);

        ServerPlayer p = MockPlayers.connect(level);
        ArmorStand foe = new ArmorStand(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        int safe = NenConfig.COMMON.spawnHomeRadius.get();
        p.setRespawnPosition(Level.OVERWORLD, at.offset(safe - 2, 0, 0), 0, true, false);
        if (!NenSpawnGate.isHome(foe)) helper.fail("A " + (safe - 2) + " bloques de la cama aparecen enemigos");
        p.setRespawnPosition(Level.OVERWORLD, at.offset(safe + 200, 0, 0), 0, true, false);
        // Las pruebas del clan plantan estandartes en este mismo mundo: si hay uno al lado, manda él.
        boolean village = Clans.of(level.getServer()).isNear(at, NenConfig.COMMON.spawnClanRadius.get());
        if (NenSpawnGate.isHome(foe) != village) helper.fail("Lejos de la cama tampoco aparece nadie");
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** Quien viaja a un sitio que aún no existe encuentra suelo al llegar, también si cae en la esquina de cuatro trozos. */
    @GameTest(template = FLOOR)
    public static void theGroundIsThereFirst(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = MockPlayers.connect(level);
        int cx = 1_250, cz = -1_250;
        if (level.getChunkSource().getChunkNow(cx, cz) != null) helper.fail("Ese terreno ya estaba: la prueba no mira nada");
        p.setDeltaMovement(0, 1, 0);
        p.fallDistance = 90;
        Landing.to(p, level, cx << 4, level.getMinBuildHeight() + 4, cz << 4, 0, 0);
        if (p.getDeltaMovement().lengthSqr() > 0 || p.fallDistance > 0) helper.fail("Se llega con la velocidad o la caída que se traía");
        for (int x = cx - 1; x <= cx; x++) for (int z = cz - 1; z <= cz; z++) {
            if (level.getChunkSource().getChunkNow(x, z) == null) helper.fail("Se llega antes que el terreno de " + x + ", " + z);
        }
        if (p.chunkPosition().x != cx || p.chunkPosition().z != cz) helper.fail("No se llega: " + p.position());
        // Sin nadie que lo sostenga, el suelo tiene que seguir ahí mientras el jugador tarda en hacerlo. Minecraft lo soltaría en cinco ticks.
        p.server.getPlayerList().remove(p);
        helper.runAfterDelay(60, () -> {
            for (int x = cx - 1; x <= cx; x++) for (int z = cz - 1; z <= cz; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) helper.fail("El suelo se suelta antes de tiempo en " + x + ", " + z);
            }
            helper.succeed();
        });
    }
}
