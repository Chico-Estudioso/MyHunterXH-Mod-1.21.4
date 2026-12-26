package com.myhunterxh.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.worldgen.site.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Arrays;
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

    private static DataResult<Site> read(String id) {
        Site site = Site.byId(id);
        return site != null ? DataResult.success(site) : DataResult.error(() -> "No hay ningún edificio que se llame " + id);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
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
        return Optional.of(new GenerationStub(at, builder -> builder.addPiece(new SitePiece(site, at, turn))));
    }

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
