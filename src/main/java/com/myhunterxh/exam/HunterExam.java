package com.myhunterxh.exam;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.entity.CandidateEntity;
import com.myhunterxh.entity.NeteroEntity;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.story.BlockKeeper;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.network.OpenExamQuizPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Controlador del examen de Cazador. Lleva una sesion por jugador a traves de las
 * fases: Conocimiento (test validado en servidor), Resistencia (arena con oleadas de
 * Candidatos y temporizador), Ingenio (craftear un item objetivo a tiempo) y Final
 * (Netero entrega la tarjeta, se desbloquea el Nen y su tipo).
 */
public final class HunterExam {

    private static final HunterExam INSTANCE = new HunterExam();

    public static HunterExam get() {
        return INSTANCE;
    }

    /** Frases de Netero al entregar la tarjeta (10), elegidas al azar en la fase final. */
    public static final String[] NETERO_LINES = {
            "Has superado la prueba. El verdadero camino del Nen empieza ahora.",
            "Interesante. Hay corazón de Cazador ahí dentro.",
            "El poder sin disciplina no es nada. Recuérdalo.",
            "Poca gente llega tan lejos. No me decepciones.",
            "El Nen reflejará quién eres en realidad.",
            "La gratitud y el esfuerzo te han traído hasta aquí.",
            "Cazar es buscar lo que más deseas, cueste lo que cueste.",
            "Tu viaje no ha hecho más que comenzar.",
            "Que tu aura te guíe hacia tu objetivo.",
            "La Asociación de Cazadores te abre sus puertas."
    };

    /** Posibles items objetivo de la Fase 3 (Ingenio). */
    private static final Item[] CRAFT_TARGETS = {
            Items.TORCH, Items.WOODEN_PICKAXE, Items.STONE_AXE,
            Items.LADDER, Items.CHEST, Items.SHIELD, Items.BOW, Items.BREAD, Items.STONE_SWORD
    };

    /** Numero de oleadas de la Arena de Resistencia (configurable en {@code exam.arena.waves}). */
    private static int totalWaves() { return NenConfig.COMMON.examArenaWaves.get(); }
    /** Pausa (ticks) entre una oleada despejada y la siguiente. */
    private static final int WAVE_GRACE_TICKS = 60;
    /** Tiempo maximo (ticks) por oleada antes de forzar el avance (anti-atasco). */
    private static final int WAVE_TIMEOUT_TICKS = 120 * 20;

    /** Estado de la sesion de examen de un jugador. */
    private static final class Session {
        ExamPhase phase = ExamPhase.REGISTRATION;
        List<Integer> quizIds = new ArrayList<>();
        int ticksRemaining;
        int wavesSpawned;
        int waveGraceTicks;
        int waveTimeoutTicks;
        BlockPos arenaCenter;
        Item craftTarget;
        UUID neteroId;
        ServerLevel level;
        BlockKeeper arena;
        final List<UUID> spawnedMobs = new ArrayList<>();
    }

    private final Map<UUID, Session> sessions = new HashMap<>();
    private final Map<UUID, Long> retryAvailableAt = new HashMap<>();

    private HunterExam() {}

    public boolean isInExam(UUID playerId) {
        return sessions.containsKey(playerId);
    }

    // ---------------------------------------------------------------------
    // Fase 0 -> 1: inicio del examen y test de conocimiento
    // ---------------------------------------------------------------------

