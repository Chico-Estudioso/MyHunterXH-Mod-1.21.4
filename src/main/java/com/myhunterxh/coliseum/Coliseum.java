package com.myhunterxh.coliseum;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.company.Clans;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Comparator;

/**
 * El Coliseo del Cielo. Hay uno en cada mundo, siempre en el mismo sitio para esa semilla: un llano a unos mil doscientos bloques del
 * punto de aparición. Lo levanta el propio mod en vez del generador, así que también sale en los mundos que ya estaban empezados. Se
 * busca y se construye la primera vez que hay alguien con Nen conectado, poco a poco, y desde entonces no se le puede quitar un bloque.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class Coliseum extends SavedData {

    private static final String FILE = "myhunterxh_coliseo";
    private static final TicketType<ChunkPos> TICKET = TicketType.create("myhunterxh_coliseo", Comparator.comparingLong(ChunkPos::toLong));
    private static final int CELLS_PER_TICK = 6000, SLOPE = 8;
    /** Cuánto puede llevar alguien viviendo en un sitio para que aún se considere libre: cinco minutos. */
    private static final long LIVED_IN = 6000;

    /** El que ya está en pie, para no preguntar al guardado cada vez que cambia un bloque. */
    @Nullable private static volatile BlockPos standing;

    /** El centro del suelo del vestíbulo, o null si aún no se ha elegido. */
    @Nullable private BlockPos site;
    private boolean built;
    /** Por qué candidato va la búsqueda. */
    private int tried;
    /** Por qué bloque va la obra, y si hay que buscar aunque no haya nadie. No se guardan: una obra a medias empieza otra vez. */
    private int step;
    private boolean wanted;

    public static Coliseum of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Coliseum::new, Coliseum::load), FILE);
    }

    private static Coliseum load(CompoundTag tag, HolderLookup.Provider registries) {
        Coliseum c = new Coliseum();
        c.tried = tag.getInt("tried");
        c.built = tag.getBoolean("built");
        if (tag.contains("site")) c.site = BlockPos.of(tag.getLong("site"));
        return c;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("tried", tried);
        tag.putBoolean("built", built);
        if (site != null) tag.putLong("site", site.asLong());
        return tag;
    }

    /** Dónde está, o null si todavía no está en pie. */
    @Nullable public BlockPos site() { return built ? site : null; }

    /** Un punto del plano, en el mundo. */
    static Vec3 at(BlockPos site, Vec3 of) { return new Vec3(site.getX() + of.x, site.getY() + of.y, site.getZ() + of.z); }

    // ── Lo que no se toca ─────────────────────────────────────────────────────

    /** ¿Es parte del Coliseo? */
    public static boolean holds(Level level, double x, double y, double z) {
        BlockPos s = standing;
        return s != null && level.dimension() == Level.OVERWORLD
                && ColiseumPlan.covers((int) Math.floor(x) - s.getX(), (int) Math.floor(y) - s.getY(), (int) Math.floor(z) - s.getZ());
    }

    /** ¿Queda demasiado cerca del Coliseo como para fundar ahí un clan? */
    public static boolean crowds(Level level, BlockPos at, int reach) {
        BlockPos s = standing;
        if (s == null || level.dimension() != Level.OVERWORLD) return false;
        double dx = at.getX() - s.getX(), dz = at.getZ() - s.getZ(), min = reach + ColiseumPlan.APRON + SLOPE;
        return dx * dx + dz * dz < min * min;
    }

    // ── Buscarle sitio ────────────────────────────────────────────────────────

    /** Que se busque y se levante ya, sin esperar a nadie. */
    public void want() { wanted = true; }

    @SubscribeEvent
    public static void onTick(final ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        Coliseum c = of(server);
        if (c.built) {
            standing = c.site;
            return;
        }
        if (!c.wanted && server.getTickCount() % 20 == 0) c.wanted = server.getPlayerList().getPlayers().stream().anyMatch(Coliseum::cares);
        if (c.wanted) c.advance(server.overworld());
    }

    private static boolean cares(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        return cap.stars().isEnrolled() && cap.isNenUnlocked();
    }

    @SubscribeEvent
    public static void onStop(final ServerStoppedEvent event) { standing = null; }

    private void advance(ServerLevel level) {
        if (site == null) {
            site = candidate(level, tried);
            if (site == null) tried++;
            setDirty();
            return;
        }
        ChunkPos middle = new ChunkPos(site);
        level.getChunkSource().addRegionTicket(TICKET, middle, 4, middle);
        if (!isLoaded(level)) return;
        if (step == 0 && tried < 400 && isTaken(level)) {
            release(level);
            site = null;
            tried++;
            setDirty();
            return;
        }
        if (step == 0) smooth(level);
        int end = ColiseumPlan.cells();
        for (int n = 0; n < CELLS_PER_TICK && step < end; n++, step++) place(level, ColiseumPlan.offset(step));
        if (step < end) return;
        built = true;
        standing = site;
        setDirty();
        release(level);
        MyHunterXH.LOGGER.info("El Coliseo del Cielo está en pie en {} {} {}", site.getX(), site.getY(), site.getZ());
    }

    private void release(ServerLevel level) {
        ChunkPos middle = new ChunkPos(site);
        level.getChunkSource().removeRegionTicket(TICKET, middle, 4, middle);
    }

    /**
     * El candidato número {@code i}, o null si no vale. Se decide con el relieve que dice el generador, sin generar nada: los primeros
     * tienen que ser casi llanos y cada vez se pide menos, para que en un mundo de montañas o de islas también acabe habiendo uno.
     */
    @Nullable
    private static BlockPos candidate(ServerLevel level, int i) {
        BlockPos spawn = level.getSharedSpawnPos();
        double turn = Math.floorMod(level.getSeed(), 360) * Math.PI / 180 + i * 2.39996;
        double far = Math.min(NenConfig.COMMON.arenaDistance.get() + i % 5 * 40 + i / 24 * 120, level.getWorldBorder().getSize() / 2 - 64);
        int x = spawn.getX() + (int) Math.round(Math.cos(turn) * far), z = spawn.getZ() + (int) Math.round(Math.sin(turn) * far);
        if (i < 400 && !level.getWorldBorder().isWithinBounds(new BlockPos(x, 0, z))) return null;
        if (i < 400 && Clans.of(level.getServer()).isNear(new BlockPos(x, 0, z), 200)) return null;
        int[] heights = new int[17];
        // Al generador, y no al mundo: el mundo de la 1.21.1 dice siempre 63, y en uno plano la torre quedaba en lo alto de un cerro.
        int sea = level.getChunkSource().getGenerator().getSeaLevel(), max = i < 60 ? 3 : i < 160 ? 7 : 16;
        for (int k = 0; k < heights.length; k++) {
            double a = Math.PI / 4 * k, r = k == 16 ? 0 : k < 8 ? 13 : 26;
            int px = x + (int) (Math.cos(a) * r), pz = z + (int) (Math.sin(a) * r);
            heights[k] = height(level, px, pz, Heightmap.Types.WORLD_SURFACE_WG);
            if (i < 400 && heights[k] != height(level, px, pz, Heightmap.Types.OCEAN_FLOOR_WG)) return null; // hay agua
        }
        Arrays.sort(heights);
        if (i < 400 && (heights[16] - heights[0] > max || heights[0] < sea - 1 || heights[16] > sea + 80)) return null;
        return new BlockPos(x, Math.max(sea - 1, heights[8] - 1), z);
    }

    private static int height(ServerLevel level, int x, int z, Heightmap.Types type) {
        return level.getChunkSource().getGenerator().getBaseHeight(x, z, type, level, level.getChunkSource().randomState());
    }

    private boolean isLoaded(ServerLevel level) {
        int r = ColiseumPlan.APRON + SLOPE + 1;
        for (int cx = site.getX() - r >> 4; cx <= site.getX() + r >> 4; cx++) {
            for (int cz = site.getZ() - r >> 4; cz <= site.getZ() + r >> 4; cz++) if (level.getChunkSource().getChunkNow(cx, cz) == null) return false;
        }
        return true;
    }

    /** ¿Vive alguien ahí, o hay ya algo construido a la vista? */
    private boolean isTaken(ServerLevel level) {
        int r = ColiseumPlan.APRON + SLOPE + 1;
        for (int cx = site.getX() - r >> 4; cx <= site.getX() + r >> 4; cx++) {
            for (int cz = site.getZ() - r >> 4; cz <= site.getZ() + r >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null || chunk.getInhabitedTime() > LIVED_IN) return true;
                for (StructureStart start : level.structureManager().startsForStructure(chunk.getPos(), any -> true)) {
                    if (start.isValid() && start.getBoundingBox().maxY() > site.getY() - ColiseumPlan.DEPTH) return true;
                }
            }
        }
        return false;
    }

    // ── Levantarlo ────────────────────────────────────────────────────────────

    /** Alisa el terreno de alrededor, para que la explanada no quede en lo alto de un escalón ni metida en un hoyo. */
    private void smooth(ServerLevel level) {
        int far = ColiseumPlan.APRON + SLOPE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -far; x <= far; x++) {
            for (int z = -far; z <= far; z++) {
                double d = Math.sqrt(x * x + z * z) - ColiseumPlan.APRON;
                if (d <= 0.4 || d > SLOPE) continue;
                int px = site.getX() + x, pz = site.getZ() + z, room = (int) Math.ceil(d), top = site.getY() + SLOPE * 3;
                // De arriba abajo hasta el primer bloque de suelo de verdad.
                int ground = top;
                while (ground > site.getY() - SLOPE * 3 && !isGround(level.getBlockState(pos.set(px, ground, pz)))) ground--;
                int want = Math.max(site.getY() - room, Math.min(site.getY() + room, ground));
                if (want == ground) continue;
                BlockState skin = level.getBlockState(pos.set(px, ground, pz));
                for (int y = ground + 1; y < want; y++) level.setBlock(pos.set(px, y, pz), Blocks.DIRT.defaultBlockState(), ColiseumPlan.FLAGS);
                for (int y = want + 1; ground > want && y <= top; y++) level.setBlock(pos.set(px, y, pz), Blocks.AIR.defaultBlockState(), ColiseumPlan.FLAGS);
                level.setBlock(pos.set(px, want, pz), skin.isAir() || !skin.getFluidState().isEmpty() ? Blocks.GRASS_BLOCK.defaultBlockState() : skin, ColiseumPlan.FLAGS);
            }
        }
    }

    private static boolean isGround(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty() && !state.canBeReplaced() && !state.is(net.minecraft.tags.BlockTags.LEAVES)
                && !state.is(net.minecraft.tags.BlockTags.LOGS) && !state.is(net.minecraft.tags.BlockTags.FLOWERS);
    }

    private void place(ServerLevel level, BlockPos off) {
        BlockState want = ColiseumPlan.at(off.getX(), off.getY(), off.getZ());
        if (want == null) return;
        BlockPos pos = site.offset(off);
        if (level.isOutsideBuildHeight(pos)) return; // en un mundo plano los cimientos no caben
        BlockState now = level.getBlockState(pos);
        if (now == want || off.getY() < 0 && isGround(now)) return;
        level.setBlock(pos, want, ColiseumPlan.FLAGS);
    }
}
