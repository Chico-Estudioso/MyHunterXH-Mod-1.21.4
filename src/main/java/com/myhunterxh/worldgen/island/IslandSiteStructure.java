package com.myhunterxh.worldgen.island;

import com.mojang.serialization.MapCodec;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.dimension.island.IslandSite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** Santuario, poblaciones y campos de entrenamiento de la isla. Qué se construye lo dice el chunk. */
public class IslandSiteStructure extends Structure {

    public static final MapCodec<IslandSiteStructure> CODEC = simpleCodec(IslandSiteStructure::new);

    public IslandSiteStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        IslandSite site = IslandSitePlacement.siteIn(context.chunkPos().x, context.chunkPos().z);
        if (site == null) return Optional.empty();
        return Optional.of(new GenerationStub(new BlockPos(site.x, site.floor, site.z),
                builder -> builder.addPiece(new IslandSitePiece(site))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.ISLAND_SITE.get();
    }
}
