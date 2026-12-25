package com.myhunterxh.worldgen.continent;

import com.mojang.serialization.MapCodec;
import com.myhunterxh.common.registry.ModWorldgen;
import com.myhunterxh.dimension.Nameless;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Landmark;
import com.myhunterxh.dimension.continent.Terrain;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

/** Los lugares del Continente y lo que hay suelto por él, cada uno siempre en su chunk. */
public class ContinentPlacement extends StructurePlacement {

    public static final MapCodec<ContinentPlacement> CODEC = MapCodec.unit(ContinentPlacement::new);

    public ContinentPlacement() {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, 0, Optional.empty());
    }

    /** El lugar cuyo centro cae en el chunk, o null. */
    static ContinentSite siteIn(int chunkX, int chunkZ) {
        for (ContinentSite site : ContinentSite.all()) {
            if (site.x >> 4 == chunkX && site.z >> 4 == chunkZ) return site;
        }
        return null;
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        // Aquí no se sabe de qué dimensión es el chunk: se dejan pasar los de las dos y decide ContinentStructure.
        return siteIn(x, z) != null || Landmark.at(Terrain.CONTINENT, x, z) != null || Landmark.at(Nameless.shape(), x, z) != null;
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWorldgen.CONTINENT_PLACEMENT.get();
    }
}
