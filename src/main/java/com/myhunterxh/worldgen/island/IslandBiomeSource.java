package com.myhunterxh.worldgen.island;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.dimension.continent.ContinentShape;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandZone;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Stream;

/** Un bioma por zona de la isla y por región del Continente, con las mismas fronteras que los mapas. */
public class IslandBiomeSource extends BiomeSource {

    private static final Codec<IslandZone> ZONE = Codec.STRING.comapFlatMap(id -> {
        IslandZone zone = IslandZone.byId(id);
        return zone == null ? DataResult.error(() -> "Zona desconocida: " + id) : DataResult.success(zone);
    }, zone -> zone.id);

    /**
     * Los biomas del Continente se buscan por su nombre en el registro y no se guardan: el generador de una dimensión se
     * escribe entero en cada partida al crearla, así que en una que ya existiera faltarían.
     */
    public static final MapCodec<IslandBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.unboundedMap(ZONE, Biome.CODEC)
                    .validate(map -> map.size() == IslandZone.values().length
                            ? DataResult.success(map) : DataResult.error(() -> "Falta el bioma de alguna zona"))
                    .fieldOf("biomes").forGetter(source -> source.biomes),
            RegistryOps.retrieveGetter(Registries.BIOME)
    ).apply(i, i.stable(IslandBiomeSource::new)));

    private final Map<IslandZone, Holder<Biome>> biomes;
    private final Map<Realm, Holder<Biome>> beyond = new EnumMap<>(Realm.class);

    public IslandBiomeSource(Map<IslandZone, Holder<Biome>> biomes, HolderGetter<Biome> registry) {
        this.biomes = biomes;
        for (Realm realm : Realm.values()) {
            if (realm != Realm.ISLA) beyond.put(realm, registry.getOrThrow(ResourceKey.create(Registries.BIOME, MyHunterXH.id(realm.biome()))));
        }
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(biomes.values().stream(), beyond.values().stream()).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        int bx = QuartPos.toBlock(x) + 2, bz = QuartPos.toBlock(z) + 2;
        Realm realm = ContinentShape.realmAt(bx, bz);
        return realm == Realm.ISLA ? biomes.get(IslandShape.zoneAt(bx, bz)) : beyond.get(realm);
    }
}
