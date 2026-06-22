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
 * Opciones de la particula de <b>brillo de Nen</b> ({@code nen_glow}): un orbe luminoso suave
 * que se tinta con el color indicado y se escala segun {@code scale}. Un unico {@link ParticleType}
 * sirve para cualquier color/tamano; el tinte se aplica en el provider del cliente.
 */
public class GlowParticleOptions implements ParticleOptions {

    /** Color RGB empaquetado (0xRRGGBB), sin alfa. */
    private final int color;
    /** Tamano base del orbe (quadSize aproximado). */
    private final float scale;

    public GlowParticleOptions(int color, float scale) {
        this.color = color;
        this.scale = scale;
    }

    public int getColor() {
        return color;
    }

    public float getScale() {
        return scale;
    }

    public static final MapCodec<GlowParticleOptions> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(
                    Codec.INT.fieldOf("color").forGetter(GlowParticleOptions::getColor),
                    Codec.FLOAT.fieldOf("scale").forGetter(GlowParticleOptions::getScale)
            ).apply(inst, GlowParticleOptions::new));

    public static final StreamCodec<? super RegistryFriendlyByteBuf, GlowParticleOptions> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, GlowParticleOptions::getColor,
                    ByteBufCodecs.FLOAT, GlowParticleOptions::getScale,
                    GlowParticleOptions::new);

    @Override
    public ParticleType<GlowParticleOptions> getType() {
        return ModParticles.NEN_GLOW.get();
    }
}
