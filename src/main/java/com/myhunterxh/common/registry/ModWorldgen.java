package com.myhunterxh.common.registry;

import com.mojang.serialization.MapCodec;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.worldgen.continent.ContinentFeature;
import com.myhunterxh.worldgen.continent.ContinentPlacement;
import com.myhunterxh.worldgen.island.AwayFromSitesFilter;
import com.myhunterxh.worldgen.island.IslandBiomeSource;
import com.myhunterxh.worldgen.island.IslandHeightFunction;
import com.myhunterxh.worldgen.nameless.NamelessBiomeSource;
import com.myhunterxh.worldgen.nameless.NamelessHeightFunction;
import com.myhunterxh.worldgen.island.IslandSitePlacement;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** Piezas propias del generador de Pórpora: la isla y el Continente que la rodea. Los JSON de {@code data/myhunterxh/worldgen} las usan. */
public final class ModWorldgen {

    private ModWorldgen() {}

    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, MyHunterXH.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, MyHunterXH.MOD_ID);
    private static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, MyHunterXH.MOD_ID);
    private static final DeferredRegister<PlacementModifierType<?>> MODIFIERS =
            DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, MyHunterXH.MOD_ID);

    private static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, MyHunterXH.MOD_ID);

    static {
        FEATURES.register("continent_ground", () -> new ContinentFeature(false));
        FEATURES.register("continent_flora", () -> new ContinentFeature(true));
        BIOME_SOURCES.register("island", () -> IslandBiomeSource.CODEC);
        BIOME_SOURCES.register("nameless", () -> NamelessBiomeSource.CODEC);
        DENSITY_FUNCTIONS.register("nameless_height", () -> NamelessHeightFunction.CODEC);
        DENSITY_FUNCTIONS.register("island_height", () -> IslandHeightFunction.CODEC);
    }

    public static final Supplier<StructurePlacementType<IslandSitePlacement>> ISLAND_SITE_PLACEMENT =
            PLACEMENTS.register("island_site", () -> () -> IslandSitePlacement.CODEC);
    public static final Supplier<StructurePlacementType<ContinentPlacement>> CONTINENT_PLACEMENT =
            PLACEMENTS.register("continent", () -> () -> ContinentPlacement.CODEC);
    public static final Supplier<PlacementModifierType<AwayFromSitesFilter>> AWAY_FROM_SITES =
            MODIFIERS.register("away_from_sites", () -> () -> AwayFromSitesFilter.CODEC);

    public static void register(IEventBus modBus) {
        BIOME_SOURCES.register(modBus);
        DENSITY_FUNCTIONS.register(modBus);
        PLACEMENTS.register(modBus);
        MODIFIERS.register(modBus);
        FEATURES.register(modBus);
    }
}
