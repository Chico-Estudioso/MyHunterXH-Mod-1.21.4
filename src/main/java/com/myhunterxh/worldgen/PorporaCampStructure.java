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

/** Campamento de Pórpora: fortín etéreo con Guardianes de Pórpora patrullando. */
public class PorporaCampStructure extends Structure {

    public static final MapCodec<PorporaCampStructure> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(settingsCodec(inst)).apply(inst, PorporaCampStructure::new));

    public PorporaCampStructure(StructureSettings settings) {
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
        return Optional.of(new GenerationStub(pos, builder -> builder.addPiece(new PorporaCampPiece(pos))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.PORPORA_CAMP.get();
    }
}
