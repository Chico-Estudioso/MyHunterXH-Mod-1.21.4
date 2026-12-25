package com.myhunterxh.story;

import com.myhunterxh.network.OpenStoryChoicePacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Preguntas de la historia. El servidor recuerda qué preguntó y a quién; el cliente solo devuelve el número de la
 * opción. Si cierra la pantalla sin elegir, no pasa nada: la pregunta se puede volver a abrir.
 */
public final class StoryChoices {

    /** Respuesta que llega cuando el jugador cierra la pantalla. */
    public static final int CLOSED = -1;

    /**
     * @param id     lo que recibe el código que pregunta
     * @param label  lo que se lee en el botón
     * @param detail consecuencia, en pequeño bajo el botón (vacío = sin detalle)
     */
    public record Option(String id, Component label, Component detail) {
        public Option(String id, String label, String detail) {
            this(id, Component.literal(label), Component.literal(detail));
        }
    }

    private record Pending(int ticket, List<Option> options, BiConsumer<ServerPlayer, String> onPick, Runnable onClose) {}

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static int tickets;

    private StoryChoices() {}

    /**
     * Abre una pregunta.
     *
     * @param entity  id de la entidad que habla (se ve en 3D)
     * @param speaker nombre que se muestra
     * @param onPick  recibe el id de la opción elegida
     * @param onClose qué hacer si cierra sin elegir, o {@code null}
     */
    public static void ask(ServerPlayer p, String entity, String speaker, String text, List<Option> options,
                           BiConsumer<ServerPlayer, String> onPick, Runnable onClose) {
        int ticket = ++tickets;
        PENDING.put(p.getUUID(), new Pending(ticket, List.copyOf(options), onPick, onClose));
        PacketDistributor.sendToPlayer(p, new OpenStoryChoicePacket(ticket, entity, speaker, text,
                options.stream().map(Option::label).toList(), options.stream().map(Option::detail).toList()));
    }

    /** Respuesta del cliente. Solo vale para la última pregunta abierta y para una opción que existía. */
    public static void answer(ServerPlayer p, int ticket, int index) {
        Pending pending = PENDING.get(p.getUUID());
        if (pending == null || pending.ticket != ticket) return;
        PENDING.remove(p.getUUID());
        if (index >= 0 && index < pending.options.size()) {
            pending.onPick.accept(p, pending.options.get(index).id());
        } else if (pending.onClose != null) {
            pending.onClose.run();
        }
    }

    /** Número de la pregunta que tiene abierta, o 0. */
    public static int openTicket(ServerPlayer p) {
        Pending pending = PENDING.get(p.getUUID());
        return pending == null ? 0 : pending.ticket;
    }

    public static void clear(ServerPlayer p) {
        PENDING.remove(p.getUUID());
    }

    static void clearAll() {
        PENDING.clear();
    }
}
