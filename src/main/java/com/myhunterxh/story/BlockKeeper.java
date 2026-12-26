package com.myhunterxh.story;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Construcción de quita y pon (la sala de la introducción, la arena del examen): recuerda lo que había y lo devuelve
 * tal cual, <b>con lo que guardaran los cofres</b>. Sin esto, levantar una pared encima de un cofre tiraba su contenido.
 */
public final class BlockKeeper {

    /** Sin avisar a los vecinos y sin soltar objetos: ni se caen antorchas ni corre el agua mientras dura. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** @param put lo que se puso encima */
    private record Kept(BlockPos pos, BlockState state, BlockState put, @Nullable CompoundTag contents) {}

    private final ServerLevel level;
    private final List<Kept> kept = new ArrayList<>();

    public BlockKeeper(ServerLevel level) {
        this.level = level;
    }

    /** Pone un bloque guardando el que había. Lo irrompible (roca madre, portales) no se toca. */
    public void set(BlockPos pos, BlockState state) {
        BlockState old = level.getBlockState(pos);
        if (old == state || !old.isAir() && old.getDestroySpeed(level, pos) < 0) return;
        BlockEntity contents = level.getBlockEntity(pos);
        kept.add(new Kept(pos.immutable(), old, state, contents == null ? null : contents.saveWithFullMetadata(level.registryAccess())));
        place(pos, state);
    }

    /** Vallas, muros y escaleras se unen con lo que tengan al lado, ya con todo puesto. */
    public void settle() {
        for (int i = 0; i < kept.size(); i++) {
            Kept k = kept.get(i);
            BlockState joined = Block.updateFromNeighbourShapes(k.put, level, k.pos);
            if (joined == k.put || joined.isAir() || level.getBlockState(k.pos) != k.put) continue;
            level.setBlock(k.pos, joined, QUIET);
            kept.set(i, new Kept(k.pos, k.state, joined, k.contents));
        }
    }

    /** Lo de ese sitio se queda para siempre como esté. */
    public void forget(BlockPos pos) { kept.removeIf(k -> k.pos.equals(pos)); }

    /** Lo deja todo como estaba. Llamarlo dos veces no hace nada. */
    public void restore() {
        for (int i = kept.size() - 1; i >= 0; i--) {
            Kept k = kept.get(i);
            place(k.pos, k.state);
            if (k.contents == null) continue;
            BlockEntity back = BlockEntity.loadStatic(k.pos, k.state, k.contents, level.registryAccess());
            if (back != null) level.setBlockEntity(back);
        }
        kept.clear();
    }

    /** Quita solo lo que sigue como se puso: lo que alguien haya picado o construido mientras tanto no se toca. */
    public void fade() {
        kept.removeIf(k -> level.getBlockState(k.pos) != k.put);
        restore();
    }

    private void place(BlockPos pos, BlockState state) {
        level.removeBlockEntity(pos); // sin esto, el cofre suelta lo que lleva dentro al desaparecer
        level.setBlock(pos, state, QUIET);
    }
}
