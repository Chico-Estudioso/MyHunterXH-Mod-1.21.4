package com.myhunterxh.prestige;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.dimension.ArenaProtection;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Las vetas de los minerales. No las pone el generador del mundo, sino esto, alrededor de quien ya los reconoce: así salen también
 * en mundos que ya existían. Cada trozo se siembra una sola vez por mineral, y siempre igual para la misma semilla.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class MineralVeins {

    /** Trozos alrededor del jugador que se siembran: más de lo que alcanza a ver con Gyo. */
    private static final int AROUND = 3;
    /** Sitios que se prueban en cada trozo antes de darlo por vacío. */
    private static final int TRIES = 24;
    private static final int SMALLEST = 3, BIGGEST = 5;
    /** Hasta dónde llega la Alborita desde el Palacio, y desde dónde hay Vacuita: las islas de fuera del End. */
    private static final int PALACE_REACH = 160, OUTER_END = 1000;

    private MineralVeins() {}

    @SubscribeEvent
    public static void onTick(final PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        if (cap == null || !cap.innate().isReborn()) return;
        for (Mineral m : Mineral.values()) {
            if (!m.isKnownWith(cap.innate().rebirths()) || !livesIn(m, p.level().dimension())) continue;
            ChunkPos at = p.chunkPosition();
            for (int dx = -AROUND; dx <= AROUND; dx++) for (int dz = -AROUND; dz <= AROUND; dz++) {
                LevelChunk chunk = p.serverLevel().getChunkSource().getChunkNow(at.x + dx, at.z + dz);
                if (chunk != null) seed(p.serverLevel(), chunk, m, NenConfig.COMMON.veinChance.get());
            }
        }
    }

    public static boolean livesIn(Mineral m, ResourceKey<Level> dimension) {
        return dimension == switch (m) {
            case ECOLITA -> Level.OVERWORLD;
            case BRASALMA -> Level.NETHER;
            case PURPURITA, ALBORITA -> Porpora.DIM;
            case VACUITA -> Level.END;
        };
    }

    /** Siembra ese trozo si no lo estaba. Devuelve dónde ha quedado la veta; vacío si no ha tocado ninguna. */
    public static List<BlockPos> seed(ServerLevel level, LevelChunk chunk, Mineral m, double chance) {
        int done = chunk.getData(ModCapabilities.SEEDED), bit = 1 << m.ordinal();
        if ((done & bit) != 0) return List.of();
        chunk.setData(ModCapabilities.SEEDED, done | bit);
        ChunkPos at = chunk.getPos();
        RandomSource random = RandomSource.create(level.getSeed() ^ at.x * 341873128712L ^ at.z * 132897987541L ^ m.ordinal() * 9176L);
        if (random.nextDouble() >= chance) return List.of();
        for (int i = 0; i < TRIES; i++) {
            BlockPos start = pick(level, at, m, random);
            if (start != null && hidden(level, start, m)) return grow(level, at, start, m, random);
        }
        return List.of();
    }

    private static BlockPos pick(ServerLevel level, ChunkPos at, Mineral m, RandomSource random) {
        // Nunca en el borde del trozo: el de al lado puede no estar cargado.
        int x = at.getMinBlockX() + 2 + random.nextInt(12), z = at.getMinBlockZ() + 2 + random.nextInt(12);
        int low, high;
        switch (m) {
            case ECOLITA -> { low = level.getMinBuildHeight() + 6; high = -20; }
            case BRASALMA -> { low = 8; high = 116; }
            case VACUITA -> {
                if ((double) x * x + (double) z * z < (double) OUTER_END * OUTER_END) return null;
                low = 16;
                high = 70;
            }
            case PURPURITA -> {
                IslandZone zone = IslandShape.isNear(x, z) ? IslandShape.zoneAt(x, z) : null; // en el Continente no hay
                if (zone != IslandZone.SIERRA && zone != IslandZone.ALTIPLANO) return null;
                low = 20;
                high = 110;
            }
            default -> {
                IslandSite palace = IslandSite.PALACIO;
                if (Math.hypot(x - palace.x, z - palace.z) > PALACE_REACH) return null;
                low = 12;
                high = ArenaProtection.MOUNTAIN_CORE - 2;
            }
        }
        return high <= low ? null : new BlockPos(x, low + random.nextInt(high - low), z);
    }

    /** Rodeado de su piedra por los seis lados: ni asoma en una cueva ni rompe nada construido. */
    private static boolean hidden(ServerLevel level, BlockPos pos, Mineral m) {
        if (!level.getBlockState(pos).is(m.base())) return false;
        for (Direction d : Direction.values()) {
            var side = level.getBlockState(pos.relative(d));
            if (!side.is(m.base()) && !side.is(m.ore())) return false;
        }
        return true;
    }

    private static List<BlockPos> grow(ServerLevel level, ChunkPos at, BlockPos start, Mineral m, RandomSource random) {
        List<BlockPos> vein = new ArrayList<>();
        int size = SMALLEST + random.nextInt(BIGGEST - SMALLEST + 1);
        BlockPos next = start;
        for (int i = 0; i < size * 4 && vein.size() < size; i++) {
            int x = next.getX() - at.getMinBlockX(), z = next.getZ() - at.getMinBlockZ();
            if (x > 0 && x < 15 && z > 0 && z < 15 && !vein.contains(next) && hidden(level, next, m)) {
                level.setBlock(next, m.ore().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                vein.add(next);
            }
            next = vein.get(random.nextInt(vein.size())).relative(Direction.getRandom(random));
        }
        return vein;
    }
}
