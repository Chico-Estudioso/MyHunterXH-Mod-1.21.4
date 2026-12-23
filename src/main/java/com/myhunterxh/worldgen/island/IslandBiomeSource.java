package com.myhunterxh.worldgen.island;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandZone;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.Map;
import java.util.stream.Stream;

/** Un bioma por zona de la isla, con las mismas fronteras que el mapa. */
public class IslandBiomeSource extends BiomeSource {

    private static final Codec<IslandZone> ZONE = Codec.STRING.comapFlatMap(id -> {
        IslandZone zone = IslandZone.byId(id);
        return zone == null ? DataResult.error(() -> "Zona desconocida: " + id) : DataResult.success(zone);
    }, zone -> zone.id);

    public static final MapCodec<IslandBiomeSource> CODEC = Codec.unboundedMap(ZONE, Biome.CODEC)
            .validate(map -> map.size() == IslandZone.values().length
                    ? DataResult.success(map) : DataResult.error(() -> "Falta el bioma de alguna zona"))
            .fieldOf("biomes").xmap(IslandBiomeSource::new, source -> source.biomes);

    private final Map<IslandZone, Holder<Biome>> biomes;

    public IslandBiomeSource(Map<IslandZone, Holder<Biome>> biomes) {
        this.biomes = biomes;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return biomes.values().stream();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return biomes.get(IslandShape.zoneAt(QuartPos.toBlock(x) + 2, QuartPos.toBlock(z) + 2));
    }
}
