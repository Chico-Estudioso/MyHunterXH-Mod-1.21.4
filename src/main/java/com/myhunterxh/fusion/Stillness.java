package com.myhunterxh.fusion;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;

/** A quién se le ha parado el tiempo. No se para el mundo: solo dejan de avanzar los que estaban cerca. Lo que se les pegue se guarda. */
public final class Stillness {

    private static final class Held {
        final ServerPlayer by;
        float stored;

        Held(ServerPlayer by) { this.by = by; }
    }

    /** Solo del servidor. */
    private static final Map<Entity, Held> HELD = new IdentityHashMap<>();

    private Stillness() {}

    public static boolean holds(Entity e) { return !e.level().isClientSide() && HELD.containsKey(e); }

    public static void hold(Entity e, ServerPlayer by) { HELD.putIfAbsent(e, new Held(by)); }

    /** Vuelve a andar. Devuelve lo que se le ha pegado mientras. */
    public static float free(Entity e) {
        Held was = HELD.remove(e);
        return was == null ? 0 : was.stored;
    }

    /** Guarda un golpe para luego. False si a ese no se le ha parado nada, o no lo ha parado quien pega. */
    static boolean store(LivingEntity target, @Nullable Entity from, float amount) {
        Held now = HELD.get(target);
        if (now == null || now.by != from) return false;
        now.stored += amount;
        return true;
    }

    static void clear() { HELD.clear(); }
}
