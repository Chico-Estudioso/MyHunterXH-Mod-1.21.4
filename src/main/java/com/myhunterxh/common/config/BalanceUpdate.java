package com.myhunterxh.common.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.myhunterxh.MyHunterXH;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/**
 * Hace que el balance nuevo llegue a una partida que ya existe. Minecraft no toca los números que ya están escritos en el
 * archivo de configuración, así que un cambio en {@link NenConfig} solo lo notarían las instalaciones nuevas.
 *
 * <p>Al lado del archivo se guarda qué valor traía el mod en cada número. Al cargar, los que siguen como venían pasan al
 * valor nuevo y los que alguien cambió a mano se respetan. La primera vez no hay con qué comparar: se ponen todos al día y
 * queda una copia del archivo anterior. Los interruptores no se tocan nunca.</p>
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class BalanceUpdate {

    private static final String BASE = "myhunterxh-balance.properties";

    private BalanceUpdate() {}

    @SubscribeEvent
    public static void onLoad(final ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() != NenConfig.SPEC) return;
        Path dir = FMLPaths.CONFIGDIR.get(), base = dir.resolve(BASE);
        Map<String, ModConfigSpec.ConfigValue<?>> values = values();
        try {
            Properties before = new Properties();
            if (Files.exists(base)) {
                try (Reader in = Files.newBufferedReader(base)) { before.load(in); }
            }
            Path file = dir.resolve(event.getConfig().getFileName());
            Path copy = dir.resolve(event.getConfig().getFileName() + ".anterior");
            boolean first = before.isEmpty();
            if (first && Files.exists(file)) Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
            int changed = apply(values, before);
            if (changed > 0) {
                NenConfig.SPEC.save();
                MyHunterXH.LOGGER.info("Balance actualizado: {} números nuevos.{}", changed, first ? " El archivo anterior está en " + copy : "");
            } else if (first) {
                Files.deleteIfExists(copy); // no ha cambiado nada: la copia sobra
            }
            Properties now = new Properties();
            values.forEach((path, value) -> now.setProperty(path, String.valueOf(value.getDefault())));
            try (Writer out = Files.newBufferedWriter(base)) {
                now.store(out, "Valores que trae el mod. No editar: se cambian en " + event.getConfig().getFileName());
            }
        } catch (IOException e) {
            MyHunterXH.LOGGER.error("No se ha podido poner al día el balance", e);
        }
    }

    /** Pasa a su valor nuevo lo que siga como lo trajo el mod. Devuelve cuántos han cambiado. */
    public static int apply(Map<String, ModConfigSpec.ConfigValue<?>> values, Properties before) {
        int changed = 0;
        for (var e : values.entrySet()) {
            String was = before.getProperty(e.getKey());
            String is = String.valueOf(e.getValue().get());
            boolean untouched = before.isEmpty() || was != null && same(was, is);
            if (!untouched || same(is, String.valueOf(e.getValue().getDefault()))) continue;
            reset(e.getValue());
            changed++;
        }
        return changed;
    }

    private static <T> void reset(ModConfigSpec.ConfigValue<T> value) {
        value.set(value.getDefault());
    }

    private static boolean same(String a, String b) {
        try {
            return Double.parseDouble(a) == Double.parseDouble(b); // 2 y 2.0 son lo mismo
        } catch (NumberFormatException e) {
            return a.equals(b);
        }
    }

    /** Todos los números, por su ruta en el archivo. */
    public static Map<String, ModConfigSpec.ConfigValue<?>> values() {
        Map<String, ModConfigSpec.ConfigValue<?>> out = new TreeMap<>();
        collect(NenConfig.SPEC.getValues(), out);
        return out;
    }

    private static void collect(UnmodifiableConfig config, Map<String, ModConfigSpec.ConfigValue<?>> out) {
        for (Object o : config.valueMap().values()) {
            if (o instanceof UnmodifiableConfig inner) collect(inner, out);
            else if (o instanceof ModConfigSpec.ConfigValue<?> v && v.getDefault() instanceof Number) {
                out.put(String.join(".", v.getPath()), v);
            }
        }
    }
}
