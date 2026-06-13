package com.myhunterxh.phone;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Seguimiento de los NPC convocados como duelo desde el Teléfono. Cada uno desaparece al morir
 * o al cumplirse su plazo (gane o pierda el jugador), para no dejar contactos sueltos por el mundo.
 */
public final class PhoneDuels {

    private PhoneDuels() {}

    private record Tracked(String dimension, long deadline) {}

    private static final Map<UUID, Tracked> ACTIVE = new HashMap<>();

    public static void track(UUID entity, String dimension, long deadline) {
        ACTIVE.put(entity, new Tracked(dimension, deadline));
    }

    /** Llamado cada tick de servidor: limpia duelos muertos o caducados. */
    public static void tickAll(MinecraftServer server) {
        if (ACTIVE.isEmpty()) return;
        Iterator<Map.Entry<UUID, Tracked>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Tracked> e = it.next();
            Tracked t = e.getValue();
            ResourceLocation dim = ResourceLocation.tryParse(t.dimension());
            ServerLevel level = dim == null ? null
                    : server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
            if (level == null) { it.remove(); continue; }
            Entity ent = level.getEntity(e.getKey());
            if (ent == null || !ent.isAlive() || level.getGameTime() >= t.deadline()) {
                if (ent != null && ent.isAlive()) ent.discard();
                it.remove();
            }
        }
    }
}
