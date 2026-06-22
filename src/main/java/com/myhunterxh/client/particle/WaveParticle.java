package com.myhunterxh.client.particle;

import com.myhunterxh.particle.WaveParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/**
 * Partícula de <b>onda de Nen</b>: un anillo de choque que nace pequeño, crece deprisa hasta su radio
 * máximo y se desvanece, brillando a luz plena tintado con el color dado. Sustituye al "truco de
 * puntos" de los anillos para impactos, explosiones y escudos con un único anillo limpio y expansivo.
 */
public class WaveParticle extends TextureSheetParticle {

    private final float maxSize;

    protected WaveParticle(ClientLevel level, double x, double y, double z,
                           SpriteSet sprites, int color, float scale) {
        super(level, x, y, z);
        this.lifetime = 8 + this.random.nextInt(4);
        this.maxSize = Math.max(0.3F, scale);
        this.quadSize = this.maxSize * 0.15F;
        this.hasPhysics = false;
        // La onda se queda fija en su origen: el efecto lo da el crecimiento, no el desplazamiento.
        this.xd = this.yd = this.zd = 0.0;

        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        this.setColor(r, g, b);
        this.setSprite(sprites.get(this.random));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0; // brillo pleno: la onda "ilumina" como aura de Nen
    }

    @Override
    public void tick() {
        super.tick();
        float life = (float) this.age / (float) this.lifetime;
        // Crece deprisa al principio (ease-out) hasta el radio máximo.
        float grow = 1.0F - (1.0F - life) * (1.0F - life);
        this.quadSize = this.maxSize * (0.15F + 0.85F * grow);
        // Se desvanece más fuerte hacia el final, dejando solo el anillo exterior.
        this.alpha = 1.0F - life * life;
    }

    /** Provider de cliente: crea la partícula a partir del color/escala empaquetados en las opciones. */
    public static class Provider implements ParticleProvider<WaveParticleOptions> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(WaveParticleOptions options, ClientLevel level,
                                       double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new WaveParticle(level, x, y, z, this.sprites, options.getColor(), options.getScale());
        }
    }
}
