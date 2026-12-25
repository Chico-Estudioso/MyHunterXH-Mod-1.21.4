package com.myhunterxh.phone;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Contactos de jugadores del Teléfono (Fase 10.4b, multijugador). Shift + clic derecho sobre otro
 * jugador (con el teléfono en mano) le envía una solicitud; si acepta (clic en el chat), ambos
 * quedan añadidos a la lista de contactos del otro. Desde la pestaña de Jugadores, pulsar un
 * contacto abre un /msg con él.
 */
public final class PhonePlayerContacts {

    private PhonePlayerContacts() {}

    /** Solicitudes pendientes: destinatario -> solicitante. Transitorio. */
    private static final Map<UUID, UUID> PENDING = new HashMap<>();

    /** A pide ser contacto de B. */
    public static void request(ServerPlayer from, ServerPlayer to) {
        if (from.getUUID().equals(to.getUUID())) return;
        INenCapability toCap = NenCapabilityProvider.get(to);
        if (toCap.getPhoneContacts().contains(from.getStringUUID())) {
            from.sendSystemMessage(Component.translatable("phone.myhunterxh.contact.already"));
            return;
        }
        PENDING.put(to.getUUID(), from.getUUID());
        from.sendSystemMessage(Component.translatable("phone.myhunterxh.contact.sent", to.getName()));

        Component accept = Component.translatable("phone.myhunterxh.contact.accept").withStyle(s -> s.withClickEvent(
                new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/hxhcontact accept " + from.getStringUUID())));
        to.sendSystemMessage(Component.translatable("phone.myhunterxh.contact.asks", from.getName()).append(accept));
    }

    /** B acepta la solicitud del solicitante {@code requesterUuid}. */
    public static void accept(ServerPlayer accepter, String requesterUuid) {
        UUID reqId;
        try { reqId = UUID.fromString(requesterUuid); } catch (IllegalArgumentException e) { return; }
        UUID pending = PENDING.get(accepter.getUUID());
        if (pending == null || !pending.equals(reqId)) {
            accepter.sendSystemMessage(Component.translatable("phone.myhunterxh.contact.none"));
            return;
        }
        PENDING.remove(accepter.getUUID());

        INenCapability accCap = NenCapabilityProvider.get(accepter);
        accCap.addPhoneContact(reqId.toString());
        NenCapabilityProvider.sync(accepter);

        MinecraftServer server = accepter.getServer();
        ServerPlayer requester = server == null ? null : server.getPlayerList().getPlayer(reqId);
        if (requester != null) {
            INenCapability reqCap = NenCapabilityProvider.get(requester);
            reqCap.addPhoneContact(accepter.getStringUUID());
            NenCapabilityProvider.sync(requester);
            requester.sendSystemMessage(Component.translatable("phone.myhunterxh.contact.accepted", accepter.getName()));
        }
        accepter.sendSystemMessage(Component.translatable("phone.myhunterxh.contact.added"));
    }

    /** Nombres de los contactos de jugador (resueltos) en CSV, para la pantalla. */
    public static String namesCsv(MinecraftServer server, INenCapability cap) {
        StringBuilder sb = new StringBuilder();
        for (String uuidStr : cap.getPhoneContacts()) {
            String name = resolveName(server, uuidStr);
            if (name == null) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(name);
        }
        return sb.toString();
    }

    private static String resolveName(MinecraftServer server, String uuidStr) {
        try {
            UUID id = UUID.fromString(uuidStr);
            ServerPlayer online = server.getPlayerList().getPlayer(id);
            if (online != null) return online.getName().getString();
            return server.getProfileCache() == null ? null
                    : server.getProfileCache().get(id).map(p -> p.getName()).orElse("Cazador");
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
