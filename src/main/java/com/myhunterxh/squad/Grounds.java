package com.myhunterxh.squad;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.Landing;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.Tutorial;
import com.myhunterxh.worldgen.SitePiece;
import com.myhunterxh.worldgen.SiteStructure;
import com.myhunterxh.worldgen.site.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Los sitios grandes que tienen a alguien dentro. El edificio lo pone el mundo; aquí se mira cuáles hay cerca de cada persona, se pone a
 * quien los guarda y se recuerda lo que ha pasado en cada uno. A los pocos días llegan otros.
 */
public final class Grounds extends SavedData {

    private static final String FILE = "myhunterxh_lugares";
    /** Trozos de terreno alrededor de alguien en los que se busca el centro de uno. */
    private static final int REACH = 9;

    private static final Map<Long, Ground> NOW = new LinkedHashMap<>();

    private final Map<Long, Memory> memories = new HashMap<>();

    public static Grounds of(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Grounds::new, Grounds::load), FILE); }

    public static Grounds load(CompoundTag tag, HolderLookup.Provider registries) {
        Grounds g = new Grounds();
        for (Tag t : tag.getList("places", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            Memory m = Memory.load(one);
            if (m != null) g.memories.put(one.getLong("at"), m);
        }
        return g;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag all = new ListTag();
        memories.forEach((at, m) -> {
            if (m.isBlank()) return;
            CompoundTag one = m.save();
            one.putLong("at", at);
            all.add(one);
        });
        tag.put("places", all);
        return tag;
    }

    // ── Preguntar ─────────────────────────────────────────────────────────────

    /** El más cercano de los que pueden encontrarse a alguien ahí. */
    static @Nullable ServerPlayer nearest(ServerLevel level, Layout layout) {
        ServerPlayer best = null;
        for (ServerPlayer p : level.players()) if (Camps.canFind(p) && (best == null || layout.farFrom(p) < layout.farFrom(best))) best = p;
        return best;
    }

    public static @Nullable Ground near(ServerPlayer p) {
        Ground best = null;
        for (Ground g : NOW.values()) if (best == null || g.layout().farFrom(p) < best.layout().farFrom(p)) best = g;
        return best;
    }

    static List<Ground> all() { return List.copyOf(NOW.values()); }

    // ── En marcha ─────────────────────────────────────────────────────────────

    static void tick(MinecraftServer server) {
        NOW.values().removeIf(g -> !g.tick());
        if (server.getTickCount() % 40 != 11 || !NenConfig.COMMON.groundOn.get()) return;
        ServerLevel level = server.overworld();
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        for (ServerPlayer p : level.players()) {
            if (!Camps.canFind(p) || !NenCapabilityProvider.get(p).stars().isEnrolled()) continue;
            for (int x = -REACH; x <= REACH; x++) for (int z = -REACH; z <= REACH; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(p.chunkPosition().x + x, p.chunkPosition().z + z);
                if (chunk == null) continue;
                for (Map.Entry<Structure, StructureStart> e : chunk.getAllStarts().entrySet()) {
                    if (!(e.getKey() instanceof SiteStructure s) || !s.site().isManned() || !e.getValue().isValid()) continue;
                    Layout layout = layout(e.getValue());
                    if (layout != null && !NOW.containsKey(layout.center().asLong()) && layout.farFrom(p) <= NenConfig.COMMON.groundSee.get()) open(level, layout, null, p);
                }
            }
        }
    }

    /** Cómo ha quedado uno de estos sitios, o null si no lo es. */
    public static @Nullable Layout layout(StructureStart start) {
        List<SitePiece> pieces = start.getPieces().stream().filter(SitePiece.class::isInstance).map(SitePiece.class::cast).filter(x -> x.site() != Site.BRIDGE_BANK).toList();
        Place place = pieces.isEmpty() ? null : Place.of(pieces.getFirst().site());
        return place == null ? null : Layout.of(place, pieces);
    }

    /** Pone a quien lo guarda. {@code holder}: quién manda, o null para el que toque; con él se empieza de nuevo. */
    public static Ground open(ServerLevel level, Layout layout, @Nullable Faction holder, ServerPlayer near) {
        Grounds saved = of(level.getServer());
        long key = layout.center().asLong(), turn = Camps.turn(level);
        Ground had = NOW.remove(key);
        if (had != null) had.clean();
        Memory m = saved.memories.get(key);
        if (m == null || m.turn != turn || holder != null) {
            RandomSource random = RandomSource.create(level.getSeed() ^ key * 6364136223846793L ^ turn * 341873128712L);
            random.nextLong();
            m = new Memory(turn, holder != null ? holder : layout.place().holder(random));
            // El escondido que se encontró la otra vez vuelve a esconderse, si no han dejado nada dentro.
            if (layout.veiled() != null && level.getBlockEntity(layout.veiled()) instanceof ChestBlockEntity box) {
                if (box.isEmpty()) level.removeBlock(layout.veiled(), false);
                else m.shown = true;
            }
            saved.memories.put(key, m);
            saved.setDirty();
        }
        Ground g = layout.place() == Place.FOREST ? new Herd(level, layout, m, saved::setDirty)
                : new Garrison(level, layout, m, Happenings.tier(NenCapabilityProvider.get(near)), saved::setDirty);
        NOW.put(key, g);
        if (!m.won) Tutorial.once(near, "ground", "tutorial.myhunterxh.ground");
        return g;
    }

    /** Lo lleva delante del más cercano, con quien se diga dentro. False si no hay ninguno. Para probar. */
    public static boolean visit(ServerPlayer p, Place place, @Nullable Faction holder) {
        ServerLevel level = p.server.overworld();
        var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, MyHunterXH.id(place.site.id)));
        var near = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), p.level() == level ? p.blockPosition() : level.getSharedSpawnPos(), 100, false);
        if (near == null) return false;
        BlockPos at = near.getFirst();
        StructureStart start = level.getChunk(at.getX() >> 4, at.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure.value());
        Layout layout = start == null ? null : layout(start);
        if (layout == null) return false;
        BlockPos gate = layout.gate();
        level.getChunk(gate);
        BlockPos to = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gate);
        Vec3 look = Vec3.atCenterOf(layout.center()).subtract(Vec3.atCenterOf(to));
        Landing.to(p, level, Vec3.atBottomCenterOf(to), (float) Math.toDegrees(Math.atan2(-look.x, look.z)), 0);
        open(level, layout, holder, p);
        return true;
    }

    /** Se quita y se olvida. Para probar. */
    public static void drop(ServerLevel level, Layout layout) {
        Ground g = NOW.remove(layout.center().asLong());
        if (g != null) g.clean();
        of(level.getServer()).memories.remove(layout.center().asLong());
    }

    static void clear() {
        NOW.values().forEach(Ground::clean);
        NOW.clear();
    }
}
