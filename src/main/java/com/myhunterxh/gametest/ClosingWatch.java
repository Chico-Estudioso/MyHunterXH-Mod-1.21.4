package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Map;

/**
 * Vigila que la partida se cierre. Un servidor que se queda guardando para siempre deja a quien juega mirando «Guardando mundo», y a la CI
 * esperando sin decir nada: aquí se cuenta en qué está parado y se corta.
 */
public final class ClosingWatch {

    /** Segundos que se le dan. Cerrar tarda uno o dos; en la máquina más lenta, diez. */
    private static final int PATIENCE = 90;

    private ClosingWatch() {}

    /** @param tag con qué palabra empieza el error que busca la CI: «CLIENTE» o «ISLA». */
    public static void start(MinecraftServer server, String tag) {
        Thread t = new Thread(() -> watch(server, tag), "myhunterxh-cierre");
        t.setDaemon(true);
        t.start();
    }

    private static void watch(MinecraftServer server, String tag) {
        try {
            for (int i = 0; i < PATIENCE; i++) {
                Thread.sleep(1_000);
                if (server.isShutdown()) return;
            }
            MyHunterXH.LOGGER.error("{} ERROR: la partida no se cierra en {} s", tag, PATIENCE);
            for (int i = 0; i < 2; i++) {
                for (ServerLevel level : server.getAllLevels()) {
                    try {
                        pending(level);
                    } catch (RuntimeException e) { // el servidor sigue tocándolo mientras se mira
                        MyHunterXH.LOGGER.error("CIERRE {}: {}", level.dimension().location(), e.toString());
                    }
                }
                threads(i == 0);
                Thread.sleep(3_000);
            }
        } catch (InterruptedException e) {
            return;
        }
        Runtime.getRuntime().halt(1);
    }

    /** Lo que le queda por soltar a una dimensión, que es lo que Minecraft espera para cerrar. */
    private static void pending(ServerLevel level) {
        Object cache = level.getChunkSource(), map = read(cache, "chunkMap"), tickets = read(read(cache, "distanceManager"), "tickets");
        StringBuilder b = new StringBuilder();
        for (String f : new String[]{"pendingUnloads", "updatingChunkMap", "toDrop", "unloadQueue", "pendingGenerationTasks"}) b.append(' ').append(f).append('=').append(size(read(map, f)));
        MyHunterXH.LOGGER.error("CIERRE {}:{} tickets={}", level.dimension().location(), b, size(tickets));
        if (read(map, "updatingChunkMap") instanceof Map<?, ?> holders) {
            holders.values().stream().limit(6).forEach(h -> MyHunterXH.LOGGER.error("CIERRE   trozo {} nivel {} estado {} usos {}",
                    call(h, "getPos"), call(h, "getTicketLevel"), call(h, "getPersistedStatus"), read(h, "generationRefCount")));
        }
        if (tickets instanceof Map<?, ?> all) all.entrySet().stream().limit(6).forEach(e -> MyHunterXH.LOGGER.error("CIERRE   ticket {}", e.getValue()));
    }

    /** Dónde está cada hilo del servidor: el principal siempre, y los que generan terreno la primera vez. */
    private static void threads(boolean workers) {
        for (Map.Entry<Thread, StackTraceElement[]> e : Thread.getAllStackTraces().entrySet()) {
            String name = e.getKey().getName();
            if (!name.equals("Server thread") && !(workers && (name.startsWith("Worker-") || name.startsWith("Render")))) continue;
            StringBuilder b = new StringBuilder("CIERRE hilo ").append(name).append(' ').append(e.getKey().getState());
            StackTraceElement[] at = e.getValue();
            for (int i = 0; i < Math.min(at.length, 45); i++) b.append("\n    ").append(at[i]);
            MyHunterXH.LOGGER.error(b.toString());
        }
    }

    private static int size(Object o) { return o instanceof Map<?, ?> m ? m.size() : o instanceof Collection<?> c ? c.size() : -1; }

    private static Object read(Object from, String name) {
        for (Class<?> c = from == null ? null : from.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(from);
            } catch (NoSuchFieldException e) {
                // está en una clase de más arriba, o se llama de otra manera
            } catch (ReflectiveOperationException | RuntimeException e) {
                return null;
            }
        }
        return null;
    }

    private static Object call(Object on, String name) {
        try {
            return on.getClass().getMethod(name).invoke(on);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "?";
        }
    }
}
