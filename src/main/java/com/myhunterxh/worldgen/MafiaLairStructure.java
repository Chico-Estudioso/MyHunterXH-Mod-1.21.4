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

/** Guarida de la Mafia: edificio procedural con el Jefe Mafioso y guardias dentro. */
public class MafiaLairStructure extends Structure {

    public static final MapCodec<MafiaLairStructure> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(settingsCodec(inst)).apply(inst, MafiaLairStructure::new));

    public MafiaLairStructure(StructureSettings settings) {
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
        return Optional.of(new GenerationStub(pos, builder -> builder.addPiece(new MafiaLairPiece(pos))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.MAFIA_LAIR.get();
    }
}
