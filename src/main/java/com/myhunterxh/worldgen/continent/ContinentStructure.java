package com.myhunterxh.worldgen.continent;

import com.mojang.serialization.MapCodec;
import com.myhunterxh.common.registry.ModStructures;
import com.myhunterxh.dimension.Nameless;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.Landmark;
import com.myhunterxh.dimension.continent.Terrain;
import com.myhunterxh.worldgen.nameless.NamelessBiomeSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** Puertas, guaridas, sellos, maravillas y restos del Continente; del Sin Nombre, solo los restos. Qué se construye lo dice el chunk. */
public class ContinentStructure extends Structure {

    public static final MapCodec<ContinentStructure> CODEC = simpleCodec(ContinentStructure::new);

    public ContinentStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().x, z = context.chunkPos().z;
        boolean nameless = context.biomeSource() instanceof NamelessBiomeSource;
        ContinentSite site = nameless ? null : ContinentPlacement.siteIn(x, z);
        if (site != null) {
            return Optional.of(new GenerationStub(new BlockPos(site.x, site.floor, site.z), builder -> builder.addPiece(ContinentPiece.of(site))));
        }
        Landmark mark = Landmark.at(nameless ? Nameless.shape() : Terrain.CONTINENT, x, z);
        if (mark == null) return Optional.empty();
        return Optional.of(new GenerationStub(new BlockPos(mark.x, mark.floor, mark.z), builder -> builder.addPiece(ContinentPiece.of(mark))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.CONTINENT.get();
    }
}
