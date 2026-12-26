package com.myhunterxh.client.pose;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.render.NenRenderTypes;
import com.myhunterxh.nen.NenType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * La energía que se junta en un punto: núcleo blanco, halo del color del aura, hilos de luz que caen hacia dentro y un
 * detalle propio de cada tipo de Nen. Todo son láminas que miran a la cámara, así que vale igual para las dos vistas.
 */
public final class EnergyRenderer {

    private static final ResourceLocation GLOW = MyHunterXH.id("textures/effect/nen_glow.png");
    private static final ResourceLocation STREAK = MyHunterXH.id("textures/effect/nen_streak.png");
    private static final ResourceLocation RING = MyHunterXH.id("textures/effect/nen_ring.png");
    private static final ResourceLocation BOLT = MyHunterXH.id("textures/effect/nen_bolt.png");

    private static final int THREADS = 12;

    private EnergyRenderer() {}

    /** Punto, en el espacio de {@code pose}, de unas coordenadas en píxeles de la pieza actual. */
    public static Vector3f point(PoseStack pose, float px, float py, float pz) {
        return pose.last().pose().transformPosition(px / 16.0F, py / 16.0F, pz / 16.0F, new Vector3f());
    }

    /**
     * @param at     centro, en el mismo espacio en el que dibuja {@code buffers}
     * @param camera giro que orienta una lámina hacia la cámara
     * @param scale  1 = un puño del jugador en el mundo
     */
    public static void draw(MultiBufferSource buffers, Vector3f at, Quaternionf camera, float scale, CastPoses.Frame f) {
        float e = f.energy();
        if (e <= 0.01F && f.flash() <= 0.0F) return;
        PoseStack pose = new PoseStack();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(camera);
        pose.scale(scale, scale, scale);

        int rgb = f.color() & 0xFFFFFF, pale = lighten(rgb, 0.55F);
        float age = f.age(), pulse = 1.0F + 0.10F * Mth.sin(age * (0.5F + 0.6F * e));
        float full = f.sinceFull() >= 0.0F ? 1.0F : 0.0F;

        // Halo: dos capas que laten a destiempo.
        quad(buffers, GLOW, pose, 0, 0, (0.30F + 0.62F * e) * pulse, 0, rgb, 0.35F + 0.35F * e);
        quad(buffers, GLOW, pose, 0, 0, (0.18F + 0.34F * e) * (2.0F - pulse), 0, rgb, 0.55F + 0.35F * e);

        // Rayos que giran despacio, cada vez más largos.
        int rays = 3 + (int) (e * 4);
        for (int i = 0; i < rays; i++) {
            float a = i * Mth.TWO_PI / rays + age * 0.045F * (i % 2 == 0 ? 1 : -1);
            float len = (0.22F + 0.50F * e) * (0.75F + 0.25F * Mth.sin(age * 0.35F + i * 1.9F));
            strip(buffers, STREAK, pose, 0, 0, a, len, 0.05F + 0.05F * e, pale, 0.30F + 0.45F * e);
        }

        // Hilos de aura que caen al centro desde fuera.
        if (f.phase() != com.myhunterxh.network.CastPosePacket.Phase.RELEASE) {
            float reach = 0.55F + 0.45F * e;
            for (int i = 0; i < THREADS; i++) {
                float life = frac(age * (0.035F + 0.03F * e) + i * 0.6180F);
                float seed = i * 2.399F + Mth.floor(age * (0.035F + 0.03F * e) + i * 0.6180F) * 1.7F;
                float r = reach * (1.0F - life) * (1.0F - life);
                float ang = seed + life * 1.3F;
                float x = Mth.cos(ang) * r, y = Mth.sin(ang) * r;
                float alpha = Math.min(1.0F, life * 4.0F) * (0.35F + 0.55F * e);
                strip(buffers, STREAK, pose, x, y, ang + 0.35F, 0.06F + 0.14F * (1.0F - life), 0.028F, pale, alpha);
            }
        }

        accent(buffers, pose, f.type(), rgb, pale, e, age);

        // Al llegar al máximo, una onda, y el núcleo se queda vibrando.
        if (full > 0.0F && f.sinceFull() < 9.0F) {
            float k = f.sinceFull() / 9.0F;
            quad(buffers, RING, pose, 0, 0, 0.25F + 1.05F * k, 0, pale, 0.9F * (1.0F - k));
        }
        if (f.flash() > 0.0F) {
            float k = 1.0F - f.flash();
            quad(buffers, GLOW, pose, 0, 0, 0.5F + 0.9F * k, 0, pale, f.flash());
            quad(buffers, RING, pose, 0, 0, 0.2F + 1.6F * k, 0, rgb, f.flash());
        }

        // Núcleo, encima de todo.
        float core = (0.07F + 0.17F * e) * (1.0F + 0.14F * full * Mth.sin(age * 1.7F));
        quad(buffers, GLOW, pose, 0, 0, core * 1.7F, 0, pale, 0.95F);
        quad(buffers, GLOW, pose, 0, 0, core, 0, 0xFFFFFF, 1.0F);
    }

