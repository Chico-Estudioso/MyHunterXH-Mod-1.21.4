package com.myhunterxh.exam;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenAssignment;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Controlador del examen de Cazador. Lleva el progreso por jugador a traves de las
 * fases y, al completarlo, desbloquea el Nen y asigna un tipo aleatorio. La fase del
 * test de preguntas se valida aqui (el cliente solo recoge las respuestas).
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

    private final Map<UUID, Long> retryAvailableAt = new HashMap<>();

    private HunterExam() {}

    /** Inicia el examen (Fase 0 -> 1) si el jugador puede. */
    public boolean begin(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (cap.isNenUnlocked()) {
            player.sendSystemMessage(Component.literal("Ya eres un Cazador con Nen."));
            return false;
        }
        Long retry = retryAvailableAt.get(player.getUUID());
        long now = System.currentTimeMillis();
        if (retry != null && now < retry) {
            long mins = (retry - now) / 60000L + 1;
            player.sendSystemMessage(Component.literal("Debes esperar " + mins + " min para reintentar."));
            return false;
        }
        cap.setExamPhase(ExamPhase.KNOWLEDGE.getIndex());
        NenCapabilityProvider.sync(player);
        player.sendSystemMessage(Component.literal("Examen iniciado: Fase de Conocimiento."));
        return true;
    }

    /**
     * Evalua el resultado del test de conocimiento (servidor). Si aprueba, avanza;
     * si no, programa el reintento.
     */
    public void submitQuiz(ServerPlayer player, int correct, int total) {
        INenCapability cap = NenCapabilityProvider.get(player);
        int min = NenConfig.COMMON.examQuizMinCorrect.get();
        if (correct >= min) {
            cap.setExamPhase(ExamPhase.ENDURANCE.getIndex());
            NenCapabilityProvider.sync(player);
            player.sendSystemMessage(Component.literal(
                    "Aprobado (" + correct + "/" + total + "). Pasas a la Arena de Resistencia."));
        } else {
            fail(player, "Test fallido (" + correct + "/" + total + ").");
        }
    }

    /** Marca el fallo de una fase y programa el reintento configurado. */
    public void fail(ServerPlayer player, String reason) {
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setExamPhase(ExamPhase.REGISTRATION.getIndex());
        long delay = NenConfig.COMMON.examRetryMinutes.get() * 60000L;
        retryAvailableAt.put(player.getUUID(), System.currentTimeMillis() + delay);
        NenCapabilityProvider.sync(player);
        player.sendSystemMessage(Component.literal(reason + " Reintenta mas tarde."));
    }

    /** Avanza la fase actual a la siguiente (resistencia -> ingenio -> final). */
    public void advance(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        ExamPhase next = ExamPhase.byIndex(cap.getExamPhase()).next();
        cap.setExamPhase(Math.min(next.getIndex(), 3));
        NenCapabilityProvider.sync(player);
        if (next == ExamPhase.FINAL) {
            completeFinal(player);
        }
    }

    /** Fase final: Netero entrega la tarjeta, se desbloquea el Nen y su tipo. */
    public void completeFinal(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        String line = NETERO_LINES[player.getRandom().nextInt(NETERO_LINES.length)];
        player.sendSystemMessage(Component.literal("[Isaac Netero] " + line));

        cap.setExamCompleted(true);
        cap.setNenUnlocked(true);
        cap.setNenType(NenAssignment.roll(player.getRandom()));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());

        // Entrega la Tarjeta de Cazador.
        player.getInventory().add(new net.minecraft.world.item.ItemStack(
                com.myhunterxh.common.registry.ModItems.HUNTER_CARD.get()));
        // Entrega la Copa con Hoja para revelar el tipo.
        player.getInventory().add(new net.minecraft.world.item.ItemStack(
                com.myhunterxh.common.registry.ModItems.SILVER_CUP_LEAF.get()));

        NenCapabilityProvider.sync(player);
        player.sendSystemMessage(Component.literal(
                "¡Eres un Cazador! Usa la Copa con Hoja para revelar tu tipo de Nen."));
    }
}
