package com.myhunterxh.client.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.GroupAuraPacket;
import com.myhunterxh.network.GroupAuraPacket.Group;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.List;

/**
 * El aura de un grupo, vista con el Gyo: una corona de llamas alrededor de todos ellos y encima lo que te espera. Se ve a través de la piedra y
 * nunca se queda en nada de lejos. El color es el mismo que sale al leer a una sola persona.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class GroupAuraRenderer {

    /** El servidor manda uno por segundo: pasado esto, ya no vale. */
    private static final int STALE = 30;
    private static final int FLAMES = 30, RISE = 4;

    private static List<Group> groups = List.of();
    private static long from, last;

    private GroupAuraRenderer() {}

    public static void receive(GroupAuraPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        if (groups.isEmpty() || now - last > STALE || now < last) from = now;
        groups = p.groups();
        last = now;
    }

    /** Los que se están viendo ahora. */
    public static List<Group> seen() {
        Minecraft mc = Minecraft.getInstance();
        INenCapability cap = ClientNenData.localPlayer();
        if (mc.level == null || cap == null || cap.getGyoActiveTicks() <= 0) return List.of();
        long age = mc.level.getGameTime() - last;
        return age > STALE || age < 0 ? List.of() : groups;
    }

    @SubscribeEvent
    public static void onRenderLevelStage(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        List<Group> now = seen();
        if (now.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        float time = mc.level.getGameTime() % 24_000 + mc.getTimer().getGameTimeDeltaPartialTick(false);
        float grown = Mth.clamp((mc.level.getGameTime() - from) / 12.0F, 0.05F, 1.0F);
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        BufferBuilder buf = Tesselator.getInstance().begin(NenRenderTypes.AURA_THROUGH.mode(), NenRenderTypes.AURA_THROUGH.format());
        for (Group g : now) crown(buf, pose, g, cam, time, grown);
        MeshData mesh = buf.build();
        if (mesh != null) NenRenderTypes.AURA_THROUGH.draw(mesh);
        try (ByteBufferBuilder bytes = new ByteBufferBuilder(1536)) {
            MultiBufferSource.BufferSource text = MultiBufferSource.immediate(bytes);
            for (Group g : now) label(mc, text, pose, camera, g, cam);
            text.endBatch();
        }
    }

    private static float tall(Group g) { return 5.0F + Math.min(5.0F, g.count() * 0.45F); }

    private static void crown(BufferBuilder buf, PoseStack pose, Group g, Vec3 cam, float time, float grown) {
        pose.pushPose();
        pose.translate(g.x() - cam.x, g.y() - cam.y, g.z() - cam.z);
        Matrix4f mat = pose.last().pose();
        int color = g.verdict().getColor(), core = lighter(color);
        float dx = (float) (cam.x - g.x()), dz = (float) (cam.z - g.z()), far = Mth.sqrt(dx * dx + dz * dz);
        // De cerca no tapa a quien tienes delante; de lejos se ensancha para que se siga viendo.
        float light = Mth.clamp((far - 4) / 18, 0.25F, 1.0F) * grown, wide = Mth.clamp(far / 40, 1.0F, 2.2F), high = tall(g) * wide * grown;
        for (int i = 0; i < FLAMES; i++) {
            float a = Mth.TWO_PI * i / FLAMES + time * 0.004F, wave = 0.5F + 0.5F * Mth.sin(time * (0.11F + i % 5 * 0.017F) + i * 2.1F);
            float x = Mth.cos(a) * g.radius(), z = Mth.sin(a) * g.radius();
            float h = high * (0.45F + 0.55F * wave) * (0.75F + 0.25F * (i * 7 % 4) / 3.0F), w = (0.55F + 0.35F * wave) * Math.max(1.0F, g.radius() / 6) * wide;
            flame(buf, mat, x, z, dx, dz, w, h, time * 0.09F + i * 1.7F, color, (int) (105 * light));
            flame(buf, mat, x, z, dx, dz, w * 0.45F, h * 0.72F, time * 0.09F + i * 1.7F, core, (int) (120 * light));
        }
        // Y todos juntos, una sola columna.
        flame(buf, mat, 0, 0, dx, dz, g.radius() * 0.8F, high * 1.9F, time * 0.05F, color, (int) (60 * light));
        flame(buf, mat, 0, 0, dx, dz, g.radius() * 0.32F, high * 1.7F, time * 0.05F + 1, core, (int) (60 * light));
        pose.popPose();
    }

    /** Una llama que mira siempre a la cámara: ancha abajo, se cimbrea y se apaga en la punta. */
    private static void flame(BufferBuilder buf, Matrix4f mat, float x, float z, float dx, float dz, float w, float h, float phase, int rgb, int alpha) {
        float ex = dx - x, ez = dz - z, len = Math.max(0.01F, Mth.sqrt(ex * ex + ez * ez)), sx = -ez / len, sz = ex / len;
        for (int i = 0; i < RISE; i++) {
            float t0 = i / (float) RISE, t1 = (i + 1) / (float) RISE;
            float w0 = w * Mth.sqrt(1 - t0), w1 = w * Mth.sqrt(1 - t1), o0 = Mth.sin(phase + t0 * 3) * w * 0.5F * t0, o1 = Mth.sin(phase + t1 * 3) * w * 0.5F * t1;
            int a0 = (int) (alpha * (1 - t0)), a1 = (int) (alpha * (1 - t1));
            // Dos mitades, para que se apague también hacia los lados.
            for (int s = -1; s <= 1; s += 2) {
                point(buf, mat, x + sx * o0, h * t0, z + sz * o0, rgb, a0);
                point(buf, mat, x + sx * (o0 + s * w0), h * t0, z + sz * (o0 + s * w0), rgb, 0);
                point(buf, mat, x + sx * (o1 + s * w1), h * t1, z + sz * (o1 + s * w1), rgb, 0);
                point(buf, mat, x + sx * o1, h * t1, z + sz * o1, rgb, a1);
            }
        }
    }

    private static void point(BufferBuilder buf, Matrix4f mat, float x, float y, float z, int rgb, int alpha) {
        buf.addVertex(mat, x, y, z).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha);
    }

    private static int lighter(int rgb) {
        int out = 0;
        for (int s = 16; s >= 0; s -= 8) out |= ((rgb >> s & 255) + 255) / 2 << s;
        return out;
    }

    /** Encima, el veredicto, cuántos son y el nivel de quien más tiene. Del mismo tamaño en pantalla esté donde esté. */
    private static void label(Minecraft mc, MultiBufferSource buffers, PoseStack pose, Camera camera, Group g, Vec3 cam) {
        Vec3 at = new Vec3(g.x(), g.y() + tall(g) + 1.5, g.z()).subtract(cam);
        float far = (float) at.length();
        if (far < 6) return;
        float size = 0.0032F * Math.min(far, 120);
        Component what = Component.translatable(g.verdict().key());
        Component text = g.level() > 0 ? Component.translatable("squad.myhunterxh.reading_level", what, g.count(), g.level()) : Component.translatable("squad.myhunterxh.reading", what, g.count());
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(camera.rotation());
        pose.scale(size, -size, size);
        mc.font.drawInBatch(text, -mc.font.width(text) / 2.0F, 0, g.verdict().getColor(), false, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0x70000000, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
