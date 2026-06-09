package com.myhunterxh.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.technique.GyoHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Revelado de la mena de Nen con En/Gyo: mientras En o Gyo estan activos, dibuja un
 * contorno del color del tipo de Nen sobre cada bloque de mena cercano, visible A TRAVES
 * de los bloques (sin test de profundidad). La mena emite aura, asi que el cazador la
 * "siente" bajo tierra. El escaneo se cachea y solo se refresca cada segundo.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class NenOreRevealHandler {

    private static final List<BlockPos> CACHE = new ArrayList<>();
    private static final int MAX_HIGHLIGHTS = 400;
    private static long lastScan = Long.MIN_VALUE;

    private NenOreRevealHandler() {}

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        INenCapability cap = mc.player.getData(ModCapabilities.NEN);
        if (cap == null || !cap.isNenUnlocked()) {
            CACHE.clear();
            return;
        }
        boolean active = cap.isEnActive() || GyoHandler.isActive(cap);
        if (!active) {
            CACHE.clear();
            return;
        }

        int radius = NenConfig.COMMON.oreRevealRadius.get();
        long now = mc.level.getGameTime();
        if (lastScan == Long.MIN_VALUE || now - lastScan >= 20L) {
            lastScan = now;
            rescan(mc, radius);
        }
        if (CACHE.isEmpty()) return;

        int color = cap.getNenType().getColor();
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        float a = 0.85F;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(NenRenderTypes.ORE_REVEAL_LINES);

        pose.pushPose();
        pose.translate(-camPos.x, -camPos.y, -camPos.z);
        for (BlockPos p : CACHE) {
            LevelRenderer.renderLineBox(pose, vc,
                    p.getX() + 0.08, p.getY() + 0.08, p.getZ() + 0.08,
                    p.getX() + 0.92, p.getY() + 0.92, p.getZ() + 0.92,
                    r, g, b, a);
        }
        pose.popPose();
        buffers.endBatch(NenRenderTypes.ORE_REVEAL_LINES);
    }

    private static void rescan(Minecraft mc, int radius) {
        CACHE.clear();
        if (mc.player == null || mc.level == null) return;
        Block target = ModBlocks.NEN_ORE.get();
        BlockPos center = mc.player.blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    m.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (mc.level.getBlockState(m).is(target)) {
                        CACHE.add(m.immutable());
                        if (CACHE.size() >= MAX_HIGHLIGHTS) return;
                    }
                }
            }
        }
    }
}
