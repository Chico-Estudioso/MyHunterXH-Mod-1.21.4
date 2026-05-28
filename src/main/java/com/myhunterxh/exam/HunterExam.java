package com.myhunterxh.exam;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.entity.CandidateEntity;
import com.myhunterxh.entity.NeteroEntity;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenAssignment;
import com.myhunterxh.nen.system.NenProgression;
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
            "Interesante. Tienes el corazon de un Cazador.",
            "El poder sin disciplina no es nada. Recuerdalo.",
            "Pocos llegan tan lejos. No me decepciones.",
            "El Nen reflejara quien eres en realidad.",
            "La gratitud y el esfuerzo te han traido hasta aqui.",
            "Un Cazador busca lo que mas desea, cueste lo que cueste.",
            "Tu viaje no ha hecho mas que comenzar, jovencito.",
            "Que tu aura te guie hacia tu objetivo.",
            "Bienvenido a la Asociacion de Cazadores."
    };

    /** Posibles items objetivo de la Fase 3 (Ingenio). */
    private static final Item[] CRAFT_TARGETS = {
            Items.TORCH, Items.WOODEN_PICKAXE, Items.STONE_AXE, Items.CRAFTING_TABLE,
            Items.LADDER, Items.CHEST, Items.SHIELD, Items.BOW, Items.BREAD, Items.STONE_SWORD
    };

    /** Estado de la sesion de examen de un jugador. */
    private static final class Session {
        ExamPhase phase = ExamPhase.REGISTRATION;
        List<Integer> quizIds = new ArrayList<>();
        int ticksRemaining;
        int nextWaveIn;
        int wavesSpawned;
        BlockPos arenaCenter;
        Item craftTarget;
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
            player.sendSystemMessage(Component.literal("Ya estas haciendo el examen."));
            return false;
        }

        Session session = new Session();
        session.phase = ExamPhase.KNOWLEDGE;
        session.quizIds = pickQuizIds(player);
        sessions.put(player.getUUID(), session);

        cap.setExamPhase(ExamPhase.KNOWLEDGE.getIndex());
        NenCapabilityProvider.sync(player);

        player.sendSystemMessage(Component.literal("[Examinador] Bienvenido. Comienza el Test de Conocimiento."));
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
        session.ticksRemaining = NenConfig.COMMON.examArenaSurviveSeconds.get() * 20;
        session.nextWaveIn = 0;
        session.wavesSpawned = 0;

        if (player.level() instanceof ServerLevel level) {
            ExamArena.build(level, session.arenaCenter);
        }
        setPhase(player, ExamPhase.ENDURANCE);
        player.sendSystemMessage(Component.literal(
                "Arena de Resistencia: sobrevive " + (session.ticksRemaining / 20) + " segundos."));
    }

    private void tickEndurance(ServerPlayer player, Session session, ServerLevel level) {
        if (session.nextWaveIn <= 0 && session.wavesSpawned < 3) {
            spawnWave(level, session);
            session.wavesSpawned++;
            session.nextWaveIn = NenConfig.COMMON.examArenaSurviveSeconds.get() * 20 / 3;
            player.sendSystemMessage(Component.literal("Oleada " + session.wavesSpawned + " de 3."));
        } else {
            session.nextWaveIn--;
        }

        session.ticksRemaining--;
        if (session.ticksRemaining <= 0) {
            removeSpawnedMobs(level, session);
            player.sendSystemMessage(Component.literal("¡Has resistido! Pasas a la prueba de Ingenio."));
            startIngenuity(player, session);
        }
    }

    private void spawnWave(ServerLevel level, Session session) {
        BlockPos c = session.arenaCenter;
        for (int i = 0; i < 3; i++) {
            double angle = (Math.PI * 2 / 3) * i + session.wavesSpawned;
            int dx = (int) (Math.cos(angle) * 10);
            int dz = (int) (Math.sin(angle) * 10);
            BlockPos pos = c.offset(dx, 0, dz);
            CandidateEntity mob = ModEntities.CANDIDATE.get().spawn(level, pos, EntitySpawnReason.EVENT);
            if (mob != null) {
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
        session.craftTarget = CRAFT_TARGETS[player.getRandom().nextInt(CRAFT_TARGETS.length)];

        // Materiales y mesa de crafteo para que el objetivo sea alcanzable.
        giveKit(player);
        setPhase(player, ExamPhase.INGENUITY);
        player.sendSystemMessage(Component.literal(
                "Ingenio: fabrica y porta " + new ItemStack(session.craftTarget).getHoverName().getString()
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
            fail(player, "Se acabo el tiempo de Ingenio.");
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
        setPhase(player, ExamPhase.FINAL);

        if (player.level() instanceof ServerLevel level) {
            BlockPos pos = player.blockPosition().relative(player.getDirection(), 3);
            NeteroEntity netero = ModEntities.NETERO.get().spawn(level, pos, EntitySpawnReason.EVENT);
            if (netero != null) {
                netero.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                        player.position());
                netero.triggerAnim("greet");
                session.spawnedMobs.add(netero.getUUID());
            }
        }

        String line = NETERO_LINES[player.getRandom().nextInt(NETERO_LINES.length)];
        player.sendSystemMessage(Component.literal("[Isaac Netero] " + line));

        completeFinal(player);
        sessions.remove(player.getUUID());
    }

    /** Desbloquea el Nen, asigna tipo y entrega tarjeta + copa. */
    public void completeFinal(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setExamCompleted(true);
        cap.setNenUnlocked(true);
        cap.setNenType(NenAssignment.roll(player.getRandom()));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());

        player.getInventory().add(new ItemStack(ModItems.HUNTER_CARD.get()));
        player.getInventory().add(new ItemStack(ModItems.SILVER_CUP_LEAF.get()));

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

            switch (session.phase) {
                case ENDURANCE -> tickEndurance(player, session, level);
                case INGENUITY -> tickIngenuity(player, session);
                default -> { /* KNOWLEDGE/FINAL: dirigidas por eventos, sin tick */ }
            }
        }
    }

    /** Llamado cuando un jugador muere: si esta en examen, lo suspende. */
    public void onDeath(ServerPlayer player) {
        if (sessions.containsKey(player.getUUID())) {
            fail(player, "Has caido durante el examen.");
        }
    }

    public void onLogout(UUID playerId) {
        sessions.remove(playerId);
    }

    public void fail(ServerPlayer player, String reason) {
        Session session = sessions.remove(player.getUUID());
        if (session != null && player.level() instanceof ServerLevel level) {
            removeSpawnedMobs(level, session);
        }
        long delay = NenConfig.COMMON.examRetryMinutes.get() * 60000L;
        retryAvailableAt.put(player.getUUID(), System.currentTimeMillis() + delay);

        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setExamPhase(ExamPhase.REGISTRATION.getIndex());
        NenCapabilityProvider.sync(player);
        player.sendSystemMessage(Component.literal(reason + " Reintenta mas tarde."));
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
        ItemStack stack = new ItemStack(item, count);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static boolean hasItem(ServerPlayer player, Item item) {
        if (item == null) return false;
        return player.getInventory().contains(new ItemStack(item));
    }
}
