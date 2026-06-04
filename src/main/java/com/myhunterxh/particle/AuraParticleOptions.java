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
 * Opciones de la particula de aura Ki. Lleva el color RGB del tipo de Nen empaquetado,
 * de modo que un unico {@link ParticleType} sirve para los seis tipos (y el blanco
 * "desconocido"): el color se aplica como tinte en el provider del cliente.
 */
public class AuraParticleOptions implements ParticleOptions {

    /** Color RGB empaquetado (0xRRGGBB), sin alfa. */
    private final int color;

    public AuraParticleOptions(int color) {
        this.color = color;
    }

    public int getColor() {
        return color;
    }

    public static final MapCodec<AuraParticleOptions> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(
                    Codec.INT.fieldOf("color").forGetter(AuraParticleOptions::getColor)
            ).apply(inst, AuraParticleOptions::new));

    public static final StreamCodec<? super RegistryFriendlyByteBuf, AuraParticleOptions> STREAM_CODEC =
            ByteBufCodecs.INT.map(AuraParticleOptions::new, AuraParticleOptions::getColor);

    @Override
    public ParticleType<AuraParticleOptions> getType() {
        return ModParticles.NEN_AURA.get();
    }
}
