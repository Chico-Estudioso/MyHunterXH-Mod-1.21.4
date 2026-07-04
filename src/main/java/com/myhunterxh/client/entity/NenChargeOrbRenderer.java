package com.myhunterxh.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.NenCombatBar;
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
 * <b>Orbe de carga en la mano</b>: mientras el jugador local <b>carga o canaliza</b> una técnica, dibuja
 * un orbe de aura 3D (la gema del proyectil) delante de él, a la altura de las manos, que <b>crece y se
 * intensifica</b> con el progreso de carga y va tintado del color de su tipo de Nen. Al soltar/lanzar,
 * desaparece (y sale el proyectil, que ya tiene su propio orbe). Es un añadido visual: las partículas de
 * concentración actuales se mantienen. Rollback = borrar esta clase.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class NenChargeOrbRenderer {

    private static final ResourceLocation TEXTURE = MyHunterXH.id("textures/entity/nen_orb.png");
    private static ModelPart orb; // se hornea perezosamente

    private NenChargeOrbRenderer() {}

    @SubscribeEvent
    public static void onRenderLevelStage(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        if (!com.myhunterxh.common.config.NenConfig.COMMON.enable3dModels.get()
                || !com.myhunterxh.common.config.NenConfig.COMMON.enable3dChargeOrb.get()) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) return;

        float progress = NenCombatBar.isCharging() ? NenCombatBar.chargePct()
                : NenCombatBar.isCasting() ? NenCombatBar.castPct() : 0.0F;
        if (progress <= 0.02F) return;

        INenCapability cap = player.getData(ModCapabilities.NEN);
        if (cap == null || !cap.isNenUnlocked()) return;
        if (orb == null) orb = NenChargeOrbModel.createLayer().bakeRoot();

        int color = 0xC0000000 | (cap.getNenType().getColor() & 0xFFFFFF); // alfa ~0.75

        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float age = player.tickCount + partial;
        Vec3 cam = event.getCamera().getPosition();
        Vec3 eye = player.getEyePosition(partial);
        Vec3 look = player.getViewVector(partial);
        Vec3 anchor = eye.add(look.scale(0.55)).add(0.0, -0.35, 0.0); // zona de las manos

        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));

        pose.pushPose();
        pose.translate(anchor.x - cam.x, anchor.y - cam.y, anchor.z - cam.z);
        float grow = (0.4F + 0.9F * progress) * (1.0F + 0.06F * Mth.sin(age * 0.5F)); // crece + pulso
        pose.scale(grow, grow, grow);
        orb.yRot = age * 0.12F;
        orb.xRot = age * 0.08F;
        orb.render(pose, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
        pose.popPose();
        buffers.endBatch(RenderType.entityTranslucentEmissive(TEXTURE));
    }
}
