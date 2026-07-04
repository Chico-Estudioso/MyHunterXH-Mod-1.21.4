package com.myhunterxh.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * Dibuja el <b>aura de Nen 3D</b> (cono de llama de {@link NenAuraModel}) alrededor del jugador cuando
 * tiene el aura activa, usando {@link RenderPlayerEvent.Post} (bus de juego) para tener acceso directo a
 * la entidad y su capability. Se tiñe del color del tipo de Nen; su intensidad (tamaño + opacidad) escala
 * con la técnica: sutil en Ten, media en Ken/Ryu, fuerte en Ren. NO sustituye a las partículas de aura:
 * es una capa visual añadida encima (rollback = borrar esta clase).
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class NenAuraRenderer {

    private static final ResourceLocation TEXTURE = MyHunterXH.id("textures/entity/nen_aura.png");
    private static ModelPart auraModel; // se hornea perezosamente en el primer render

    private NenAuraRenderer() {}

    @SubscribeEvent
    public static void onRenderPlayerPost(final RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        INenCapability cap = player.getData(ModCapabilities.NEN);
        if (cap == null || !cap.isNenUnlocked() || !cap.isNenActivated()) return;

        float intensity = switch (cap.getActiveTechnique()) {
            case REN, KEN -> 1.0F;
            case RYU -> 0.7F;
            case TEN -> 0.45F;
            default -> 0.0F;
        };
        if (intensity <= 0.0F) return;

        if (auraModel == null) auraModel = NenAuraModel.createLayer().bakeRoot();

        int rgb = cap.getNenType().getColor() & 0xFFFFFF;
        int alpha = (int) (110 * intensity);
        int color = (alpha << 24) | rgb;

        float age = player.tickCount + event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));

        pose.pushPose();
        // Pasar del espacio del evento (base de la entidad) al espacio de modelo humanoide.
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.501F, 0.0F);
        float pulse = 1.0F + 0.05F * Mth.sin(age * 0.3F);
        float s = intensity * pulse;
        pose.scale(s, 1.0F, s); // solo ensancha/estrecha; la altura la marca la técnica menos
        auraModel.yRot = age * 0.05F; // giro lento del cono
        auraModel.render(pose, vc, event.getPackedLight(), OverlayTexture.NO_OVERLAY, color);
        pose.popPose();
    }
}
