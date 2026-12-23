package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.dimension.island.IslandShape;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** Mina de Pórpora: pozo excavado con vetas de mena de Nen expuestas y guardias. */
public class PorporaMineStructure extends Structure {

    public static final MapCodec<PorporaMineStructure> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(settingsCodec(inst)).apply(inst, PorporaMineStructure::new));

    public PorporaMineStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos cp = context.chunkPos();
        int x = cp.getMiddleBlockX();
        int z = cp.getMiddleBlockZ();
        if (!IslandShape.isWild(x, z)) return Optional.empty();
        int y = context.chunkGenerator().getFirstFreeHeight(x, z,
                Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
        BlockPos pos = new BlockPos(x, y, z);
        return Optional.of(new GenerationStub(pos, builder -> builder.addPiece(new PorporaMinePiece(pos))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.PORPORA_MINE.get();
    }
}
