package com.myhunterxh.fusion;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Un círculo sin sonido: dentro no se lanza Nen. Tampoco quien lo ha hecho. */
public record Hush(ServerLevel level, Vec3 at, double radius) {

    private static final List<Hush> ALL = new ArrayList<>();

    public static void add(Hush h) { ALL.add(h); }
    public static void remove(Hush h) { ALL.remove(h); }
    static void clear() { ALL.clear(); }

    /** ¿Está dentro de alguno? */
    public static boolean covers(Entity e) {
        for (Hush h : ALL) if (h.level == e.level() && e.position().distanceTo(h.at) <= h.radius) return true;
        return false;
    }
}
