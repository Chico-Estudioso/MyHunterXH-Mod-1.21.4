package com.myhunterxh.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.particle.WaveParticleOptions;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Partícula de <b>onda de Nen</b>: un anillo de choque que nace pequeño, crece deprisa hasta su radio
 * máximo y se desvanece, brillando a luz plena tintado con el color dado. Sustituye al "truco de
 * puntos" de los anillos para impactos, explosiones y escudos con un único anillo limpio y expansivo.
 *
 * <p>Si {@code ground} es {@code true} el anillo se dibuja tumbado en el plano del suelo (quad en XZ,
 * a doble cara) en vez de orientado a la cámara: ideal para cúpulas/escudos y ondas a ras de tierra.
 */
public class WaveParticle extends TextureSheetParticle {

    private final float maxSize;
    private final boolean ground;

    protected WaveParticle(ClientLevel level, double x, double y, double z,
                           SpriteSet sprites, int color, float scale, boolean ground) {
        super(level, x, y, z);
        this.lifetime = 8 + this.random.nextInt(4);
        this.maxSize = Math.max(0.3F, scale);
        this.quadSize = this.maxSize * 0.15F;
        this.hasPhysics = false;
        this.ground = ground;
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

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        if (!this.ground) {
            super.render(buffer, camera, partialTicks); // orientado a la cámara (por defecto)
            return;
        }
        // Anillo tumbado en el plano del suelo: construimos el quad a mano en XZ.
        Vec3 cam = camera.getPosition();
        float px = (float) (Mth.lerp(partialTicks, this.xo, this.x) - cam.x());
        float py = (float) (Mth.lerp(partialTicks, this.yo, this.y) - cam.y());
        float pz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - cam.z());
        float s = this.getQuadSize(partialTicks);
        int light = this.getLightColor(partialTicks);
        float u0 = this.getU0(), u1 = this.getU1(), v0 = this.getV0(), v1 = this.getV1();
        // Cara superior y su reverso, para que el anillo se vea desde arriba y desde abajo.
        emitQuad(buffer, px, py, pz, s, u0, u1, v0, v1, light, false);
        emitQuad(buffer, px, py, pz, s, u0, u1, v0, v1, light, true);
    }

    private void emitQuad(VertexConsumer b, float px, float py, float pz, float s,
                          float u0, float u1, float v0, float v1, int light, boolean flip) {
        float r = this.rCol, g = this.gCol, bl = this.bCol, a = this.alpha;
        if (!flip) {
            b.addVertex(px - s, py, pz - s).setUv(u0, v0).setColor(r, g, bl, a).setLight(light);
            b.addVertex(px - s, py, pz + s).setUv(u0, v1).setColor(r, g, bl, a).setLight(light);
            b.addVertex(px + s, py, pz + s).setUv(u1, v1).setColor(r, g, bl, a).setLight(light);
            b.addVertex(px + s, py, pz - s).setUv(u1, v0).setColor(r, g, bl, a).setLight(light);
        } else {
            b.addVertex(px - s, py, pz - s).setUv(u0, v0).setColor(r, g, bl, a).setLight(light);
            b.addVertex(px + s, py, pz - s).setUv(u1, v0).setColor(r, g, bl, a).setLight(light);
            b.addVertex(px + s, py, pz + s).setUv(u1, v1).setColor(r, g, bl, a).setLight(light);
            b.addVertex(px - s, py, pz + s).setUv(u0, v1).setColor(r, g, bl, a).setLight(light);
        }
    }

    /** Provider de cliente: crea la partícula a partir del color/escala/orientación de las opciones. */
    public static class Provider implements ParticleProvider<WaveParticleOptions> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(WaveParticleOptions options, ClientLevel level,
                                       double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new WaveParticle(level, x, y, z, this.sprites,
                    options.getColor(), options.getScale(), options.isGround());
        }
    }
}
