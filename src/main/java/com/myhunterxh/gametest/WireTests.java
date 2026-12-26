package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.network.Wire;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Cada mensaje del mod se escribe y se vuelve a leer con datos de todo tipo, y tiene que salir igual. En una partida de un jugador Minecraft no
 * los escribe: un campo cambiado de orden o que se corta solo se notaría en un servidor. Los datos se inventan mirando los campos del
 * {@code record}, así que uno nuevo se prueba solo.
 */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WireTests {

    /** Mandan un número en un byte (o en tres) a propósito: son posiciones de una lista corta o notas que nunca pasan de ahí. */
    private static final Set<String> NARROW = Set.of("attribute_action", "fusion_action", "rival_sheets", "harvest_part");

    private WireTests() {}

    /** Con todo a cero o vacío, con datos corrientes, con números grandes y con negativos. */
    private enum Kind { EMPTY, PLAIN, LARGE, NEGATIVE }

    @GameTest(template = "test_floor", timeoutTicks = 100)
    public static void everyMessageArrivesAsItWas(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        List<String> wrong = new ArrayList<>();
        var all = new TreeMap<>(Wire.known());
        all.forEach((name, codec) -> {
            for (Kind kind : Kind.values()) {
                if (NARROW.contains(name) && (kind == Kind.LARGE || kind == Kind.NEGATIVE)) continue;
                try {
                    String why = roundTrip(message(name), codec, registries, kind);
                    if (why != null) wrong.add(name + " (" + kind + "): " + why);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    wrong.add(name + " (" + kind + "): " + (e.getCause() == null ? e : e.getCause()));
                }
            }
        });
        MyHunterXH.LOGGER.info("RED: {} mensajes escritos y leídos, {} mal", all.size(), wrong.size());
        helper.assertTrue(all.size() > 80, "Solo hay " + all.size() + " mensajes registrados");
        helper.assertTrue(wrong.isEmpty(), "No llegan como salieron: " + String.join(" · ", wrong));
        helper.succeed();
    }

    /** {@code open_shop} es {@code OpenShopPacket}. */
    private static Class<?> message(String name) throws ClassNotFoundException {
        StringBuilder out = new StringBuilder(Wire.class.getPackageName()).append('.');
        for (String word : name.split("_")) out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        return Class.forName(out.append("Packet").toString());
    }

    @SuppressWarnings("unchecked")
    private static <T> String roundTrip(Class<?> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, RegistryAccess registries, Kind kind)
            throws ReflectiveOperationException {
        T sent = (T) new Inventor(kind).make(type);
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries, ConnectionType.NEOFORGE);
        try {
            codec.encode(buf, sent);
            T got = codec.decode(buf);
            if (buf.isReadable()) return "sobran " + buf.readableBytes() + " bytes";
            return difference(type.getSimpleName(), sent, got);
        } finally {
            buf.release();
        }
    }

    /** En qué no se parecen, o nada. Una lista de números no sabe compararse sola, y un objeto tampoco. */
    private static String difference(String where, Object a, Object b) throws ReflectiveOperationException {
        if (a instanceof ItemStack one && b instanceof ItemStack other) return ItemStack.matches(one, other) ? null : where + ": " + one + " y " + other;
        if (a != null && b != null && a.getClass().isArray()) {
            if (Array.getLength(a) != Array.getLength(b)) return where + ": " + Array.getLength(a) + " y " + Array.getLength(b);
            for (int i = 0; i < Array.getLength(a); i++) {
                String why = difference(where + "[" + i + "]", Array.get(a, i), Array.get(b, i));
                if (why != null) return why;
            }
            return null;
        }
        if (a instanceof List<?> one && b instanceof List<?> other && one.size() == other.size()) {
            for (int i = 0; i < one.size(); i++) {
                String why = difference(where + "[" + i + "]", one.get(i), other.get(i));
                if (why != null) return why;
            }
            return null;
        }
        if (a != null && b != null && a.getClass().isRecord() && a.getClass() == b.getClass()) {
            for (RecordComponent c : a.getClass().getRecordComponents()) {
                c.getAccessor().setAccessible(true);
                String why = difference(where + "." + c.getName(), c.getAccessor().invoke(a), c.getAccessor().invoke(b));
                if (why != null) return why;
            }
            return null;
        }
        return java.util.Objects.equals(a, b) ? null : where + ": sale " + a + " y llega " + b;
    }

    /** Se inventa los datos: cada campo lleva uno distinto, para que cambiar dos de orden se note. */
    private static final class Inventor {
        private final Kind kind;
        private int next = 1;

        Inventor(Kind kind) { this.kind = kind; }

        Object make(Class<?> type) throws ReflectiveOperationException {
            RecordComponent[] parts = type.getRecordComponents();
            Constructor<?> maker = type.getDeclaredConstructor(Arrays.stream(parts).map(RecordComponent::getType).toArray(Class<?>[]::new));
            maker.setAccessible(true);
            Object[] values = new Object[parts.length];
            for (int i = 0; i < parts.length; i++) values[i] = value(parts[i].getGenericType());
            return maker.newInstance(values);
        }

        private int number() {
            next++;
            return switch (kind) {
                case EMPTY -> 0;
                case PLAIN -> next % 100;
                case LARGE -> 70_000_000 + next;
                case NEGATIVE -> -next;
            };
        }

        private Object value(Type type) throws ReflectiveOperationException {
            if (type instanceof ParameterizedType p) {
                Type[] of = p.getActualTypeArguments();
                if (p.getRawType() == Map.class) {
                    Map<Object, Object> out = new LinkedHashMap<>();
                    if (kind != Kind.EMPTY) for (int i = 0; i < 3; i++) out.put(value(of[0]), value(of[1]));
                    return out;
                }
                List<Object> out = new ArrayList<>();
                if (kind != Kind.EMPTY) for (int i = 0; i < 3; i++) out.add(value(of[0]));
                return out;
            }
            Class<?> c = (Class<?>) type;
            if (c == int.class || c == Integer.class) return number();
            if (c == long.class) return number() * 5_000_000_011L;
            if (c == float.class) return number() + 0.25F;
            if (c == double.class) return number() + 0.125;
            if (c == boolean.class) return kind != Kind.EMPTY && number() % 2 == 0;
            if (c == String.class) return kind == Kind.EMPTY ? "" : "ñandú_" + number();
            if (c.isEnum()) return c.getEnumConstants()[kind == Kind.EMPTY ? 0 : c.getEnumConstants().length - 1 - next++ % c.getEnumConstants().length];
            if (c == BlockPos.class) return new BlockPos(number() % 1_000_000, number() % 300, number() % 1_000_000);
            if (c == Vec3.class) return new Vec3(number() + 0.5, number() + 0.5, number() + 0.5);
            if (c == Component.class) return kind == Kind.EMPTY ? Component.empty() : Component.translatable("item.myhunterxh.nen_book", number() + "").withColor(0x32CD32);
            if (c == ItemStack.class) return kind == Kind.EMPTY ? ItemStack.EMPTY : new ItemStack(Items.ENDER_PEARL, 3);
            if (c == CompoundTag.class) {
                CompoundTag tag = new CompoundTag();
                if (kind == Kind.EMPTY) return tag;
                tag.putInt("numero", number());
                tag.putString("texto", "ñandú_" + number());
                tag.put("dentro", new CompoundTag());
                return tag;
            }
            if (c.isArray()) {
                Object out = Array.newInstance(c.getComponentType(), HunterAttribute.COUNT);
                for (int i = 0; i < HunterAttribute.COUNT; i++) Array.set(out, i, value(c.getComponentType()));
                return out;
            }
            if (c.isRecord()) return make(c);
            throw new IllegalArgumentException("No sé inventarme un " + c.getName());
        }
    }
}
