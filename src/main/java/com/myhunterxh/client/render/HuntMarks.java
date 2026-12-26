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

/** El símbolo sobre las presas que has marcado, del color de tu aura. Mientras la miras con Gyo se va llenando de abajo arriba. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class HuntMarks {

    private static final ResourceLocation SIGN = MyHunterXH.id("textures/gui/nen/hunt_mark.png");
    private static final float SIZE = 0.45F, FADE = 40.0F;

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
            float size = SIZE * (m.done ? 1.0F + 0.6F * Math.max(0.0F, 1.0F - age / 6.0F) + 0.04F * Mth.sin(now * 0.12F) : 1.0F);
            size *= Mth.clamp((float) cam.distanceTo(who.position()) / 14.0F, 1.0F, 2.5F);
            Vec3 at = who.getPosition(partial).add(0, who.getBbHeight() + 0.35 + size / 2, 0).subtract(cam);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(event.getCamera().rotation());
            pose.scale(size, -size, size);
            Matrix4f mat = pose.last().pose();
            if (m.done) {
                sign(buf, mat, 0.0F, NenUI.withAlpha(color, Math.round(255 * Mth.clamp(left / FADE, 0.2F, 1.0F))));
            } else {
                float full = Mth.clamp(age / m.ticks, 0.0F, 1.0F);
                sign(buf, mat, 0.0F, NenUI.withAlpha(color, 70));
                pose.translate(0, 0, 0.01);
                sign(buf, pose.last().pose(), 1.0F - full, NenUI.withAlpha(color, 255));
            }
            pose.popPose();
        }
        buffers.endBatch(RenderType.text(SIGN));
    }

    /** El dibujo desde {@code top} (0 = entero) hasta abajo, centrado. */
    private static void sign(VertexConsumer buf, Matrix4f mat, float top, int argb) {
        float y = top - 0.5F;
        buf.addVertex(mat, -0.5F, y, 0).setColor(argb).setUv(0, top).setLight(LightTexture.FULL_BRIGHT);
        buf.addVertex(mat, -0.5F, 0.5F, 0).setColor(argb).setUv(0, 1).setLight(LightTexture.FULL_BRIGHT);
        buf.addVertex(mat, 0.5F, 0.5F, 0).setColor(argb).setUv(1, 1).setLight(LightTexture.FULL_BRIGHT);
        buf.addVertex(mat, 0.5F, y, 0).setColor(argb).setUv(1, top).setLight(LightTexture.FULL_BRIGHT);
    }
}
