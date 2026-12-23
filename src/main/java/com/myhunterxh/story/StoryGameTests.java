package com.myhunterxh.story;

import com.mojang.authlib.GameProfile;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.AuraEye;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.story.underworld.UnderworldChapter;
import com.myhunterxh.story.underworld.UnderworldEnding;
import com.myhunterxh.story.underworld.UnderworldStory;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.List;
import java.util.UUID;

/** Pruebas del arco 2. Está en este paquete para poder mirar dentro de los combates. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StoryGameTests {

    private static final String FLOOR = "test_floor";
    private static final int CHUNKS = 2;

    private StoryGameTests() {}

    /** Las partidas de antes de los capítulos caen en el que les toca, y lo nuevo se guarda. */
    @GameTest(template = FLOOR)
    public static void storyProgressPersists(GameTestHelper helper) {
        INenCapability cap = new NenCapability();
        if (UnderworldChapter.of(cap) != null) helper.fail("El arco 2 empieza sin que lo mande Netero");
        UnderworldChapter[] expected = {UnderworldChapter.ENCARGO, UnderworldChapter.CUERPO_VACIO,
                UnderworldChapter.CARAVANA, UnderworldChapter.NODOS, UnderworldChapter.FIN};
        for (int i = 0; i < expected.length; i++) {
            cap.setStoryStage(UnderworldStory.START_STAGE + i);
            if (UnderworldChapter.of(cap) != expected[i]) {
                helper.fail("Paso " + cap.getStoryStage() + ": cae en " + UnderworldChapter.of(cap));
            }
        }
        cap.setStoryStage(UnderworldStory.START_STAGE);
        cap.setStoryChapter(UnderworldChapter.TALLER.id());
        cap.setStoryProgress(1);
        cap.setStoryChoice(UnderworldEnding.PROPIO.id);
        var registries = helper.getLevel().registryAccess();
        NenCapability loaded = new NenCapability();
        loaded.deserializeNBT(registries, ((NenCapability) cap).serializeNBT(registries));
        INenCapability copied = new NenCapability();
        copied.copyFrom(cap);
        for (INenCapability other : List.of(loaded, copied)) {
            if (UnderworldChapter.of(other) != UnderworldChapter.TALLER || other.getStoryProgress() != 1
                    || UnderworldEnding.of(other) != UnderworldEnding.PROPIO) helper.fail("Se pierde el avance del arco 2");
        }
        helper.succeed();
    }

    /** Cada lugar al que manda el Corredor existe en los datos del mod. */
    @GameTest(template = FLOOR)
    public static void storyPlacesExist(GameTestHelper helper) {
        var structures = helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (TagKey<Structure> tag : List.of(StoryPlaces.LAIR, StoryPlaces.WORKSHOP, StoryPlaces.AUCTION)) {
            if (structures.get(tag).map(HolderSet::size).orElse(0) == 0) helper.fail("Etiqueta vacía: " + tag.location());
        }
        helper.succeed();
    }

    /** El Ojo de Aura abre, cierra y descansa en ese orden, y deja el aura máxima como estaba. */
    @GameTest(template = FLOOR)
    public static void auraEyeCycle(GameTestHelper helper) {
        NenConfig c = NenConfig.COMMON;
        ServerPlayer p = player(helper);
        INenCapability cap = NenCapabilityProvider.get(p);
        float base = cap.getMaxAura();
        AuraEye.open(p, cap);
        near(helper, "aura máxima con los nodos abiertos", base * c.eyeAura.get().floatValue(), cap.getMaxAura());
        if (AuraEye.costMult(cap) >= 1.0F) helper.fail("Con los nodos abiertos las técnicas deben costar menos");
        wait(p, cap, c.eyeOpenSeconds.get() * 20);
        near(helper, "aura máxima al cerrarse", base, cap.getMaxAura());
        if (AuraEye.isOpen(cap) || !AuraEye.isClosed(cap)) helper.fail("Los nodos no se cierran a tiempo");
        wait(p, cap, c.eyeClosedSeconds.get() * 20);
        if (AuraEye.isClosed(cap) || AuraEye.restTicks(cap) <= 0) helper.fail("Falta el reposo del Ojo de Aura");
        remove(p);
        helper.succeed();
    }

    /** Lo mismo que hace PlayerNenEvents cada tick con las recargas. */
    private static void wait(ServerPlayer p, INenCapability cap, int ticks) {
        for (int i = 0; i < ticks; i++) {
            AuraEye.tick(p, cap);
            cap.getHatsuCooldowns().replaceAll((id, t) -> t - 1);
            cap.getHatsuCooldowns().values().removeIf(t -> t <= 0);
        }
    }

    /** Huir de un combate lo pierde, lo recoge todo y no quita el capítulo. */
    @GameTest(template = FLOOR, timeoutTicks = 600)
    public static void storyFightCanBeLost(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        INenCapability cap = NenCapabilityProvider.get(p);
        at(cap, UnderworldChapter.CUERPO_VACIO);
        UnderworldStory.call(p);
        StoryEncounter fight = StoryEncounters.current(p);
        if (fight == null) {
            helper.fail("Sin guarida cerca, el combate debería venir al jugador");
            return;
        }
        List<WorldNpcEntity> foes = List.copyOf(fight.foes());
        if (foes.isEmpty()) helper.fail("El combate empieza sin enemigos");
        Vec3 home = p.position();
        p.setPos(home.add(NenConfig.COMMON.storyRadius.get() + 20, 0, 0));
        helper.runAfterDelay(NenConfig.COMMON.storyFleeSeconds.get() * 20 + 20, () -> {
            if (StoryEncounters.isFighting(p)) helper.fail("Huir no termina el combate");
            if (foes.stream().anyMatch(WorldNpcEntity::isAlive)) helper.fail("Quedan enemigos tras perder");
            if (UnderworldChapter.of(cap) != UnderworldChapter.CUERPO_VACIO) helper.fail("Perder cambia de capítulo");
            p.setPos(home);
            remove(p);
            helper.succeed();
        });
    }

    /** El arco entero, del primer aviso al final elegido, jugado por un robot que lo mata todo de un golpe. */
    @GameTest(template = FLOOR, timeoutTicks = 14000)
    public static void storyArcCanBeFinished(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setStoryStage(UnderworldStory.START_STAGE);
        cap.addJenny(NenConfig.COMMON.auctionDeposit.get());
        Robot robot = new Robot(helper, p, cap);
        helper.onEachTick(() -> {
            if (robot.finished) return;
            if (UnderworldEnding.of(cap) == null) {
                robot.tick();
                return;
            }
            robot.finished = true;
            if (!AuraEye.carries(p)) helper.fail("Acaba el arco sin el Ojo de Aura");
            if (robot.leftovers()) helper.fail("Quedan enemigos o máquinas de la historia en el mundo");
            remove(p);
            helper.succeed();
        });
    }

    private static final class Robot {
        private final GameTestHelper helper;
        private final ServerPlayer p;
        private final INenCapability cap;
        private final ServerLevel level;
        private UnderworldChapter chapter;
        private int calls;
        private int ticks;
        private boolean finished;

        Robot(GameTestHelper helper, ServerPlayer p, INenCapability cap) {
            this.helper = helper;
            this.p = p;
            this.cap = cap;
            this.level = p.serverLevel();
        }

        void tick() {
            ticks++;
            UnderworldChapter now = UnderworldChapter.of(cap);
            if (now != chapter) {
                chapter = now;
                calls = 0;
            }
            int ticket = StoryChoices.openTicket(p);
            if (ticket != 0) {
                // A Kurapika se le contesta lo último («¿en qué ayudo?»); en lo demás vale la primera opción.
                StoryChoices.answer(p, ticket, now == UnderworldChapter.SOREDE ? 3 : 0);
            } else if (StoryEncounters.current(p) != null) {
                if (ticks % 10 == 0) fight(StoryEncounters.current(p));
            } else if (!StoryDialogue.isPlaying(p)) {
                if (++calls > 6) helper.fail("La historia se atasca en " + now);
                else if (now == UnderworldChapter.PUERTO) UnderworldStory.onJobDone(p, cap);
                else if (now == UnderworldChapter.CARAVANA) UnderworldStory.callSorede(p);
                else UnderworldStory.call(p);
            }
        }

        private void fight(StoryEncounter fight) {
            if (chapter == UnderworldChapter.TALLER && breakMachine()) return;
            if (chapter == UnderworldChapter.NODOS && fight.foesLeft() > 0 && !AuraEye.isOpen(cap)) {
                openNodes();
                return;
            }
            for (WorldNpcEntity foe : List.copyOf(fight.foes())) {
                foe.invulnerableTime = 0;
                if (foe.isAlive()) foe.hurtServer(level, p.damageSources().playerAttack(p), 2000.0F);
            }
        }

        private boolean breakMachine() {
            BlockPos at = p.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-8, -4, -8), at.offset(8, 4, 8))) {
                if (level.getBlockState(pos).is(ModBlocks.AURA_EXTRACTOR.get())) return level.destroyBlock(pos.immutable(), false);
            }
            return false;
        }

        /** Capítulo 9: antes de usar el Ojo, un golpe mortal no mata; y el Ojo se usa como lo usaría el jugador. */
        private void openNodes() {
            if (!CommonHooks.onLivingDeath(p, p.damageSources().generic()) || !p.isAlive()) {
                helper.fail("El capítulo 9 deja morir al jugador antes de usar el Ojo");
            }
            ModItems.OJO_DE_AURA.get().use(level, p, InteractionHand.MAIN_HAND);
            if (!AuraEye.isOpen(cap)) helper.fail("El Ojo de Aura no se abre en el capítulo 9");
        }

        boolean leftovers() {
            return breakMachine() || !level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,
                    new AABB(p.blockPosition()).inflate(32), m -> m.isAlive() && StoryEncounters.belongsToStory(m)).isEmpty();
        }
    }

    // ── Preparación ─────────────────────────────────────────────────────────────

    /** Jugador de prueba en el centro del suelo, con Nen y ★3, y su alrededor cargado. */
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer p = connect(helper.getLevel());
        p.setPos(helper.absoluteVec(new Vec3(3.5, 1, 3.5)));
        loadAround(p);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setExamCompleted(true);
        cap.setNenType(NenType.ENHANCER);
        cap.setHunterXP(UnderworldChapter.FIN.rank.getXpThreshold());
        NenProgression.recalculate(cap);
        return p;
    }

    /** Como el jugador simulado de Minecraft, pero su conexión acepta los paquetes del mod. */
    private static ServerPlayer connect(ServerLevel level) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "prueba"), false);
        ServerPlayer p = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        return p;
    }

    private static void at(INenCapability cap, UnderworldChapter chapter) {
        cap.setStoryStage(UnderworldStory.START_STAGE);
        cap.setStoryChapter(chapter.id());
    }

    private static void remove(ServerPlayer p) {
        p.server.getPlayerList().remove(p);
    }

    /** No se deshace: otras pruebas comparten esos chunks y el servidor de pruebas se tira al acabar. */
    private static void loadAround(ServerPlayer p) {
        ChunkPos center = p.chunkPosition();
        for (int dx = -CHUNKS; dx <= CHUNKS; dx++) {
            for (int dz = -CHUNKS; dz <= CHUNKS; dz++) {
                p.serverLevel().setChunkForced(center.x + dx, center.z + dz, true);
            }
        }
    }

    private static void near(GameTestHelper helper, String what, float expected, float got) {
        if (Math.abs(expected - got) > 0.5F) helper.fail(what + ": " + got + ", se esperaba " + expected);
    }
}
