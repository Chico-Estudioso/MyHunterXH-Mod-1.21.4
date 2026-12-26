package com.myhunterxh.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.worldgen.site.BridgePlan;
import com.myhunterxh.worldgen.site.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Cualquiera de los edificios del mundo ({@link Site}); cuál, lo dice su JSON. Antes de levantarlo busca, sin salirse de su
 * trozo de terreno y los de al lado, el sitio más llano y seco: si no hay ninguno que valga, ahí no sale.
 */
public class SiteStructure extends Structure {

    public static final MapCodec<SiteStructure> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            settingsCodec(inst),
            Codec.STRING.comapFlatMap(SiteStructure::read, s -> s.id).fieldOf("site").forGetter(s -> s.site)
    ).apply(inst, SiteStructure::new));

    /** Dónde se prueba, desde el centro del trozo. */
    private static final int[][] TRIES = {{0, 0}, {10, 0}, {-10, 0}, {0, 10}, {0, -10}, {10, 10}, {-10, -10}, {10, -10}, {-10, 10}};
    /** Lo enterrado queda a esta profundidad. */
    private static final int BURIED = 14;

    private final Site site;

    public SiteStructure(StructureSettings settings, Site site) {
        super(settings);
        this.site = site;
    }

    public Site site() { return site; }

    private static DataResult<Site> read(String id) {
        Site site = Site.byId(id);
        return site != null && !site.isPart() ? DataResult.success(site) : DataResult.error(() -> "No hay ningún edificio que se llame " + id);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (site == Site.BRIDGE) return bridge(context);
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
        BlockPos best = null;
        int bestSlope = Integer.MAX_VALUE;
        for (int[] at : TRIES) {
            int px = x + at[0], pz = z + at[1], ground = ground(context, px, pz);
            if (!allowed(context, px, ground, pz)) continue;
            if (site.buried) return stub(context, new BlockPos(px, Math.max(context.heightAccessor().getMinBuildHeight() + 12, ground - BURIED), pz));
            int[] around = new int[5];
            int wet = 0, sea = context.chunkGenerator().getSeaLevel(), r = site.reach * 3 / 4;
            if (ground < sea) continue;
            around[0] = ground;
            for (int i = 1; i < around.length; i++) {
                around[i] = ground(context, px + (i < 3 ? r : -r), pz + (i % 2 == 0 ? r : -r));
                if (around[i] < sea) wet++;
            }
            if (wet > site.shore) continue;
            Arrays.sort(around);
            int slope = around[4] - Math.max(sea - 2, around[0]);
            if (slope > site.slope || slope >= bestSlope) continue;
            bestSlope = slope;
            best = new BlockPos(px, Math.max(sea, around[2]) - 1, pz);
            if (slope <= site.slope / 3) break;
        }
        return best == null ? Optional.empty() : stub(context, best);
    }

    private Optional<GenerationStub> stub(GenerationContext context, BlockPos at) {
        Rotation turn = Rotation.getRandom(context.random());
        return Optional.of(new GenerationStub(at, builder -> {
            builder.addPiece(new SitePiece(site, at, turn));
            if (site == Site.BEAST_FOREST) forest(context, at).forEach(builder::addPiece);
        }));
    }

    // ── El bosque ─────────────────────────────────────────────────────────────

    private static final Site[] WOOD = {Site.GREAT_TREE, Site.HOLLOW_TREE, Site.GREAT_TREE, Site.FALLEN_TREE, Site.OLD_BONES};
    /** Hasta dónde llega desde la madriguera, y lo que se separan unos de otros. */
    private static final int WOOD_FAR = 62, WOOD_APART = 24;

    /** Lo de alrededor de la madriguera: cada árbol en su suelo, a la altura que tenga. */
    private List<SitePiece> forest(GenerationContext context, BlockPos den) {
        List<SitePiece> out = new ArrayList<>();
        List<BlockPos> taken = new ArrayList<>(List.of(den));
        int sea = context.chunkGenerator().getSeaLevel();
        for (int i = 0; i < 40 && out.size() < 11; i++) {
            double angle = context.random().nextDouble() * Math.PI * 2, far = 30 + context.random().nextDouble() * (WOOD_FAR - 30);
            BlockPos at = den.offset((int) Math.round(Math.cos(angle) * far), 0, (int) Math.round(Math.sin(angle) * far));
            if (taken.stream().anyMatch(o -> Math.hypot(o.getX() - at.getX(), o.getZ() - at.getZ()) < WOOD_APART)) continue;
            int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
            for (int[] d : new int[][] {{0, 0}, {5, 0}, {-5, 0}, {0, 5}, {0, -5}}) {
                int y = ground(context, at.getX() + d[0], at.getZ() + d[1]);
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
            if (low < sea || high - low > 5) continue;
            taken.add(at);
            out.add(new SitePiece(WOOD[out.size() % WOOD.length], at.atY((low + high) / 2 - 1), Rotation.getRandom(context.random())));
        }
        return out;
    }

    // ── El puente ─────────────────────────────────────────────────────────────

    /** Un río que se puede cruzar: por dónde pasa el eje, medio cauce y a qué altura están las orillas. */
    private record Span(BlockPos center, int half, int water) {}

    /** Busca agua cerca, y de ella un sitio con el ancho justo y las dos orillas a la misma altura. Si no lo hay, no sale. */
    private Optional<GenerationStub> bridge(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ(), sea = context.chunkGenerator().getSeaLevel();
        List<BlockPos> wet = new ArrayList<>();
        for (int dx = -48; dx <= 48; dx += 12) for (int dz = -48; dz <= 48; dz += 12) if (allowed(context, x + dx, sea - 1, z + dz)) wet.add(new BlockPos(x + dx, sea - 1, z + dz));
        for (int i = 0; i < 5 && !wet.isEmpty(); i++) {
            BlockPos at = wet.remove(context.random().nextInt(wet.size()));
            if (ground(context, at.getX(), at.getZ()) >= sea - 1) continue;
            Span along = span(context, at, 0, 1, sea), across = span(context, at, 1, 0, sea);
            Span best = along == null || across != null && across.half < along.half ? across : along; // por donde sea más corto
            if (best == null) continue;
            boolean turned = best == across;
            Rotation turn = context.random().nextBoolean() ? turned ? Rotation.CLOCKWISE_90 : Rotation.NONE : turned ? Rotation.COUNTERCLOCKWISE_90 : Rotation.CLOCKWISE_180;
            return Optional.of(new GenerationStub(at, builder -> {
                SitePiece bridge = new SitePiece(Site.BRIDGE, best.center, turn, best.half, best.water);
                builder.addPiece(bridge);
                for (int s = -1; s <= 1; s += 2) builder.addPiece(new SitePiece(Site.BRIDGE_BANK, bridge.at(0, 0, s * (best.half + BridgePlan.BANK / 2)), Rotation.NONE));
            }));
        }
        return Optional.empty();
    }

    /** Mide el agua hacia los dos lados y mira las orillas. */
    private static @Nullable Span span(GenerationContext context, BlockPos at, int dx, int dz, int sea) {
        int back = shore(context, at, -dx, -dz, sea), ahead = back < 0 ? -1 : shore(context, at, dx, dz, sea);
        if (ahead < 0 || back + ahead > BridgePlan.WIDEST - 2) return null;
        int half = Math.max(BridgePlan.NARROWEST / 2, (back + ahead + 1) / 2 + 1), mid = (ahead - back) / 2;
        BlockPos center = at.offset(dx * mid, 0, dz * mid);
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, sum = 0;
        for (int far : new int[] {-half - 13, -half - 5, half + 5, half + 13}) {
            int y = ground(context, center.getX() + dx * far, center.getZ() + dz * far) - 1;
            low = Math.min(low, y);
            high = Math.max(high, y);
            sum += y;
        }
        if (low < sea - 1 || high - low > 7) return null;
        int y = Math.max(sea - 1 + BridgePlan.LOWEST, Math.round(sum / 4.0F));
        return y - sea + 1 > BridgePlan.HIGHEST ? null : new Span(center.atY(y), half, y - sea + 1);
    }

    /** A cuántos bloques está la orilla hacia ese lado, o −1 si queda demasiado lejos. */
    private static int shore(GenerationContext context, BlockPos at, int dx, int dz, int sea) {
        for (int far = 4; far <= BridgePlan.WIDEST - 4; far += 4) if (ground(context, at.getX() + dx * far, at.getZ() + dz * far) >= sea) {
            for (int less = far - 3; less < far; less++) if (ground(context, at.getX() + dx * less, at.getZ() + dz * less) >= sea) return less;
            return far;
        }
        return -1;
    }

    // ── El terreno ────────────────────────────────────────────────────────────

    /** El primer sitio libre encima del suelo, sin contar el agua. */
    private static int ground(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    private boolean allowed(GenerationContext context, int x, int y, int z) {
        if (site.id.startsWith("porpora") && !IslandShape.isWild(x, z)) return false;
        return context.validBiome().test(context.biomeSource().getNoiseBiome(
                QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), context.randomState().sampler()));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.SITE.get();
    }
}
