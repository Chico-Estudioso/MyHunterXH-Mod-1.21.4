package com.myhunterxh.story;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Diálogos de la historia, a ritmo de lectura: cada línea espera según lo que tarda en leerse la anterior. Cómo se enseñan lo dice {@link Speech}.
 *
 * <p>Lo que cambia la partida (capítulo, premios) se aplica <b>antes</b> de hablar. Si el jugador se desconecta a
 * media conversación solo se pierden las frases.</p>
 */
public final class StoryDialogue {

    /** Una línea que decir, o algo que hacer al llegarle el turno. */
    private record Step(String line, Consumer<ServerPlayer> action) {}

    private static final class Queue {
        private final Deque<Step> steps = new ArrayDeque<>();
        private int wait;
    }

    private static final Map<UUID, Queue> QUEUES = new HashMap<>();

    private StoryDialogue() {}

    public static void play(ServerPlayer p, List<String> lines) {
        play(p, lines, null);
    }

    /** Dice las líneas en orden (detrás de lo que ya esté sonando) y al acabar ejecuta {@code after}. */
    public static void play(ServerPlayer p, List<String> lines, Consumer<ServerPlayer> after) {
        Queue q = QUEUES.computeIfAbsent(p.getUUID(), id -> new Queue());
        for (String line : lines) q.steps.add(new Step(line, null));
        if (after != null) q.steps.add(new Step(null, after));
    }

    public static boolean isPlaying(ServerPlayer p) {
        return QUEUES.containsKey(p.getUUID());
    }

    public static void clear(ServerPlayer p) {
        QUEUES.remove(p.getUUID());
    }

    static void clearAll() {
        QUEUES.clear();
    }

    /** Que venga la siguiente frase ya. */
    static void hurry(ServerPlayer p) {
        Queue q = QUEUES.get(p.getUUID());
        if (q != null) q.wait = Math.min(q.wait, 1);
    }

    static void tick(MinecraftServer server) {
        if (QUEUES.isEmpty()) return;
        // Copia: una acción puede abrir otro diálogo.
        for (UUID id : List.copyOf(QUEUES.keySet())) {
            Queue q = QUEUES.get(id);
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (q == null) continue;
            if (p == null) {
                QUEUES.remove(id);
                continue;
            }
            if (q.wait > 0) {
                q.wait--;
                continue;
            }
            Step step = q.steps.poll();
            if (step == null) {
                QUEUES.remove(id);
            } else if (step.action != null) {
                step.action.accept(p);
            } else {
                q.wait = Speech.tell(p, step.line);
            }
        }
    }
}
