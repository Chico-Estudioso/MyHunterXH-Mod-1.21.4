package com.myhunterxh.worldgen.island;

import com.mojang.serialization.MapCodec;
import com.myhunterxh.dimension.island.IslandShape;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Altura de {@link IslandShape} para el generador, dividida entre 64. */
public record IslandHeightFunction() implements DensityFunction.SimpleFunction {

    public static final MapCodec<IslandHeightFunction> CODEC = MapCodec.unit(new IslandHeightFunction());
    private static final KeyDispatchDataCodec<IslandHeightFunction> DISPATCH = KeyDispatchDataCodec.of(CODEC);

    @Override
    public double compute(FunctionContext at) {
        return IslandShape.height(at.blockX(), at.blockZ()) / 64.0;
    }

    @Override
    public double minValue() {
        return 0.0;
    }

    @Override
    public double maxValue() {
        return 4.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return DISPATCH;
    }
}
