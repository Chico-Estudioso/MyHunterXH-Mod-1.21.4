package com.myhunterxh.worldgen.nameless;

import com.mojang.serialization.MapCodec;
import com.myhunterxh.dimension.Nameless;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Altura del Sin Nombre para el generador, dividida entre 64. */
public record NamelessHeightFunction() implements DensityFunction.SimpleFunction {

    public static final MapCodec<NamelessHeightFunction> CODEC = MapCodec.unit(new NamelessHeightFunction());
    private static final KeyDispatchDataCodec<NamelessHeightFunction> DISPATCH = KeyDispatchDataCodec.of(CODEC);

    @Override
    public double compute(FunctionContext at) {
        return Math.min(maxValue(), Nameless.shape().height(at.blockX(), at.blockZ()) / 64.0);
    }

    @Override
    public double minValue() { return 0.0; }

    @Override
    public double maxValue() { return 4.0; }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() { return DISPATCH; }
}
