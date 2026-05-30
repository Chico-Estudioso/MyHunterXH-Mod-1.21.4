package com.myhunterxh.nen.mau;

import com.myhunterxh.MyHunterXH;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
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
    }

    private static final List<Active> ACTIVE = new ArrayList<>();

    private MauEffects() {}

    public static void add(Active effect) {
        ACTIVE.add(effect);
    }

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        ACTIVE.removeIf(a -> !safeTick(a));
    }

    private static boolean safeTick(Active a) {
        try {
            return a.tick();
        } catch (Exception e) {
            return false; // un efecto que falle no debe romper el bucle del servidor
        }
    }
}
