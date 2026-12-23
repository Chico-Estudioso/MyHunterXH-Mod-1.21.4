package com.myhunterxh.worldgen.island;

import com.mojang.serialization.MapCodec;
import com.myhunterxh.common.registry.ModWorldgen;
import com.myhunterxh.dimension.island.IslandSite;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

/** Coloca cada lugar de la isla en su chunk, siempre el mismo. */
public class IslandSitePlacement extends StructurePlacement {

    public static final MapCodec<IslandSitePlacement> CODEC = MapCodec.unit(IslandSitePlacement::new);

    public IslandSitePlacement() {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, 0, Optional.empty());
    }

    /** El lugar cuyo centro cae en el chunk, o null. */
    public static IslandSite siteIn(int chunkX, int chunkZ) {
        for (IslandSite site : IslandSite.values()) {
            if (site.x >> 4 == chunkX && site.z >> 4 == chunkZ) return site;
        }
        return null;
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        return siteIn(x, z) != null;
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWorldgen.ISLAND_SITE_PLACEMENT.get();
    }
}