    /** El aura que va dejando la palma en el arma: del punto {@code from} al {@code to}, los dos en el espacio de {@code buffers}. */
    public static void blade(MultiBufferSource buffers, Vector3f from, Vector3f to, Quaternionf camera, float scale, CastPoses.Frame f, float alpha) {
        int rgb = f.color() & 0xFFFFFF, pale = lighten(rgb, 0.55F), n = 9;
        for (int i = 0; i <= n; i++) {
            Vector3f at = new Vector3f(from).lerp(to, i / (float) n);
            float beat = 0.85F + 0.15F * Mth.sin(f.age() * 0.7F - i * 0.8F);
            PoseStack pose = new PoseStack();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(camera);
            pose.scale(scale, scale, scale);
            quad(buffers, GLOW, pose, 0, 0, 0.20F * beat, 0, rgb, 0.55F * alpha);
            quad(buffers, GLOW, pose, 0, 0, 0.09F * beat, 0, pale, 0.85F * alpha);
        }
    }

    /** El sello de cada tipo. */
    private static void accent(MultiBufferSource buffers, PoseStack pose, NenType type, int rgb, int pale, float e, float age) {
        float r = 0.22F + 0.34F * e;
        switch (type) {
            case ENHANCER -> { // presión: anillos que se cierran sobre el puño
                for (int i = 0; i < 2; i++) {
                    float k = frac(age * 0.07F + i * 0.5F);
                    quad(buffers, RING, pose, 0, 0, (0.15F + r * 1.5F) * (1.0F - k), 0, rgb, k * (0.25F + 0.6F * e));
                }
            }
            case TRANSMUTER -> { // chispazos quebrados que cambian cada dos ticks
                int step = Mth.floor(age / 2.0F), n = 2 + (int) (e * 4);
                for (int i = 0; i < n; i++) {
                    float a = hash(step * 31 + i) * Mth.TWO_PI;
                    strip(buffers, BOLT, pose, Mth.cos(a) * r * 0.45F, Mth.sin(a) * r * 0.45F, a,
                            r * (0.6F + 0.7F * hash(step * 17 + i)), 0.10F + 0.06F * e, pale, 0.5F + 0.5F * e);
                }
            }
            case EMITTER -> { // esferas pequeñas en órbita
                int n = 2 + (int) (e * 3);
                for (int i = 0; i < n; i++) {
                    float a = age * 0.16F + i * Mth.TWO_PI / n;
                    float x = Mth.cos(a) * r * 1.25F, y = Mth.sin(a) * r * 0.55F;
                    quad(buffers, GLOW, pose, x, y, 0.07F + 0.05F * e, 0, pale, 0.9F);
                }
            }
            case CONJURER -> { // un cuadrado que se dibuja girando: algo toma forma
                for (int k = 0; k < 2; k++) {
                    float spin = age * (k == 0 ? 0.06F : -0.09F), s = r * (k == 0 ? 1.15F : 0.75F);
                    for (int i = 0; i < 4; i++) {
                        float a = spin + i * Mth.HALF_PI;
                        strip(buffers, STREAK, pose, Mth.cos(a) * s, Mth.sin(a) * s, a + Mth.HALF_PI, s, 0.035F, pale,
                                0.35F + 0.5F * e);
                    }
                }
            }
            case MANIPULATOR -> { // hilos tensos que salen hacia los lados
                for (int i = 0; i < 6; i++) {
                    float a = i * Mth.TWO_PI / 6 + Mth.sin(age * 0.08F + i) * 0.35F;
                    float len = r * (1.3F + 0.35F * Mth.sin(age * 0.21F + i * 2.0F));
                    strip(buffers, STREAK, pose, Mth.cos(a) * len * 0.6F, Mth.sin(a) * len * 0.6F, a, len * 0.6F, 0.018F,
                            pale, 0.4F + 0.5F * e);
                }
            }
            case SPECIALIST -> { // espiral
                for (int i = 0; i < 10; i++) {
                    float k = i / 10.0F, a = age * 0.12F + k * Mth.TWO_PI * 1.5F;
                    quad(buffers, GLOW, pose, Mth.cos(a) * r * 1.4F * k, Mth.sin(a) * r * 1.4F * k,
                            0.05F + 0.05F * (1.0F - k), 0, i % 2 == 0 ? pale : rgb, 0.35F + 0.5F * e);
                }
            }
            default -> { }
        }
    }

