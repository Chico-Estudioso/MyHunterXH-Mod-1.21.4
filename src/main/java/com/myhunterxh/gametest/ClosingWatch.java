package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * Vigila que la partida se cierre. Un servidor que se queda guardando para siempre deja a quien juega mirando «Guardando mundo», y a la CI
 * esperando sin decir nada: aquí se cuenta en qué está parado y se corta.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class ClosingWatch {

    /** Segundos que se le dan. Cerrar tarda uno o dos; en la máquina más lenta, diez. */
    private static final int PATIENCE = 90;

    private ClosingWatch() {}

    /** En el servidor con el {@code .jar}, solo si se lo piden los guiones de la CI ({@code .github/servidor.sh}). */
    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) {
        if (Boolean.getBoolean("myhunterxh.cierre")) start(event.getServer(), "SERVIDOR");
    }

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
        Object cache = level.getChunkSource(), map = read(cache, "chunkMap"), distances = read(cache, "distanceManager"), tickets = read(distances, "tickets");
        StringBuilder b = new StringBuilder();
        for (String f : new String[]{"pendingUnloads", "updatingChunkMap", "toDrop", "unloadQueue", "pendingGenerationTasks"}) b.append(' ').append(f).append('=').append(size(read(map, f)));
        MyHunterXH.LOGGER.error("CIERRE {}:{} tickets={} luz={} puntos={} cola={}", level.dimension().location(), b, size(tickets),
                call(read(map, "lightEngine"), "hasLightWork"), call(read(map, "poiManager"), "hasWork"), call(read(map, "queueSorter"), "hasWork"));
        if (read(map, "updatingChunkMap") instanceof Map<?, ?> holders) {
            // Primero los que alguien tiene cogidos: son los que no dejan cerrar.
            holders.values().stream().sorted(Comparator.comparing(h -> "0".equals(String.valueOf(read(h, "generationRefCount"))))).limit(12).forEach(h -> {
                MyHunterXH.LOGGER.error("CIERRE   trozo {} nivel {} estado {} usos {} empezado {} permitido {} pasos {}", call(h, "getPos"), call(h, "getTicketLevel"),
                        call(h, "getPersistedStatus"), read(h, "generationRefCount"), read(h, "startedWork"), read(h, "highestAllowedStatus"), steps(read(h, "futures")));
                Object task = call(read(h, "task"), "get");
                if (task != null && !"?".equals(task)) MyHunterXH.LOGGER.error("CIERRE     tarea{}", fields(task));
            });
        }
        if (tickets instanceof Map<?, ?> all) all.entrySet().stream().limit(6).forEach(e -> MyHunterXH.LOGGER.error("CIERRE   ticket {}", e.getValue()));
    }

    /** Por dónde va la generación de un trozo: un signo por paso. */
    private static String steps(Object futures) {
        if (!(futures instanceof AtomicReferenceArray<?> all)) return "?";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < all.length(); i++) b.append(!(all.get(i) instanceof CompletableFuture<?> f) ? '.' : f.isCompletedExceptionally() ? '!' : f.isDone() ? '+' : '-');
        return b.toString();
    }

    private static String fields(Object of) {
        StringBuilder b = new StringBuilder();
        for (Field f : of.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) continue;
            String text = String.valueOf(read(of, f.getName()));
            b.append(' ').append(f.getName()).append('=').append(text, 0, Math.min(160, text.length()));
        }
        return b.toString();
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
        if (on == null) return "?";
        try {
            return on.getClass().getMethod(name).invoke(on);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "?";
        }
    }
}
