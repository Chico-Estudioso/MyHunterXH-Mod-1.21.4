package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Registra los mensajes del mod. En una partida de un jugador Minecraft entrega el mensaje tal cual, sin escribirlo: uno mal escrito, o un
 * cliente que cuenta con el objeto del servidor, solo falla al jugar en red. En la CI ({@code -Dmyhunterxh.wire=true}) cada mensaje se
 * escribe y se vuelve a leer antes de usarlo, como si viniera de otro ordenador.
 */
public final class Wire {

    private static final boolean ON = Boolean.getBoolean("myhunterxh.wire");
    /** Lo más que deja mandar Minecraft de una vez al cliente y al servidor, en bytes. */
    private static final int TO_CLIENT = 1_048_576, TO_SERVER = 32_767;

    /** Todos los del mod y cómo se escribe cada uno. */
    private static final Map<String, StreamCodec<? super RegistryFriendlyByteBuf, ? extends CustomPacketPayload>> KNOWN = Collections.synchronizedMap(new TreeMap<>());
    private static final Set<String> SEEN = Collections.synchronizedSet(new TreeSet<>());
    private static final List<String> PROBLEMS = Collections.synchronizedList(new ArrayList<>());

    private final PayloadRegistrar to;

    Wire(PayloadRegistrar to) { this.to = to; }

    <T extends CustomPacketPayload> void playToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        to.playToClient(type, codec, through(type, codec, handler, TO_CLIENT));
    }

    <T extends CustomPacketPayload> void playToServer(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        to.playToServer(type, codec, through(type, codec, handler, TO_SERVER));
    }

    private static <T extends CustomPacketPayload> IPayloadHandler<T> through(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                               IPayloadHandler<T> handler, int most) {
        String name = type.id().getPath();
        KNOWN.put(name, codec);
        if (!ON) return handler;
        return (payload, context) -> handler.handle(again(name, codec, payload, context.player().registryAccess(), most), context);
    }

    /** Lo escribe y lo vuelve a leer. Si no puede, lo apunta y sigue con el que había. */
    private static <T> T again(String name, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, T payload, RegistryAccess registries, int most) {
        SEEN.add(name);
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries, ConnectionType.NEOFORGE);
        try {
            codec.encode(buf, payload);
            int size = buf.readableBytes();
            T copy = codec.decode(buf);
            if (buf.isReadable()) problem(name + ": al leerlo sobran " + buf.readableBytes() + " bytes de " + size);
            if (size > most) problem(name + ": ocupa " + size + " bytes y caben " + most);
            return copy;
        } catch (RuntimeException e) {
            MyHunterXH.LOGGER.error("RED {}", name, e);
            problem(name + ": " + e);
            return payload;
        } finally {
            buf.release();
        }
    }

    private static void problem(String text) { if (!PROBLEMS.contains(text)) PROBLEMS.add(text); }

    /** Todos los mensajes del mod, por su nombre. */
    public static Map<String, StreamCodec<? super RegistryFriendlyByteBuf, ? extends CustomPacketPayload>> known() { return Map.copyOf(KNOWN); }

    /** Lo que ha ido mal hasta ahora. */
    public static List<String> problems() { return List.copyOf(PROBLEMS); }

    /** Cuántos han pasado y cuáles no han salido. */
    public static String summary() {
        Set<String> missing = new TreeSet<>(KNOWN.keySet());
        missing.removeAll(SEEN);
        return SEEN.size() + " de " + KNOWN.size() + " mensajes" + (missing.isEmpty() ? "" : ", no han salido " + missing);
    }
}