    /** Anillo tumbado en el suelo a los pies, con {@code pose} colocada a ras de suelo y sin girar. */
    public static void ground(MultiBufferSource buffers, PoseStack pose, CastPoses.Frame f) {
        float e = f.energy();
        if (e < 0.3F) return;
        float k = (e - 0.3F) / 0.7F, age = f.age();
        VertexConsumer vc = buffers.getBuffer(NenRenderTypes.energy(RING));
        for (int i = 0; i < 2; i++) {
            float phase = frac(age * 0.045F + i * 0.5F), size = 0.45F + 1.1F * phase;
            int argb = argb(f.color(), k * 0.6F * (1.0F - phase));
            Matrix4f m = pose.last().pose();
            vertex(vc, m, -size, 0.02F, -size, 0, 0, argb);
            vertex(vc, m, -size, 0.02F, size, 0, 1, argb);
            vertex(vc, m, size, 0.02F, size, 1, 1, argb);
            vertex(vc, m, size, 0.02F, -size, 1, 0, argb);
        }
    }

    // ── Láminas ───────────────────────────────────────────────────────────────

    private static void quad(MultiBufferSource buffers, ResourceLocation tex, PoseStack pose, float x, float y,
                             float half, float angle, int rgb, float alpha) {
        lamina(buffers, tex, pose, x, y, angle, half, half, rgb, alpha);
    }

    /** Lámina alargada: {@code half} a lo largo de {@code angle} y {@code thick} a lo ancho. */
    private static void strip(MultiBufferSource buffers, ResourceLocation tex, PoseStack pose, float x, float y,
                              float angle, float half, float thick, int rgb, float alpha) {
        lamina(buffers, tex, pose, x, y, angle, half, thick, rgb, alpha);
    }

    private static void lamina(MultiBufferSource buffers, ResourceLocation tex, PoseStack pose, float x, float y,
                               float angle, float hx, float hy, int rgb, float alpha) {
        if (alpha <= 0.004F || hx <= 0.0F) return;
        VertexConsumer vc = buffers.getBuffer(NenRenderTypes.energy(tex));
        Matrix4f m = pose.last().pose();
        int c = argb(rgb, alpha);
        float cos = Mth.cos(angle), sin = Mth.sin(angle);
        corner(vc, m, x, y, cos, sin, -hx, -hy, 0, 1, c);
        corner(vc, m, x, y, cos, sin, hx, -hy, 1, 1, c);
        corner(vc, m, x, y, cos, sin, hx, hy, 1, 0, c);
        corner(vc, m, x, y, cos, sin, -hx, hy, 0, 0, c);
    }

    private static void corner(VertexConsumer vc, Matrix4f m, float x, float y, float cos, float sin, float dx, float dy,
                               float u, float v, int argb) {
        vertex(vc, m, x + dx * cos - dy * sin, y + dx * sin + dy * cos, 0.0F, u, v, argb);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v, int argb) {
        vc.addVertex(m, x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 1.0F, 0.0F);
    }

    private static int argb(int rgb, float alpha) {
        return Mth.clamp((int) (alpha * 255.0F), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    private static int lighten(int rgb, float k) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        return (int) (r + (255 - r) * k) << 16 | (int) (g + (255 - g) * k) << 8 | (int) (b + (255 - b) * k);
    }

    private static float frac(float v) { return v - Mth.floor(v); }

    private static float hash(int n) {
        n = (n << 13) ^ n;
        return ((n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff) / (float) 0x7fffffff;
    }
}
