package com.myhunterxh.worldgen.continent;

import com.myhunterxh.dimension.Nameless;
import com.myhunterxh.dimension.continent.Brush;
import com.myhunterxh.dimension.continent.ContinentPaint;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.Terrain;
import com.myhunterxh.dimension.nameless.NamelessPaint;
import com.myhunterxh.dimension.nameless.NamelessShape;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.function.IntBinaryOperator;

/**
 * Pasa {@link ContinentPaint} por el chunk, en el Continente y en el Sin Nombre. Va en dos veces: primero la lava y las islas flotantes, y al final los
 * bosques, cuando ya está todo construido. El JSON lo pone una vez por chunk, en cualquier punto suyo.
 */
public class ContinentFeature extends Feature<NoneFeatureConfiguration> {

    private final boolean flora;

    public ContinentFeature(boolean flora) {
        super(NoneFeatureConfiguration.CODEC);
        this.flora = flora;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Terrain land = land(level.getLevel());
        int chunkX = context.origin().getX() >> 4, chunkZ = context.origin().getZ() >> 4, x0 = chunkX << 4, z0 = chunkZ << 4;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Brush.Out out = (x, y, z, id) -> {
            pos.set(x, y, z);
            if (!level.isOutsideBuildHeight(pos)) level.setBlock(pos, IslandSitePiece.state(id), Block.UPDATE_CLIENTS);
        };
        if (flora) {
            int reach = ContinentPaint.FLORA_REACH, side = 16 + 2 * reach;
            int[] known = new int[side * side];
            IntBinaryOperator ground = (x, z) -> {
                if (x < x0 - reach || z < z0 - reach || x >= x0 - reach + side || z >= z0 - reach + side) return ground(land, x, z);
                int at = (x - x0 + reach) * side + z - z0 + reach;
                return known[at] != 0 ? known[at] : (known[at] = ground(land, x, z));
            };
            ContinentPaint.flora(land, chunkX, chunkZ, new Brush((x, y, z, id) -> {
                // Un árbol no atraviesa lo que ya estaba construido.
                pos.set(x, y, z);
                if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).canBeReplaced() && y > ground.applyAsInt(x, z)) return;
                out.set(x, y, z, id);
            }, ground, x0 - reach, x0 + 15 + reach, z0 - reach, z0 + 15 + reach));
            return true;
        }
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                int top = (int) Math.ceil(land.surface(x, z)) - 1;
                ContinentPaint.column(land, x, z, top, out);
                if (land instanceof NamelessShape nameless) NamelessPaint.column(nameless, x, z, top, out);
            }
        }
        return true;
    }

    /** De qué mundo es este nivel: los biomas son los mismos en los dos. */
    static Terrain land(Level level) { return Nameless.isHere(level) ? Nameless.shape() : Terrain.CONTINENT; }

    /**
     * Último bloque del suelo: el de la isla que flote encima, si la hay. Se calcula en vez de leerse del chunk, porque un
     * árbol del chunk de al lado puede haber caído ya aquí y taparía el suelo.
     */
    private static int ground(Terrain land, int x, int z) {
        ContinentShape.Slab slab = land.sky(x, z);
        return slab.exists() ? (int) Math.ceil(slab.top()) - 1 : (int) Math.ceil(land.surface(x, z)) - 1;
    }
}
