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
 * Yacimiento de Nen: deposito subterraneo de mena de Nen (la UNICA fuente de mena en el
 * mundo). Genera unos bloques bajo la superficie, asi que se descubre activando En o Gyo
 * y viendo el aura de la mena brillar a traves del terreno.
 */
public class NenDepositStructure extends Structure {

    public static final MapCodec<NenDepositStructure> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(settingsCodec(inst)).apply(inst, NenDepositStructure::new));

    public NenDepositStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos cp = context.chunkPos();
        int x = cp.getMiddleBlockX();
        int z = cp.getMiddleBlockZ();
        int surface = context.chunkGenerator().getFirstFreeHeight(x, z,
                Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
        // Enterrado: el deposito queda varios bloques bajo la superficie.
        int y = Math.max(20, surface - 8);
        BlockPos pos = new BlockPos(x, y, z);
        return Optional.of(new GenerationStub(pos, builder -> builder.addPiece(new NenDepositPiece(pos))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.NEN_DEPOSIT.get();
    }
}
