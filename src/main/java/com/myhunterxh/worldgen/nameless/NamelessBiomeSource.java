package com.myhunterxh.worldgen.nameless;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.dimension.Nameless;
import com.myhunterxh.dimension.continent.Realm;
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

/** Los nueve biomas del Continente, repartidos como diga la forma del Sin Nombre en esta partida. */
public class NamelessBiomeSource extends BiomeSource {

    public static final MapCodec<NamelessBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i ->
            i.group(RegistryOps.<Biome, NamelessBiomeSource>retrieveGetter(Registries.BIOME)).apply(i, i.stable(NamelessBiomeSource::new)));

    private final Map<Realm, Holder<Biome>> biomes = new EnumMap<>(Realm.class);

    public NamelessBiomeSource(HolderGetter<Biome> registry) {
        for (Realm realm : Realm.values()) {
            if (realm.isDistrict()) biomes.put(realm, registry.getOrThrow(ResourceKey.create(Registries.BIOME, MyHunterXH.id(realm.biome()))));
        }
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() { return CODEC; }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() { return biomes.values().stream(); }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return biomes.get(Nameless.shape().realmAt(QuartPos.toBlock(x) + 2, QuartPos.toBlock(z) + 2));
    }
}