    /** Inicia el examen al interactuar con el Examinador. */
    public boolean begin(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (cap.isNenUnlocked()) {
            player.sendSystemMessage(Component.literal("Ya eres un Cazador con Nen."));
            return false;
        }
        long now = System.currentTimeMillis();
        Long retry = retryAvailableAt.get(player.getUUID());
        if (retry != null && now < retry) {
            long mins = (retry - now) / 60000L + 1;
            player.sendSystemMessage(Component.literal("Debes esperar " + mins + " min para reintentar."));
            return false;
        }
        if (sessions.containsKey(player.getUUID())) {
            player.sendSystemMessage(Component.literal("Ya estás haciendo el examen."));
            return false;
        }

        Session session = new Session();
        session.phase = ExamPhase.KNOWLEDGE;
        session.quizIds = pickQuizIds(player);
        sessions.put(player.getUUID(), session);

        cap.setExamPhase(ExamPhase.KNOWLEDGE.getIndex());
        NenCapabilityProvider.sync(player);

        // Confirmacion de registro: el aspirante queda inscrito y se explica el examen.
        player.sendSystemMessage(Component.literal("§6§l✦ Registro confirmado ✦"));
        player.sendSystemMessage(Component.literal(
                "§e[Examinador] §fTe apunto al Examen de Cazador. Son cuatro fases:"));
        player.sendSystemMessage(Component.literal(
                "§7 1) Conocimiento  §7· 2) Arena de Resistencia  §7· 3) Ingenio  §7· 4) Duelo Final"));
        player.sendSystemMessage(Component.literal(
                "§e[Examinador] §fSi caes o agotas el tiempo, suspendes, pero de aquí sales con vida y con tus cosas."));
        PacketDistributor.sendToPlayer(player, new OpenExamQuizPacket(session.quizIds));
        return true;
    }

