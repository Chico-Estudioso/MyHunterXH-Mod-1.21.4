package com.myhunterxh.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Capa de render que dibuja el <b>aura de Nen 3D</b> (cono de llama de {@link NenAuraModel}) alrededor
 * del jugador cuando tiene el aura activa. Se tiñe del color del tipo de Nen y su intensidad (tamaño +
 * opacidad) escala con la técnica: sutil en Ten, media en Ken/Ryu, fuerte en Ren. NO sustituye a las
 * partículas de aura (que siguen emitiéndose): es una capa visual añadida encima.
 */
public class NenAuraLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final ResourceLocation TEXTURE = MyHunterXH.id("textures/entity/nen_aura.png");
    private final ModelPart aura;

    public NenAuraLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        this.aura = NenAuraModel.createLayer().bakeRoot();
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        INenCapability cap = player.getData(ModCapabilities.NEN);
        if (cap == null || !cap.isNenUnlocked() || !cap.isNenActivated()) return;

        float intensity = switch (cap.getActiveTechnique()) {
            case REN, KEN -> 1.0F;
            case RYU -> 0.7F;
            case TEN -> 0.45F;
            default -> 0.0F;
        };
        if (intensity <= 0.0F) return;

        int rgb = cap.getNenType().getColor() & 0xFFFFFF;
        int alpha = (int) (110 * intensity);
        int color = (alpha << 24) | rgb;

        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        poseStack.pushPose();
        float pulse = 1.0F + 0.05F * Mth.sin(ageInTicks * 0.3F);
        float s = intensity * pulse;
        poseStack.scale(s, s, s);
        this.aura.yRot = ageInTicks * 0.05F; // giro lento del cono
        this.aura.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, color);
        poseStack.popPose();
    }
}
