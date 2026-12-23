package com.myhunterxh.dimension;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.SitePlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * <b>Pórpora</b>, el mundo del arco 3: una isla fija ({@code dimension/island}) a la que se entra por el santuario y de
 * la que se vuelve al punto de partida. Las arenas de los jefes a máximo poder flotan lejos de ella, cerca del origen.
 */
public final class Porpora {

    private Porpora() {}

    /** Clave de la dimensión definida por datapack ({@code data/myhunterxh/dimension/porpora.json}). */
    public static final ResourceKey<Level> DIM =
            ResourceKey.create(Registries.DIMENSION, MyHunterXH.id("porpora"));

    /** Dónde estaba el jugador al entrar. Va en su NBT: aguanta reinicios y muertes. */
    private static final String RETURN_TAG = "PorporaReturn";

    /** Arenas de combate a máximo poder: flotan alto en el cielo de la Pórpora (abiertas, iluminadas). */
    private static final int ARENA_FLOOR_Y = 200;
    private static final int ARENA_HALF = 10;
    private static final int ARENA_WALL_HEIGHT = 9;
    private static final int ARENA_SPACING = 512;
    private static int nextArenaSlot = 0;

    public static boolean isInside(ServerPlayer player) {
        return player.level().dimension() == DIM;
    }

    /** Lleva al jugador al santuario de la isla. Devuelve false si la dimensión no existe. */
    public static boolean enter(ServerPlayer player) {
        ServerLevel dim = player.server.getLevel(DIM);
        if (dim == null) {
            player.displayClientMessage(Component.translatable("porpora.myhunterxh.no_dim"), false);
            return false;
        }
        if (!isInside(player)) saveReturn(player);
        travel(player, IslandSite.SANTUARIO);
        return true;
    }

    /** Lleva al jugador a un lugar de la isla. */
    public static void travel(ServerPlayer player, IslandSite site) {
        ServerLevel dim = player.server.getLevel(DIM);
        if (dim == null) return;
        Vec3 pos = arrival(site);
        player.teleportTo(dim, pos.x, pos.y, pos.z, Set.<Relative>of(), 180.0F, 0.0F, true);
        player.resetFallDistance();
    }

    /** Punto despejado donde se aparece en un lugar. */
    public static Vec3 arrival(IslandSite site) {
        int[] offset = SitePlan.arrival(site);
        return new Vec3(site.x + offset[0] + 0.5, site.floor, site.z + offset[1] + 0.5);
    }

    private static void saveReturn(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dim", player.level().dimension().location().toString());
        tag.putDouble("x", player.getX());
        tag.putDouble("y", player.getY());
        tag.putDouble("z", player.getZ());
        tag.putFloat("yaw", player.getYRot());
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.put(RETURN_TAG, tag);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    /** Devuelve al jugador a donde estaba al entrar (o al spawn del overworld si no hay registro). */
    public static void leave(ServerPlayer player) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag tag = kept.getCompound(RETURN_TAG);
        kept.remove(RETURN_TAG);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("dim"));
        ServerLevel dest = tag.isEmpty() || id == null ? null
                : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (dest != null && dest.dimension() != DIM) {
            player.teleportTo(dest, tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"),
                    Set.<Relative>of(), tag.getFloat("yaw"), 0.0F, true);
            return;
        }
        ServerLevel overworld = player.server.overworld();
        BlockPos sp = overworld.getSharedSpawnPos();
        player.teleportTo(overworld, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5,
                Set.<Relative>of(), 0.0F, 0.0F, true);
    }

    /** Reserva y construye una arena de combate (en su ranura, lejos del hub) y devuelve su centro. */
    public static BlockPos allocateArena(ServerLevel dim) {
        BlockPos center = new BlockPos(1000 + nextArenaSlot * ARENA_SPACING, ARENA_FLOOR_Y, 0);
        nextArenaSlot++;
        buildArena(dim, center);
        return center;
    }

    /** Arena cerrada de purpur con muros irrompibles de barrera. */
    private static void buildArena(ServerLevel level, BlockPos center) {
        BlockState floor = Blocks.PURPUR_BLOCK.defaultBlockState();
        BlockState edge = Blocks.PURPUR_PILLAR.defaultBlockState();
        BlockState wall = Blocks.BARRIER.defaultBlockState();
        int cx = center.getX(), cy = center.getY(), cz = center.getZ();

        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -ARENA_HALF; dx <= ARENA_HALF; dx++) {
            for (int dz = -ARENA_HALF; dz <= ARENA_HALF; dz++) {
                boolean border = Math.abs(dx) == ARENA_HALF || Math.abs(dz) == ARENA_HALF;
                m.set(cx + dx, cy, cz + dz);
                level.setBlock(m, border ? edge : floor, 2);
                if (border) {
                    for (int dy = 1; dy <= ARENA_WALL_HEIGHT; dy++) {
                        m.set(cx + dx, cy + dy, cz + dz);
                        level.setBlock(m, wall, 2);
                    }
                }
            }
        }
    }
}
