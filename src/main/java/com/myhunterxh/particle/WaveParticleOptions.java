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
 * deprisa y se desvanece, tintado con el color indicado. {@code scale} fija el radio máximo y
 * {@code ground} elige la orientación: {@code false} = anillo orientado a la cámara (explosiones),
 * {@code true} = anillo tumbado en el plano del suelo (escudos/cúpulas y ondas a ras de tierra). Un
 * único {@link ParticleType} sirve para cualquier color/tamaño; el resto se aplica en el provider.
 */
public class WaveParticleOptions implements ParticleOptions {

    private final int color;
    private final float scale;
    private final boolean ground;

    public WaveParticleOptions(int color, float scale) {
        this(color, scale, false);
    }

    public WaveParticleOptions(int color, float scale, boolean ground) {
        this.color = color;
        this.scale = scale;
        this.ground = ground;
    }

    public int getColor() {
        return color;
    }

    public float getScale() {
        return scale;
    }

    public boolean isGround() {
        return ground;
    }

    public static final MapCodec<WaveParticleOptions> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(
                    Codec.INT.fieldOf("color").forGetter(WaveParticleOptions::getColor),
                    Codec.FLOAT.fieldOf("scale").forGetter(WaveParticleOptions::getScale),
                    Codec.BOOL.optionalFieldOf("ground", false).forGetter(WaveParticleOptions::isGround)
            ).apply(inst, WaveParticleOptions::new));

    public static final StreamCodec<? super RegistryFriendlyByteBuf, WaveParticleOptions> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, WaveParticleOptions::getColor,
                    ByteBufCodecs.FLOAT, WaveParticleOptions::getScale,
                    ByteBufCodecs.BOOL, WaveParticleOptions::isGround,
                    WaveParticleOptions::new);

    @Override
    public ParticleType<WaveParticleOptions> getType() {
        return ModParticles.NEN_WAVE.get();
    }
}
