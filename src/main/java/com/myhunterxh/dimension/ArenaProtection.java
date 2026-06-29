package com.myhunterxh.dimension;

import net.minecraft.world.level.Level;

/**
 * Utilidad para proteger las dimensiones-arena (Greed Island y Pórpora): en ellas NADA debe romper
 * bloques —ni jugadores ni Hatsus/Maus ni explosiones— para que los duelos no destrocen el suelo.
 */
public final class ArenaProtection {

    private ArenaProtection() {}

    /** True si en esta dimensión los bloques son indestructibles (arenas de combate). */
    public static boolean protectedDim(Level level) {
        return level.dimension() == GreedIsland.DIM || level.dimension() == Porpora.DIM;
    }
}
