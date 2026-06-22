package com.myhunterxh.common.registry;

import com.mojang.serialization.MapCodec;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.particle.AuraParticleOptions;
import com.myhunterxh.particle.GlowParticleOptions;
import com.myhunterxh.particle.SparkParticleOptions;
import com.myhunterxh.particle.WaveParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Particulas custom del mod (aura Ki tipo Nen). */
public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, MyHunterXH.MOD_ID);

    /** Aura Ki ascendente coloreada por el tipo de Nen del portador. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<AuraParticleOptions>> NEN_AURA =
            PARTICLES.register("nen_aura", () -> new ParticleType<AuraParticleOptions>(false) {
                @Override
                public MapCodec<AuraParticleOptions> codec() {
                    return AuraParticleOptions.CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, AuraParticleOptions> streamCodec() {
                    return AuraParticleOptions.STREAM_CODEC;
                }
            });

    /** Brillo de Nen: orbe luminoso coloreable para estelas, casteos e impactos vistosos. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<GlowParticleOptions>> NEN_GLOW =
            PARTICLES.register("nen_glow", () -> new ParticleType<GlowParticleOptions>(false) {
                @Override
                public MapCodec<GlowParticleOptions> codec() {
                    return GlowParticleOptions.CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, GlowParticleOptions> streamCodec() {
                    return GlowParticleOptions.STREAM_CODEC;
                }
            });

    /** Destello de Nen: chispa de cuatro puntas coloreable para críticos e impactos. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<SparkParticleOptions>> NEN_SPARK =
            PARTICLES.register("nen_spark", () -> new ParticleType<SparkParticleOptions>(false) {
                @Override
                public MapCodec<SparkParticleOptions> codec() {
                    return SparkParticleOptions.CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, SparkParticleOptions> streamCodec() {
                    return SparkParticleOptions.STREAM_CODEC;
                }
            });

    /** Onda de Nen: anillo de choque expansivo coloreable para impactos, explosiones y escudos. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<WaveParticleOptions>> NEN_WAVE =
            PARTICLES.register("nen_wave", () -> new ParticleType<WaveParticleOptions>(false) {
                @Override
                public MapCodec<WaveParticleOptions> codec() {
                    return WaveParticleOptions.CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, WaveParticleOptions> streamCodec() {
                    return WaveParticleOptions.STREAM_CODEC;
                }
            });

    private ModParticles() {}

    public static void register(IEventBus modBus) {
        PARTICLES.register(modBus);
    }
}
