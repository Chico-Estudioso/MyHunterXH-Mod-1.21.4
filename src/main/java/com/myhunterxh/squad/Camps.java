package com.myhunterxh.squad;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.coliseum.ColiseumTravel;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dónde hay campamentos. El mundo va en cuadros: en cada uno puede haber uno, siempre en el mismo sitio para todos, y cada pocos días se
 * mueven. No cargan terreno ni gastan nada hasta que alguien se acerca. Lo único que se guarda es cuáles se han ganado ya.
 */
public final class Camps extends SavedData {

    private static final String FILE = "myhunterxh_campamentos";
    /** Separación con el borde de su cuadro: dos vecinos nunca quedan pegados. */
    private static final int EDGE = 48;
    /** Más allá de esto se olvida el que nadie haya tocado. */
    private static final int FORGET = 480;
    /** Cuántos se montan a la vez cerca de una misma persona. */
    private static final int AT_ONCE = 2;

    private static final Map<Long, Camp> NOW = new LinkedHashMap<>();
    private static long summoned = Long.MIN_VALUE;

    /** Los que ya no están: por cuadro, en qué turno se acabaron. */
    private final Map<Long, Long> done = new HashMap<>();

    static Camps of(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Camps::new, Camps::load), FILE); }

    private static Camps load(CompoundTag tag, HolderLookup.Provider registries) {
        Camps c = new Camps();
        long[] cells = tag.getLongArray("cells"), turns = tag.getLongArray("turns");
        for (int i = 0; i < Math.min(cells.length, turns.length); i++) c.done.put(cells[i], turns[i]);
        return c;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("cells", new ArrayList<>(done.keySet()));
        tag.putLongArray("turns", new ArrayList<>(done.values()));
        return tag;
    }

    // ── En qué cuadros hay ────────────────────────────────────────────────────

    /** Cada pocos días se mueven. */
    private static long turn(ServerLevel level) { return level.getGameTime() / (NenConfig.COMMON.squadDays.get() * 24_000L); }

    /** El tamaño que toca, de los que esa persona ya puede encontrarse. */
    public static SquadKind pick(double luck, int stars) {
        SquadKind k = luck < 0.25 ? SquadKind.COMPANY : luck < 0.6 ? SquadKind.SQUAD : SquadKind.DETAIL;
        while (k.stars > stars) k = SquadKind.values()[k.ordinal() - 1];
        return k;
    }

    /** La clave de un cuadro: nunca negativa. Las negativas son de los que se han puesto a mano. */
    private static long key(int cx, int cz) { return (cx + (1L << 30)) << 31 | cz + (1L << 30); }

    static int stars(INenCapability cap) { return Math.max(0, cap.getHunterRank().ordinal() - HunterRank.HUNTER.ordinal()); }

    /** El campamento de ese cuadro en este turno, o null si no hay ninguno. Siempre contesta lo mismo. */
    static @Nullable Camp make(ServerLevel level, int cx, int cz, long turn, int stars) {
        int size = NenConfig.COMMON.squadCell.get();
        RandomSource random = RandomSource.create(level.getSeed() ^ cx * 341873128712L ^ cz * 132897987541L ^ turn * 6364136223846793L);
        random.nextLong();
        if (random.nextDouble() >= NenConfig.COMMON.squadChance.get()) return null;
        int room = Math.max(1, size - 2 * EDGE);
        BlockPos at = new BlockPos(cx * size + EDGE + random.nextInt(room), level.getSeaLevel(), cz * size + EDGE + random.nextInt(room));
        SquadKind kind = pick(random.nextDouble(), stars);
        Holder<Biome> biome = level.getUncachedNoiseBiome(QuartPos.fromBlock(at.getX()), QuartPos.fromBlock(at.getY()), QuartPos.fromBlock(at.getZ()));
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER) || !level.getWorldBorder().isWithinBounds(at)) return null;
        return new Camp(key(cx, cz), turn, kind, level, at, random, null);
    }

    /** Qué hay en ese cuadro y dónde, en una línea; vacío si nada. Para probar. */
    public static String peek(ServerLevel level, int cx, int cz, long turn, int stars) {
        Camp c = make(level, cx, cz, turn, stars);
        return c == null ? "" : c.kind.id + " " + c.at().toShortString();
    }

    // ── En marcha ─────────────────────────────────────────────────────────────

    /** ¿Puede encontrarse uno? Con la licencia, en la superficie del mundo y sin otra cosa a medias. */
    static boolean canFind(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && NenCapabilityProvider.get(p).isExamCompleted() && !StoryEncounters.isFighting(p)
                && !BossArena.isInFight(p.getUUID()) && !ColiseumTravel.isInside(p);
    }

    /** Nunca más de dos montados cerca de la misma persona. */
    static boolean hasRoom(ServerPlayer p, Camp but) {
        return NOW.values().stream().filter(c -> c != but && c.isHere() && c.farFrom(p) < 256).count() < AT_ONCE;
    }

    static void tick(MinecraftServer server) {
        for (Camp c : List.copyOf(NOW.values())) if (!c.tick()) NOW.remove(c.key, c);
        if (server.getTickCount() % 20 != 7 || !NenConfig.COMMON.squadOn.get()) return;
        ServerLevel level = server.overworld();
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        long turn = turn(level);
        NOW.values().removeIf(c -> !c.isHere() && c.key >= 0 && (c.turn != turn || !c.isTouched() && level.players().stream().allMatch(p -> c.farFrom(p) > FORGET)));
        Camps saved = of(server);
        if (saved.done.values().removeIf(t -> t < turn)) saved.setDirty();
        int size = NenConfig.COMMON.squadCell.get(), reach = Math.max(1, (256 + size - 1) / size);
        for (ServerPlayer p : level.players()) {
            // Bajo tierra no se busca nada: ni se ve el humo ni se llega.
            if (!canFind(p) || !NenCapabilityProvider.get(p).stars().isEnrolled() || level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()) - p.getY() > 16) continue;
            int cx = Math.floorDiv(p.getBlockX(), size), cz = Math.floorDiv(p.getBlockZ(), size), stars = stars(NenCapabilityProvider.get(p));
            for (int x = cx - reach; x <= cx + reach; x++) for (int z = cz - reach; z <= cz + reach; z++) {
                long key = key(x, z);
                if (NOW.containsKey(key) || saved.done.getOrDefault(key, -1L) >= turn) continue;
                Camp c = make(level, x, z, turn, stars);
                if (c == null || c.farFrom(p) > 320) continue;
                NOW.put(key, c);
            }
        }
    }

    /** Se ha ganado: hasta que se muevan, ahí no hay nadie. */
    void finish(Camp c) { skip(c); }

    /** Ahí no se puede, o ya no: no se vuelve a mirar hasta el próximo turno. */
    void skip(Camp c) {
        if (c.key < 0) return;
        done.put(c.key, c.turn);
        setDirty();
    }

    /** Monta uno a unos pasos por delante. Para probar. */
    public static Camp summon(ServerPlayer p, SquadKind kind) { return summon(p, kind, null, null); }

    /** Lo mismo, en ese sitio exacto y mirando hacia ahí. */
    public static Camp summon(ServerPlayer p, SquadKind kind, @Nullable BlockPos exact, @Nullable Rotation facing) {
        Vec3 ahead = p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(kind.reach + 24));
        Camp c = new Camp(summoned++, 0, kind, p.serverLevel(), exact != null ? exact : BlockPos.containing(ahead), p.getRandom(), facing);
        c.placed = exact != null;
        NOW.put(c.key, c);
        return c;
    }

    /** Recoge los que haya cerca. */
    public static void drop(ServerPlayer p) {
        NOW.values().removeIf(c -> {
            if (c.farFrom(p) > 256) return false;
            c.clean();
            return true;
        });
    }

    public static @Nullable Camp near(ServerPlayer p) {
        Camp best = null;
        for (Camp c : NOW.values()) if (c.isHere() && (best == null || c.farFrom(p) < best.farFrom(p))) best = c;
        return best;
    }

    static List<Camp> all() { return List.copyOf(NOW.values()); }

    static void clear() {
        NOW.values().forEach(Camp::clean);
        NOW.clear();
    }
}
