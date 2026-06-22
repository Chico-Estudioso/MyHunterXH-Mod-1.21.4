package com.myhunterxh.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.myhunterxh.common.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Opciones del <b>destello de Nen</b> ({@code nen_spark}): una chispa de cuatro puntas que centellea
 * y se apaga rápido, tintada con el color indicado y escalada según {@code scale}. Un único
 * {@link ParticleType} sirve para cualquier color/tamaño; el tinte se aplica en el provider del cliente.
 */
public class SparkParticleOptions implements ParticleOptions {

    private final int color;
    private final float scale;

    public SparkParticleOptions(int color, float scale) {
        this.color = color;
        this.scale = scale;
    }

    public int getColor() {
        return color;
    }

    public float getScale() {
        return scale;
    }

    public static final MapCodec<SparkParticleOptions> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(
                    Codec.INT.fieldOf("color").forGetter(SparkParticleOptions::getColor),
                    Codec.FLOAT.fieldOf("scale").forGetter(SparkParticleOptions::getScale)
            ).apply(inst, SparkParticleOptions::new));

    public static final StreamCodec<? super RegistryFriendlyByteBuf, SparkParticleOptions> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, SparkParticleOptions::getColor,
                    ByteBufCodecs.FLOAT, SparkParticleOptions::getScale,
                    SparkParticleOptions::new);

    @Override
    public ParticleType<SparkParticleOptions> getType() {
        return ModParticles.NEN_SPARK.get();
    }
}
