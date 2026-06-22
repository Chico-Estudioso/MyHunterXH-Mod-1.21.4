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
 * Opciones de la <b>onda de Nen</b> ({@code nen_wave}): un anillo de choque que nace pequeño, crece
 * deprisa y se desvanece, tintado con el color indicado. {@code scale} fija el radio máximo. Un único
 * {@link ParticleType} sirve para cualquier color/tamaño; el tinte se aplica en el provider del cliente.
 */
public class WaveParticleOptions implements ParticleOptions {

    private final int color;
    private final float scale;

    public WaveParticleOptions(int color, float scale) {
        this.color = color;
        this.scale = scale;
    }

    public int getColor() {
        return color;
    }

    public float getScale() {
        return scale;
    }

    public static final MapCodec<WaveParticleOptions> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(
                    Codec.INT.fieldOf("color").forGetter(WaveParticleOptions::getColor),
                    Codec.FLOAT.fieldOf("scale").forGetter(WaveParticleOptions::getScale)
            ).apply(inst, WaveParticleOptions::new));

    public static final StreamCodec<? super RegistryFriendlyByteBuf, WaveParticleOptions> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, WaveParticleOptions::getColor,
                    ByteBufCodecs.FLOAT, WaveParticleOptions::getScale,
                    WaveParticleOptions::new);

    @Override
    public ParticleType<WaveParticleOptions> getType() {
        return ModParticles.NEN_WAVE.get();
    }
}
