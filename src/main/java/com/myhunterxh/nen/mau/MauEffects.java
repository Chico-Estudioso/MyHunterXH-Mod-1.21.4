package com.myhunterxh.nen.mau;

import com.myhunterxh.MyHunterXH;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Gestor de efectos Mau con duracion (rayo sostenido del Emisor, zona de dominio del
 * Especialista, lanzamiento diferido del Manipulador). Cada efecto activo se tickea en
 * el servidor; cuando su {@link Active#tick()} devuelve false, se retira.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class MauEffects {

    /** Efecto temporizado del lado servidor. */
    public interface Active {
        /** Avanza un tick. Devuelve true mientras siga activo, false para terminar. */
        boolean tick();

        /** El servidor se cierra con el efecto a medias: lo que haya puesto en el mundo se recoge aquí. */
        default void close() {}
    }

    private static final List<Active> ACTIVE = new ArrayList<>();
    /** Los que nacen mientras se avanzan los demás (una zona que confunde a quien la pisa) entran en el tick siguiente. */
    private static final List<Active> BORN = new ArrayList<>();

    private MauEffects() {}

    public static void add(Active effect) {
        BORN.add(com.myhunterxh.nen.in.Unseen.keep(effect));
    }

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        ACTIVE.addAll(BORN);
        BORN.clear();
        if (!ACTIVE.isEmpty()) ACTIVE.removeIf(a -> !safeTick(a));
    }

    @SubscribeEvent
    public static void onServerStopping(final ServerStoppingEvent event) {
        ACTIVE.addAll(BORN);
        BORN.clear();
        ACTIVE.forEach(Active::close);
        ACTIVE.clear();
    }

    private static boolean safeTick(Active a) {
        try {
            return a.tick();
        } catch (Exception e) {
            return false; // un efecto que falle no debe romper el bucle del servidor
        }
    }
}
