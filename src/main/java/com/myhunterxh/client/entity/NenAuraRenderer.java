package com.myhunterxh.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Dibuja el <b>aura de Nen 3D</b> (cono de llama de {@link NenAuraModel}) alrededor de cada jugador con
 * el aura activa, en {@link RenderLevelStageEvent} (así se tiene acceso directo a la entidad y su
 * capability, evitando el sistema de EntityRenderState de 1.21.4). Se tiñe del color del tipo de Nen; la
 * intensidad (anchura + opacidad) escala con la técnica: sutil en Ten, media en Ken/Ryu, fuerte en Ren.
 * NO sustituye a las partículas de aura: es una capa visual añadida (rollback = borrar esta clase).
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class NenAuraRenderer {

    private static final ResourceLocation TEXTURE = MyHunterXH.id("textures/entity/nen_aura.png");
    private static ModelPart auraModel; // se hornea perezosamente en el primer render

    private NenAuraRenderer() {}

    @SubscribeEvent
    public static void onRenderLevelStage(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        if (!com.myhunterxh.common.config.NenConfig.COMMON.enable3dModels.get()
                || !com.myhunterxh.common.config.NenConfig.COMMON.enable3dAura.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camPos = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        boolean drewAny = false;

        for (Player player : mc.level.players()) {
            INenCapability cap = player.getData(ModCapabilities.NEN);
            if (cap == null || !cap.isNenUnlocked() || !cap.isNenActivated()) continue;
            float intensity = switch (cap.getActiveTechnique()) {
                case REN, KEN -> 1.0F;
                case RYU -> 0.7F;
                case TEN -> 0.45F;
                default -> 0.0F;
            };
            if (intensity <= 0.0F) continue;
            // No dibujar el aura propia en 1ª persona (no estorba la vista).
            if (player == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            if (auraModel == null) auraModel = NenAuraModel.createLayer().bakeRoot();

            int rgb = cap.getNenType().getColor() & 0xFFFFFF;
            int alpha = (int) (110 * intensity);
            int color = (alpha << 24) | rgb;

            double px = Mth.lerp(partial, player.xOld, player.getX()) - camPos.x;
            double py = Mth.lerp(partial, player.yOld, player.getY()) - camPos.y;
            double pz = Mth.lerp(partial, player.zOld, player.getZ()) - camPos.z;
            float age = player.tickCount + partial;

            pose.pushPose();
            pose.translate(px, py, pz);
            pose.scale(-1.0F, -1.0F, 1.0F);   // orientación de modelo de entidad
            pose.translate(0.0F, -1.501F, 0.0F);
            float pulse = 1.0F + 0.05F * Mth.sin(age * 0.3F);
            pose.scale(intensity * pulse, 1.0F, intensity * pulse); // solo ancho; la altura la deja igual
            auraModel.yRot = age * 0.05F;     // giro lento del cono
            auraModel.render(pose, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
            pose.popPose();
            drewAny = true;
        }
        if (drewAny) buffers.endBatch(RenderType.entityTranslucentEmissive(TEXTURE));
    }
}
