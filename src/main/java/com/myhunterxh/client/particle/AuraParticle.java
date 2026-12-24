package com.myhunterxh.client.particle;

import net.minecraft.util.Mth;
import net.minecraft.client.Camera;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.particle.AuraParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/**
 * Particula de aura Ki: una lengueta de llama ascendente que parpadea (flipbook de 8
 * frames) y brilla con luz plena, tintada con el color del tipo de Nen. Sube, se encoge
 * y se desvanece, dando el efecto de aura encendida estilo Ki de Dragon Ball.
 */
public class AuraParticle extends TextureSheetParticle {

    private final SpriteSet sprites;

    protected AuraParticle(ClientLevel level, double x, double y, double z,
                           SpriteSet sprites, int color, double dx, double dy, double dz) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.lifetime = 8 + this.random.nextInt(6);
        this.quadSize = 0.16F + this.random.nextFloat() * 0.10F;
        this.hasPhysics = false;
        this.friction = 0.94F;
        // Movimiento ascendente con leve deriva lateral; respeta cualquier impulso dado.
        this.xd = dx * 0.5 + (this.random.nextDouble() - 0.5) * 0.012;
        this.yd = 0.035 + dy + this.random.nextDouble() * 0.02;
        this.zd = dz * 0.5 + (this.random.nextDouble() - 0.5) * 0.012;

        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        this.setColor(r, g, b);
        this.setSpriteFromAge(sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public int getLightColor(float partialTick) {
        // Brillo pleno: el aura "ilumina" como el Ki, visible incluso en la oscuridad.
        return 0xF000F0;
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(this.sprites);
        // Se atenua al final de su vida para fundirse suavemente.
        float life = (float) this.age / (float) this.lifetime;
        this.alpha = 1.0F - life * life;
    }

    /** De lejos se ve entera; pegada a los ojos, casi nada: tu propia aura no puede taparte la vista en primera persona. */
    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        float whole = this.alpha;
        float away = (float) Math.sqrt(camera.getPosition().distanceToSqr(this.x, this.y, this.z));
        this.alpha = whole * Mth.clamp((away - 0.5F) / 1.5F, 0.1F, 1.0F);
        super.render(buffer, camera, partialTick);
        this.alpha = whole;
    }

    /** Provider de cliente: crea la particula a partir del color empaquetado en las opciones. */
    public static class Provider implements ParticleProvider<AuraParticleOptions> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(AuraParticleOptions options, ClientLevel level,
                                       double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new AuraParticle(level, x, y, z, this.sprites, options.getColor(), dx, dy, dz);
        }
    }
}
