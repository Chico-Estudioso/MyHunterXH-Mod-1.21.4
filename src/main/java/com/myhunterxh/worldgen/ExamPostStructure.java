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

/**
 * Puesto del Examinador (hxh:exam_post): estructura pequeña y fija con un Examinador
 * persistente y estático que inicia el Examen Hunter al interactuar. Es el destino que
 * Gon señala al final de la cinemática de introducción (Fase 10). Temática coherente con
 * los Puestos de Cazadores.
 */
public class ExamPostStructure extends Structure {

    public static final MapCodec<ExamPostStructure> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(settingsCodec(inst)).apply(inst, ExamPostStructure::new));

    public ExamPostStructure(StructureSettings settings) {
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
        return Optional.of(new GenerationStub(pos, builder -> builder.addPiece(new ExamPostPiece(pos))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.EXAM_POST.get();
    }
}
