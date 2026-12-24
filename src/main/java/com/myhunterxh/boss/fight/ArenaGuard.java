package com.myhunterxh.boss.fight;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/**
 * Hace indestructibles los bloques de una arena, para que nada acabe en el vacío. Lo pregunta {@code mixin/ArenaBlocksMixin}
 * cada vez que algo va a cambiar un bloque, así que da igual de dónde venga: un pico, una explosión, el fuego, un Hatsu o
 * un Mau. Lo que un jugador ponga en el aire (un muro, un puente) sí se puede quitar.
 */
public final class ArenaGuard {

    private ArenaGuard() {}

    private static final Map<ResourceKey<Level>, LongOpenHashSet> BLOCKS = new HashMap<>();
    private static boolean building;

    /** Construye con el candado quitado; al acabar, lo que haya en esos sitios queda protegido. */
    static void build(ServerLevel level, BlockPos from, BlockPos to, Runnable work) {
        LongOpenHashSet kept = BLOCKS.computeIfAbsent(level.dimension(), k -> new LongOpenHashSet());
        building = true;
        try {
            work.run();
        } finally {
            building = false;
        }
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if (level.getBlockState(pos).isAir()) kept.remove(pos.asLong());
            else kept.add(pos.asLong());
        }
    }

    /** ¿Es un bloque de una arena? */
    public static boolean isArena(Level level, BlockPos pos) {
        LongOpenHashSet kept = BLOCKS.get(level.dimension());
        return kept != null && kept.contains(pos.asLong());
    }

    /** ¿Hay que negarse a poner {@code next} ahí? */
    public static boolean refuses(Level level, BlockPos pos, BlockState next) {
        if (building || BLOCKS.isEmpty() || level.isClientSide()) return false;
        if (isArena(level, pos)) return true;
        // Ni fuego ni líquidos pegados a la arena: arderían para siempre sobre algo que no se consume.
        return (next.getBlock() instanceof BaseFireBlock || !next.getFluidState().isEmpty()) && isArena(level, pos.below());
    }

    /** Al cerrar el mundo. */
    public static void clear() {
        BLOCKS.clear();
    }
}
