package com.myhunterxh.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.PreyMarkPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/** El símbolo sobre las presas que has marcado, del color de tu aura. Mientras le aguantas la mirada con Gyo, un círculo se va cerrando a su alrededor. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class HuntMarks {

    private static final ResourceLocation SIGN = MyHunterXH.id("textures/gui/nen/hunt_mark.png");
    private static final float SIZE = 0.45F, FADE = 40.0F;
    /** El círculo: por dentro, por fuera y en cuántos trozos. */
    private static final float INNER = 0.68F, OUTER = 0.86F;
    private static final int PARTS = 48;
    /** Un punto del dibujo que es todo blanco: con él se pinta el círculo. */
    private static final float WHITE_U = 6.5F / 19, WHITE_V = 1.5F / 19;

    private record Mark(long from, int ticks, boolean done) {}

    private static final Map<Integer, Mark> LIVE = new HashMap<>();

    private HuntMarks() {}

    public static void receive(PreyMarkPacket p) {
        Minecraft mc = Minecraft.getInstance();
        Mark was = LIVE.get(p.entityId());
        if (p.ticks() > 0 && mc.level != null) LIVE.put(p.entityId(), new Mark(mc.level.getGameTime(), p.ticks(), p.done()));
        else if (was != null && was.done == p.done()) LIVE.remove(p.entityId()); // dejar de mirarla no quita la marca
    }

    @SubscribeEvent
    public static void onRenderLevelStage(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || LIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            LIVE.clear();
            return;
        }
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false), now = mc.level.getGameTime() + partial;
        LIVE.entrySet().removeIf(e -> now - e.getValue().from > e.getValue().ticks + (e.getValue().done ? 0 : 20) || now < e.getValue().from - 20
                || mc.level.getEntity(e.getKey()) == null || !mc.level.getEntity(e.getKey()).isAlive());
        if (LIVE.isEmpty()) return;
        INenCapability cap = ClientNenData.localPlayer();
        int color = NenUI.lerp(0xFF000000 | (cap == null ? 0xFFFFFF : cap.auraColor()), 0xFFFFFFFF, 0.25F);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer buf = buffers.getBuffer(RenderType.text(SIGN));
        for (Map.Entry<Integer, Mark> live : LIVE.entrySet()) {
            Entity who = mc.level.getEntity(live.getKey());
            Mark m = live.getValue();
            if (who == null) continue;
            float age = now - m.from, left = m.ticks - age;
            // Al quedar marcada da un golpe; después solo respira. Lejos crece un poco, para que se siga distinguiendo.
            float hit = m.done ? Math.max(0.0F, 1.0F - age / 8.0F) : 0.0F;
            float size = SIZE * (m.done ? 1.0F + 0.5F * hit + 0.04F * Mth.sin(now * 0.12F) : 1.0F);
            size *= Mth.clamp((float) cam.distanceTo(who.position()) / 14.0F, 1.0F, 2.5F);
            Vec3 at = who.getPosition(partial).add(0, who.getBbHeight() + 0.35 + size * (m.done ? 0.5F : OUTER), 0).subtract(cam);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(event.getCamera().rotation());
            pose.scale(size, -size, size);
            Matrix4f mat = pose.last().pose();
            if (m.done) {
                sign(buf, mat, NenUI.withAlpha(color, Math.round(255 * Mth.clamp(left / FADE, 0.2F, 1.0F))));
                if (hit > 0) ring(buf, mat, 1.0F, 1.0F + 0.5F * (1.0F - hit), NenUI.withAlpha(color, Math.round(255 * hit))); // se cierra y se abre hacia fuera
            } else {
                float full = Mth.clamp(age / m.ticks, 0.0F, 1.0F);
                sign(buf, mat, NenUI.withAlpha(color, 60 + Math.round(120 * full)));
                ring(buf, mat, 1.0F, 1.0F, 0x90100C16);
                pose.translate(0, 0, 0.01);
                ring(buf, pose.last().pose(), full, 1.0F, NenUI.withAlpha(color, 255));
            }
            pose.popPose();
        }
        buffers.endBatch(RenderType.text(SIGN));
    }

    /** El dibujo, centrado. */
    private static void sign(VertexConsumer buf, Matrix4f mat, int argb) {
        point(buf, mat, -0.5F, -0.5F, argb, 0, 0);
        point(buf, mat, -0.5F, 0.5F, argb, 0, 1);
        point(buf, mat, 0.5F, 0.5F, argb, 1, 1);
        point(buf, mat, 0.5F, -0.5F, argb, 1, 0);
    }

    /** El círculo, cerrado hasta {@code full} (de 0 a 1). Empieza arriba y va como las agujas del reloj. */
    private static void ring(VertexConsumer buf, Matrix4f mat, float full, float scale, int argb) {
        int n = Math.round(PARTS * full);
        for (int i = 0; i < n; i++) {
            float a = Mth.TWO_PI * i / PARTS, b = Mth.TWO_PI * (i + 1) / PARTS;
            edge(buf, mat, a, OUTER * scale, argb);
            edge(buf, mat, a, INNER * scale, argb);
            edge(buf, mat, b, INNER * scale, argb);
            edge(buf, mat, b, OUTER * scale, argb);
        }
    }

    private static void edge(VertexConsumer buf, Matrix4f mat, float angle, float r, int argb) {
        point(buf, mat, r * Mth.sin(angle), -r * Mth.cos(angle), argb, WHITE_U, WHITE_V);
    }

    private static void point(VertexConsumer buf, Matrix4f mat, float x, float y, int argb, float u, float v) {
        buf.addVertex(mat, x, y, 0).setColor(argb).setUv(u, v).setLight(LightTexture.FULL_BRIGHT);
    }
}
