package com.myhunterxh.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.InSight;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.in.InHandler;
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

/** Con el In preparado, un ojo abierto encima de cada uno que lo descubriría: se sabe antes de gastarlo. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class WatcherEyes {

    private static final ResourceLocation EYES = MyHunterXH.id("textures/gui/nen/eyes.png");

    private WatcherEyes() {}

    @SubscribeEvent
    public static void onRenderLevelStage(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || InSight.watchers().isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        INenCapability cap = ClientNenData.localPlayer();
        if (mc.level == null || cap == null || !InHandler.isReady(cap)) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false), time = mc.level.getGameTime() + partial;
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.text(EYES);
        VertexConsumer vc = buffers.getBuffer(type);
        for (int id : InSight.watchers()) {
            Entity e = mc.level.getEntity(id);
            if (e == null || !e.isAlive()) continue;
            Vec3 at = e.getPosition(partial).add(0, e.getBbHeight() + 0.75 + 0.04 * Mth.sin(time * 0.15F), 0).subtract(cam);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(event.getCamera().rotation());
            quad(vc, pose.last(), 0.40F, 0.225F);
            pose.popPose();
        }
        buffers.endBatch(type);
    }

    /** La mitad de abajo de la imagen es el ojo abierto. */
    private static void quad(VertexConsumer vc, PoseStack.Pose pose, float w, float h) {
        corner(vc, pose, -w, h, 0, 0.5F);
        corner(vc, pose, -w, -h, 0, 1);
        corner(vc, pose, w, -h, 1, 1);
        corner(vc, pose, w, h, 1, 0.5F);
        // Por detrás también, que la cámara puede estar al otro lado.
        corner(vc, pose, w, h, 1, 0.5F);
        corner(vc, pose, w, -h, 1, 1);
        corner(vc, pose, -w, -h, 0, 1);
        corner(vc, pose, -w, h, 0, 0.5F);
    }

    private static void corner(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float u, float v) {
        vc.addVertex(pose, x, y, 0).setColor(0xFFFFFFFF).setUv(u, v).setLight(LightTexture.FULL_BRIGHT);
    }
}