    private List<Integer> pickQuizIds(ServerPlayer player) {
        int count = NenConfig.COMMON.examQuizQuestions.get();
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < QuestionBank.size(); i++) all.add(i);
        java.util.Collections.shuffle(all, new java.util.Random(player.getRandom().nextLong()));
        return new ArrayList<>(all.subList(0, Math.min(count, all.size())));
    }

    /** Recibe las respuestas del cliente y las valida contra el banco. */
    public void receiveAnswers(ServerPlayer player, List<Integer> answers) {
        Session session = sessions.get(player.getUUID());
        if (session == null || session.phase != ExamPhase.KNOWLEDGE) return;

        int correct = 0;
        for (int i = 0; i < session.quizIds.size() && i < answers.size(); i++) {
            QuestionBank.Question q = QuestionBank.get(session.quizIds.get(i));
            if (answers.get(i) == q.answer()) correct++;
        }
        int total = session.quizIds.size();
        int min = NenConfig.COMMON.examQuizMinCorrect.get();

        ModSounds.play(player, correct >= min ? ModSounds.EXAM_CORRECT : ModSounds.EXAM_WRONG, 1.0F, 1.0F);
        if (correct >= min) {
            player.sendSystemMessage(Component.literal(
                    "Aprobado (" + correct + "/" + total + "). Pasas a la Arena de Resistencia."));
            startEndurance(player, session);
        } else {
            fail(player, "Test fallido (" + correct + "/" + total + ").");
        }
    }

    // ---------------------------------------------------------------------
    // Fase 2: Arena de Resistencia
    // ---------------------------------------------------------------------

    private void startEndurance(ServerPlayer player, Session session) {
        session.phase = ExamPhase.ENDURANCE;
        session.arenaCenter = player.blockPosition();
        session.wavesSpawned = 0;
        session.waveGraceTicks = 0;
        session.waveTimeoutTicks = 0;

        if (player.level() instanceof ServerLevel level) {
            session.level = level;
            session.arena = ExamArena.build(level, session.arenaCenter);
        }
        setPhase(player, ExamPhase.ENDURANCE);
        player.sendSystemMessage(Component.literal(
                "§cArena de Resistencia: derrota " + totalWaves() + " oleadas. ¡Cada una es más dura!"));
    }

    /**
     * Avance por oleadas dirigido por muertes: la siguiente oleada solo aparece cuando
     * la actual ha sido eliminada (con una breve pausa). Si una oleada se atasca, un
     * temporizador de seguridad la fuerza. Cada oleada escala en numero y estadisticas.
     */
    private void tickEndurance(ServerPlayer player, Session session, ServerLevel level) {
        // Purga los mobs muertos o desaparecidos del seguimiento.
        session.spawnedMobs.removeIf(id -> {
            Entity e = level.getEntity(id);
            return e == null || !e.isAlive();
        });

        // Primera oleada: arranca de inmediato.
        if (session.wavesSpawned == 0) {
            startNextWave(player, session, level);
            return;
        }

        boolean cleared = session.spawnedMobs.isEmpty();
        if (!cleared) {
            session.waveTimeoutTicks--;
            if (session.waveTimeoutTicks > 0) return;
            // Anti-atasco: fuerza la limpieza de la oleada actual.
            removeSpawnedMobs(level, session);
            cleared = true;
        }

        // Oleada despejada: ¿quedan mas?
        if (session.wavesSpawned >= totalWaves()) {
            player.sendSystemMessage(Component.literal(
                    "§a¡Has superado la Arena de Resistencia! Pasas a la prueba de Ingenio."));
            startIngenuity(player, session);
            return;
        }

        // Pausa breve entre oleadas.
        if (session.waveGraceTicks <= 0) {
            session.waveGraceTicks = WAVE_GRACE_TICKS;
            player.sendSystemMessage(Component.literal("§a¡Oleada despejada! Respira: viene otra."));
            return;
        }
        session.waveGraceTicks--;
        if (session.waveGraceTicks <= 0) {
            startNextWave(player, session, level);
        }
    }

    private void startNextWave(ServerPlayer player, Session session, ServerLevel level) {
        session.wavesSpawned++;
        session.waveTimeoutTicks = WAVE_TIMEOUT_TICKS;
        spawnWave(level, session, player);
        player.sendSystemMessage(Component.literal(
                "§c§lOleada " + session.wavesSpawned + " de " + totalWaves() + "."));
    }

    private void spawnWave(ServerLevel level, Session session, ServerPlayer player) {
        BlockPos c = session.arenaCenter;
        int wave = session.wavesSpawned; // 1-based
        int count = NenConfig.COMMON.examArenaBaseMobsPerWave.get() + wave; // base + nº de oleada
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2 / count) * i + wave;
            int dx = (int) (Math.cos(angle) * 10);
            int dz = (int) (Math.sin(angle) * 10);
            BlockPos pos = c.offset(dx, 0, dz);
            CandidateEntity mob = ModEntities.CANDIDATE.get().spawn(level, pos, EntitySpawnReason.EVENT);
            if (mob != null) {
                mob.applyWaveScaling(wave);
                mob.setTarget(player);
                session.spawnedMobs.add(mob.getUUID());
            }
        }
    }

    // ---------------------------------------------------------------------
    // Fase 3: Ingenio (crafting)
    // ---------------------------------------------------------------------

    private void startIngenuity(ServerPlayer player, Session session) {
        session.phase = ExamPhase.INGENUITY;
        session.ticksRemaining = NenConfig.COMMON.examCraftingSeconds.get() * 20;
        // Nunca algo que ya lleve encima: aprobaba sin hacer nada.
        List<Item> targets = new ArrayList<>(List.of(CRAFT_TARGETS));
        targets.removeIf(item -> hasItem(player, item));
        if (targets.isEmpty()) targets = List.of(CRAFT_TARGETS);
        session.craftTarget = targets.get(player.getRandom().nextInt(targets.size()));

        // Materiales y mesa de crafteo para que el objetivo sea alcanzable.
        giveKit(player);
        setPhase(player, ExamPhase.INGENUITY);
        player.sendSystemMessage(Component.literal(
                "§6Ingenio: §ffabrica y lleva encima " + new ItemStack(session.craftTarget).getHoverName().getString()
                        + " en " + (session.ticksRemaining / 20) + " s."));
    }

    private void tickIngenuity(ServerPlayer player, Session session) {
        if (hasItem(player, session.craftTarget)) {
            player.sendSystemMessage(Component.literal("¡Objetivo conseguido!"));
            startFinal(player, session);
            return;
        }
        session.ticksRemaining--;
        if (session.ticksRemaining <= 0) {
            fail(player, "Se acabó el tiempo de Ingenio.");
        }
    }

    private void giveKit(ServerPlayer player) {
        addItem(player, Items.CRAFTING_TABLE, 1);
        addItem(player, Items.OAK_PLANKS, 16);
        addItem(player, Items.STICK, 8);
        addItem(player, Items.COBBLESTONE, 16);
        addItem(player, Items.IRON_INGOT, 4);
        addItem(player, Items.COAL, 4);
        addItem(player, Items.STRING, 4);
        addItem(player, Items.WHEAT, 3);
    }

    // ---------------------------------------------------------------------
    // Fase final: Netero
    // ---------------------------------------------------------------------

    private void startFinal(ServerPlayer player, Session session) {
        session.phase = ExamPhase.FINAL;
        session.ticksRemaining = NenConfig.COMMON.examFinalDuelSeconds.get() * 20;
        setPhase(player, ExamPhase.FINAL);

        if (player.level() instanceof ServerLevel level) {
            BlockPos pos = session.arenaCenter != null
                    ? session.arenaCenter.offset(0, 0, 6)
                    : player.blockPosition().relative(player.getDirection(), 3);
            NeteroEntity netero = ModEntities.NETERO.get().spawn(level, pos, EntitySpawnReason.EVENT);
            if (netero != null) {
                netero.setTarget(player);
                session.neteroId = netero.getUUID();
                session.spawnedMobs.add(netero.getUUID());
            }
        }

        player.sendSystemMessage(Component.literal(
                "§5§l[Isaac Netero] §r§dDemuestra tu valía en combate. ¡Resiste o haz que reconozca tu fuerza!"));
    }

    /**
     * Duelo final: el aspirante aprueba al reducir el aura (vida) de Netero por debajo de
     * la mitad o al resistir el duelo hasta que se agote el temporizador. Si Netero
     * desaparece por cualquier motivo, se completa para evitar bloqueos.
     */
    private void tickFinal(ServerPlayer player, Session session, ServerLevel level) {
        Entity e = session.neteroId != null ? level.getEntity(session.neteroId) : null;
        if (!(e instanceof NeteroEntity netero) || !netero.isAlive()) {
            finishFinal(player, session, level, "[Isaac Netero] Suficiente. Has demostrado lo que buscaba.");
            return;
        }

        if (netero.getHealth() <= netero.getMaxHealth() * 0.5F) {
            netero.setTarget(null);
            netero.setHealth(netero.getMaxHealth());
            String line = NETERO_LINES[player.getRandom().nextInt(NETERO_LINES.length)];
            finishFinal(player, session, level, "[Isaac Netero] " + line);
            return;
        }

        session.ticksRemaining--;
        if (session.ticksRemaining <= 0) {
            netero.setTarget(null);
            netero.triggerAnim("greet");
            finishFinal(player, session, level,
                    "[Isaac Netero] Has resistido sin rendirte. Eso me basta.");
        }
    }

    /** Cierra el duelo final: limpia entidades y arena, entrega la tarjeta y cierra la sesion. */
    private void finishFinal(ServerPlayer player, Session session, ServerLevel level, String neteroLine) {
        player.sendSystemMessage(Component.literal("§5" + neteroLine));
        sessions.remove(player.getUUID());
        close(session);
        completeFinal(player);
        // Siembra del arco 4.
        StoryDialogue.play(player, List.of(
                "§6[Netero] §fToma tu Tarjeta. Y un consejo que a mí me costó cien años:",
                "§6[Netero] §fsiempre hay alguien por encima. Reza por no conocerlo pronto."));
    }

    /** Desbloquea el Nen, asigna tipo y entrega tarjeta + copa. */
    public void completeFinal(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setExamCompleted(true);
        cap.setNenUnlocked(true);
        // El tipo permanece oculto (UNKNOWN) hasta la prueba de la Copa con Hoja.
        cap.setNenType(NenType.UNKNOWN);
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());

        give(player, new ItemStack(ModItems.HUNTER_CARD.get()));
        give(player, new ItemStack(ModItems.SILVER_CUP_LEAF.get()));
        // Teléfono de Cazador, vinculado a este jugador (Fase 10.4).
        give(player, com.myhunterxh.phone.HunterPhone.createFor(player));

        NenCapabilityProvider.sync(player);
        player.sendSystemMessage(Component.literal(
                "¡Eres un Cazador! Usa la Copa con Hoja para revelar tu tipo de Nen."));
    }

    // ---------------------------------------------------------------------
    // Tick global y fallos
    // ---------------------------------------------------------------------

    public void tick(MinecraftServer server) {
        if (sessions.isEmpty()) return;
        for (UUID id : new ArrayList<>(sessions.keySet())) {
            Session session = sessions.get(id);
            if (session == null) continue;
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) continue;
            if (!(player.level() instanceof ServerLevel level)) continue;
            if (session.arenaCenter != null && (level != session.level
                    || !player.blockPosition().closerThan(session.arenaCenter, ExamArena.ARENA_SIZE * 1.5))) {
                fail(player, "Has abandonado la arena.");
                continue;
            }

            switch (session.phase) {
                case ENDURANCE -> tickEndurance(player, session, level);
                case INGENUITY -> tickIngenuity(player, session);
                case FINAL -> tickFinal(player, session, level);
                default -> { /* KNOWLEDGE: dirigida por eventos, sin tick */ }
            }
        }
    }

    /**
     * Golpe mortal durante el examen: te sacan de la arena y suspendes. No mueres ni pierdes lo que llevas.
     *
     * @return true si el examen se ha hecho cargo y la muerte no debe seguir.
     */
    public boolean saves(ServerPlayer player) {
        if (!sessions.containsKey(player.getUUID())) return false;
        player.setHealth(player.getMaxHealth() / 2.0F);
        player.clearFire();
        fail(player, "Has caído durante el examen.");
        return true;
    }

    /** Se va a media prueba: el terreno se devuelve ya, porque la sesión se pierde. */
    public void onLogout(ServerPlayer player) {
        Session session = sessions.remove(player.getUUID());
        if (session == null) return;
        close(session);
        NenCapabilityProvider.get(player).setExamPhase(ExamPhase.REGISTRATION.getIndex());
    }

    /** El servidor se apaga: ninguna arena se queda en el mundo. */
    public void endAll() {
        for (Session session : sessions.values()) close(session);
        sessions.clear();
    }

    private static void close(Session session) {
        if (session.level != null) {
            for (UUID id : session.spawnedMobs) {
                Entity e = session.level.getEntity(id);
                if (e != null) e.discard();
            }
        }
        session.spawnedMobs.clear();
        if (session.arena != null) session.arena.restore();
    }

    public void fail(ServerPlayer player, String reason) {
        Session session = sessions.remove(player.getUUID());
        if (session != null) close(session);
        long delay = NenConfig.COMMON.examRetryMinutes.get() * 60000L;
        retryAvailableAt.put(player.getUUID(), System.currentTimeMillis() + delay);

        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setExamPhase(ExamPhase.REGISTRATION.getIndex());
        NenCapabilityProvider.sync(player);
        player.sendSystemMessage(Component.literal(reason + " Podrás repetirlo dentro de "
                + NenConfig.COMMON.examRetryMinutes.get() + " min."));
    }

    // ---------------------------------------------------------------------
    // Utilidades
    // ---------------------------------------------------------------------

    private void setPhase(ServerPlayer player, ExamPhase phase) {
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setExamPhase(Math.min(phase.getIndex(), 3));
        NenCapabilityProvider.sync(player);
    }

    private void removeSpawnedMobs(ServerLevel level, Session session) {
        for (UUID mobId : session.spawnedMobs) {
            Entity e = level.getEntity(mobId);
            if (e != null) e.discard();
        }
        session.spawnedMobs.clear();
    }

    private static void addItem(ServerPlayer player, Item item, int count) {
        give(player, new ItemStack(item, count));
    }

    /** Con el inventario lleno cae al suelo: la Tarjeta y el Teléfono se perdían para siempre. */
    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static boolean hasItem(ServerPlayer player, Item item) {
        if (item == null) return false;
        return player.getInventory().contains(new ItemStack(item));
    }
}
