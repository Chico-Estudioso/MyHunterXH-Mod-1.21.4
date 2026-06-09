package com.myhunterxh.worldgen;

import com.myhunterxh.common.registry.ModStructures;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** Refugio mafioso reforzado: bunker de suelo de mafia con boveda de Jenny y jefe. */
public class ReinforcedMafiaStructure extends Structure {

    public static final MapCodec<ReinforcedMafiaStructure> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(settingsCodec(inst)).apply(inst, ReinforcedMafiaStructure::new));

    public ReinforcedMafiaStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos cp = context.chunkPos();
        int x = cp.getMiddleBlockX();
        int z = cp.getMiddleBlockZ();
        int y = context.chunkGenerator().getFirstFreeHeight(x, z,
                Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
        BlockPos pos = new BlockPos(x, y, z);
        return Optional.of(new GenerationStub(pos, builder -> builder.addPiece(new ReinforcedMafiaPiece(pos))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.REINFORCED_MAFIA.get();
    }
}
