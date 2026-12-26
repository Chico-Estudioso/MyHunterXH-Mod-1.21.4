package com.myhunterxh.client.fusion;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.network.FusionFxPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Siluetas de color: dónde va a estar cada uno, y adónde se vuelve con un paso atrás. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class Ghosts {

    private static final ResourceLocation BLANK = MyHunterXH.id("textures/gui/fusion/blank.png");
    private static final int THEM = 0x9ACBFF, ME = 0xFFF2B0;

    private Ghosts() {}

    @SubscribeEvent
    public static void onStage(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Vec3 back = ClientFusion.back(), eye = event.getCamera().getPosition();
        if (back == null && ClientFusion.ghosts().isEmpty()) return;
        MultiBufferSource.BufferSource out = mc.renderBuffers().bufferSource();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (FusionFxPacket.Spot s : ClientFusion.ghosts()) {
            Entity e = mc.level.getEntity(s.entity());
            if (e != null) draw(mc, e, s.at().subtract(eye), partial, event.getPoseStack(), out, THEM);
        }
        if (back != null && back.distanceTo(mc.player.position()) > 1.2) draw(mc, mc.player, back.subtract(eye), partial, event.getPoseStack(), out, ME);
        out.endBatch(RenderType.entityTranslucent(BLANK));
    }

    private static void draw(Minecraft mc, Entity e, Vec3 at, float partial, PoseStack pose, MultiBufferSource.BufferSource out, int color) {
        VertexConsumer flat = out.getBuffer(RenderType.entityTranslucent(BLANK));
        // Lo que no sea cuerpo (nombre, sombra, brillos) no se dibuja.
        mc.getEntityRenderDispatcher().render(e, at.x, at.y, at.z, e.getViewYRot(partial), partial, pose,
                type -> type.format() == DefaultVertexFormat.NEW_ENTITY ? new Flat(flat, color) : Nothing.IT, LightTexture.FULL_BRIGHT);
    }

    /** Pinta cualquier cuerpo de un solo color, medio transparente. */
    private record Flat(VertexConsumer to, int color) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }

        @Override public VertexConsumer setColor(int r, int g, int b, int a) {
            to.setColor(color >> 16 & 255, color >> 8 & 255, color & 255, 84);
            return this;
        }

        @Override public VertexConsumer setUv(float u, float v) {
            to.setUv(0.5F, 0.5F);
            return this;
        }

        @Override public VertexConsumer setUv1(int u, int v) {
            to.setUv1(0, 10);
            return this;
        }

        @Override public VertexConsumer setUv2(int u, int v) {
            to.setUv2(LightTexture.FULL_BRIGHT & 0xFFFF, LightTexture.FULL_BRIGHT >> 16);
            return this;
        }

        @Override public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(0, 1, 0);
            return this;
        }
    }

    private enum Nothing implements VertexConsumer {
        IT;

        @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
    }
}
