package com.myhunterxh.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.dimension.Nameless;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** El haz de luz de la grieta más cercana. Si queda más lejos de lo que se dibuja, se acerca y se estrecha: siempre se ve hacia dónde está. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class RiftBeams {

    private static final int COLOR = 0xB95AFF, CORE = 0xF2DCFF;
    private static final float TALL = 220;

    private RiftBeams() {}

    @SubscribeEvent
    public static void onRenderLevelStage(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !Nameless.isHere(mc.level)) return;
        CompoundTag at = ClientNenData.nameless().getCompound("near");
        if (at.isEmpty()) return;
        Vec3 cam = event.getCamera().getPosition();
        double dx = at.getInt("x") + 0.5 - cam.x, dz = at.getInt("z") + 0.5 - cam.z, far = Math.hypot(dx, dz);
        if (far < 0.1) return;
        double most = Math.max(48, mc.options.getEffectiveRenderDistance() * 16 * 0.75), shown = Math.min(far, most);
        float scale = (float) (shown / far), time = (mc.level.getGameTime() % 24_000 + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) * 0.05F;
        // Lejos no se vería de fino que es: nunca menos de un ancho.
        // Y de cerca se afina y se apaga: la prueba se pelea ahí mismo y taparía la mitad de la pantalla.
        float near = (float) Math.clamp((far - 6) / 20, 0, 1), thin = 0.3F + 0.7F * near, light = 0.4F + 0.6F * near;
        float wide = Math.max(0.55F * scale, (float) shown * 0.006F) * thin, base = (float) (at.getInt("y") - cam.y) * scale, tall = Math.max(TALL * scale, 60);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(dx * scale, base, dz * scale);
        pose.mulPose(com.mojang.math.Axis.YP.rotation(time * 0.4F));
        float pulse = (0.85F + 0.15F * (float) Math.sin(time * 2)) * light;
        prism(vc, pose.last(), wide * 2.4F, tall, COLOR, (int) (46 * pulse));
        prism(vc, pose.last(), wide * 1.2F, tall, COLOR, (int) (90 * pulse));
        prism(vc, pose.last(), wide * 0.45F, tall, CORE, (int) (190 * pulse));
        pose.popPose();
        buffers.endBatch(RenderType.lightning());
    }

    /** Cuatro caras que se apagan hacia arriba. Por las dos caras: se puede estar dentro. */
    private static void prism(VertexConsumer vc, PoseStack.Pose pose, float r, float tall, int rgb, int alpha) {
        float[][] c = {{-r, -r}, {r, -r}, {r, r}, {-r, r}};
        for (int i = 0; i < 4; i++) {
            float[] a = c[i], b = c[(i + 1) % 4];
            for (int side = 0; side < 2; side++) {
                float[] p = side == 0 ? a : b, q = side == 0 ? b : a;
                point(vc, pose, p[0], 0, p[1], rgb, alpha);
                point(vc, pose, q[0], 0, q[1], rgb, alpha);
                point(vc, pose, q[0], tall, q[1], rgb, 0);
                point(vc, pose, p[0], tall, p[1], rgb, 0);
            }
        }
    }

    private static void point(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, int rgb, int alpha) {
        vc.addVertex(pose, x, y, z).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha);
    }
}
