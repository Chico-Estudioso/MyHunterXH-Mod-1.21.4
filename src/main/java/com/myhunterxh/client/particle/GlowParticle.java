package com.myhunterxh.client.particle;

import com.myhunterxh.particle.GlowParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/**
 * Particula de <b>brillo de Nen</b>: un orbe luminoso suave (flipbook de 4 frames) que brilla con
 * luz plena tintado con el color dado, crece ligeramente al nacer y se desvanece al morir. Pensada
 * para dar el aspecto vistoso de "resplandor" a estelas, casteos e impactos sin depender de mods
 * externos: texturas y logica propias.
 */
public class GlowParticle extends TextureSheetParticle {

    private final SpriteSet sprites;
    private final float baseSize;

    protected GlowParticle(ClientLevel level, double x, double y, double z,
                           SpriteSet sprites, int color, float scale, double dx, double dy, double dz) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.lifetime = 10 + this.random.nextInt(8);
        this.baseSize = Math.max(0.05F, scale);
        this.quadSize = this.baseSize * 0.6F;
        this.hasPhysics = false;
        this.friction = 0.92F;
        this.xd = dx + (this.random.nextDouble() - 0.5) * 0.01;
        this.yd = dy + (this.random.nextDouble() - 0.5) * 0.01;
        this.zd = dz + (this.random.nextDouble() - 0.5) * 0.01;

        // Núcleo "caliente": mezclamos el tinte hacia el blanco para que el orbe lea como luz brillante
        // (aproxima el resplandor de energía sin depender de un render aditivo personalizado).
        final float hot = 0.35F;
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
        return 0xF000F0; // resplandor pleno: ilumina como aura de Nen
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(this.sprites);
        float life = (float) this.age / (float) this.lifetime;
        // Crece rapido al nacer y luego se encoge y se atenua hacia el final.
        float grow = Math.min(1.0F, life * 3.0F);
        float shrink = 1.0F - Math.max(0.0F, (life - 0.5F) * 2.0F);
        this.quadSize = this.baseSize * grow * (0.6F + 0.4F * shrink);
        this.alpha = 1.0F - life * life;
    }

    /** Provider de cliente: crea la particula a partir del color/escala empaquetados en las opciones. */
    public static class Provider implements ParticleProvider<GlowParticleOptions> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(GlowParticleOptions options, ClientLevel level,
                                       double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new GlowParticle(level, x, y, z, this.sprites, options.getColor(), options.getScale(), dx, dy, dz);
        }
    }
}
