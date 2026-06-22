package com.myhunterxh.client.particle;

import com.myhunterxh.particle.SparkParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/**
 * Partícula de <b>destello de Nen</b>: una chispa de cuatro puntas (flipbook de 4 frames) que brilla
 * con luz plena tintada con el color dado, sale despedida y se apaga deprisa con un centelleo. Pensada
 * para críticos e impactos: aporta los "brillitos" puntuales que rematan el efecto.
 */
public class SparkParticle extends TextureSheetParticle {

    private final SpriteSet sprites;

    protected SparkParticle(ClientLevel level, double x, double y, double z,
                            SpriteSet sprites, int color, float scale, double dx, double dy, double dz) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.lifetime = 6 + this.random.nextInt(6);
        this.quadSize = Math.max(0.04F, scale) * (0.7F + this.random.nextFloat() * 0.4F);
        this.hasPhysics = false;
        this.friction = 0.88F;
        // Sale despedida con la velocidad dada más una chispa aleatoria.
        this.xd = dx + (this.random.nextDouble() - 0.5) * 0.05;
        this.yd = dy + (this.random.nextDouble() - 0.5) * 0.05;
        this.zd = dz + (this.random.nextDouble() - 0.5) * 0.05;

        // Núcleo "caliente": mezclamos el tinte hacia el blanco para que el destello chispee como luz.
        final float hot = 0.45F;
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        this.setColor(r + (1.0F - r) * hot, g + (1.0F - g) * hot, b + (1.0F - b) * hot);
        this.setSpriteFromAge(sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0; // brillo pleno: el destello chispea aunque esté oscuro
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(this.sprites);
        // Centelleo: la opacidad oscila mientras se apaga hacia el final de su vida.
        float life = (float) this.age / (float) this.lifetime;
        float twinkle = 0.65F + 0.35F * Math.abs((float) Math.cos(this.age * 1.3F));
        this.alpha = twinkle * (1.0F - life * life);
    }

    /** Provider de cliente: crea la partícula a partir del color/escala empaquetados en las opciones. */
    public static class Provider implements ParticleProvider<SparkParticleOptions> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SparkParticleOptions options, ClientLevel level,
                                       double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new SparkParticle(level, x, y, z, this.sprites, options.getColor(), options.getScale(), dx, dy, dz);
        }
    }
}
