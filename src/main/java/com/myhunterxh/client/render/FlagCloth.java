package com.myhunterxh.client.render;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.myhunterxh.company.Flag;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/** La tela de un estandarte con el dibujo de un clan, donde Minecraft no la dibuja: plantada en el suelo, en un plano o en una pantalla. */
public final class FlagCloth {

    private static ModelPart cloth, bar;

    private FlagCloth() {}

    private static void bake() {
        if (cloth != null) return;
        ModelPart all = Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.BANNER);
        cloth = all.getChild("flag");
        bar = all.getChild("bar");
    }

    /** Colgada del origen de {@code pose}, con su medida de siempre (20 por 40 píxeles). {@code sway}: por dónde va el viento, de 0 a 1. */
    static void hang(PoseStack pose, MultiBufferSource buffers, int light, int overlay, Flag flag, float sway) {
        bake();
        cloth.y = 0;
        cloth.xRot = (-0.0125F + 0.01F * Mth.cos(Mth.TWO_PI * sway)) * Mth.PI;
        BannerRenderer.renderPatterns(pose, buffers, light, overlay, cloth, ModelBakery.BANNER_BASE, true, flag.base(), flag.patterns());
    }

    /** Como los que van en la pared, con la esquina de su bloque en el origen de {@code pose}. */
    static void wall(PoseStack pose, MultiBufferSource buffers, Direction face, Flag flag) {
        bake();
        pose.pushPose();
        pose.translate(0.5F, -1.0F / 6.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-face.toYRot()));
        pose.translate(0.0F, -0.3125F, -0.4375F);
        pose.scale(2 / 3.0F, -2 / 3.0F, -2 / 3.0F);
        bar.render(pose, ModelBakery.BANNER_BASE.buffer(buffers, RenderType::entitySolid), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.translate(0.0F, -2.0F, 0.0F);
        hang(pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, flag, 0.25F);
        pose.popPose();
    }

    /** En una pantalla, ondeando: centrada en {@code cx}, colgada de {@code y} y con {@code h} píxeles de alto (la mitad de ancho). */
    public static void inScreen(GuiGraphics g, Flag flag, float cx, float y, float h) {
        g.flush();
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, y, 150);
        pose.scale(h / 2.5F, h / 2.5F, -h / 2.5F);
        float time = Util.getMillis() % 5_000 / 5_000.0F;
        pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(Mth.TWO_PI * time) * 14));
        Lighting.setupForFlatItems();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        hang(pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, flag, time);
        buffers.endBatch();
        Lighting.setupFor3DItems();
        pose.popPose();
    }
}
