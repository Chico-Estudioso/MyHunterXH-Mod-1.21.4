package com.myhunterxh.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.block.MineralOreBlock;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.technique.GyoHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Lo que se ve a través de la piedra. Con En o Gyo, la mena de Nen: emite aura, así que se siente bajo tierra. Con la
 * percepción de minerales del Cristal, cualquier mena, cada una de su color. El escaneo se guarda y se repite cada segundo.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class NenOreRevealHandler {

    private record Seen(BlockPos pos, int color) {}

    private static final List<Seen> CACHE = new ArrayList<>();
    private static final int MAX_HIGHLIGHTS = 600;
    /** Radio del Cristal: de cerca, para que se distinga una veta de otra. */
    private static final int MINERAL_RADIUS = 12;
    private static long lastScan = Long.MIN_VALUE;

    private NenOreRevealHandler() {}

    /** Cuántos bloques se están marcando ahora. */
    public static int marked() { return CACHE.size(); }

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
        boolean minerals = mc.player.hasEffect(ModEffects.MINERAL_SENSE);
        if (!active && !minerals) {
            CACHE.clear();
            return;
        }

        long now = mc.level.getGameTime();
        if (lastScan == Long.MIN_VALUE || Math.abs(now - lastScan) >= 20L) { // al cambiar de mundo la hora puede ir hacia atrás
            lastScan = now;
            CACHE.clear();
            if (active) scan(mc, NenConfig.COMMON.oreRevealRadius.get(),
                    s -> s.is(ModBlocks.NEN_ORE.get()) ? cap.getNenType().getColor()
                            : s.getBlock() instanceof MineralOreBlock ore && ore.mineral().isKnownWith(cap.innate().rebirths()) ? ore.mineral().color : -1);
            if (minerals) scan(mc, MINERAL_RADIUS, NenOreRevealHandler::mineral);
        }
        if (CACHE.isEmpty()) return;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(NenRenderTypes.ORE_REVEAL_LINES);

        pose.pushPose();
        pose.translate(-camPos.x, -camPos.y, -camPos.z);
        for (Seen seen : CACHE) {
            BlockPos p = seen.pos();
            float r = ((seen.color() >> 16) & 0xFF) / 255.0F;
            float g = ((seen.color() >> 8) & 0xFF) / 255.0F;
            float b = (seen.color() & 0xFF) / 255.0F;
            ShapeRenderer.renderLineBox(pose, vc,
                    p.getX() + 0.08, p.getY() + 0.08, p.getZ() + 0.08,
                    p.getX() + 0.92, p.getY() + 0.92, p.getZ() + 0.92,
                    r, g, b, 0.85F);
        }
        pose.popPose();
        // En este momento la profundidad sigue encendida, y NO_DEPTH_TEST no la apaga: solo da por hecho que lo está.
        RenderSystem.disableDepthTest();
        buffers.endBatch(NenRenderTypes.ORE_REVEAL_LINES);
        RenderSystem.enableDepthTest();
    }

    private static int mineral(BlockState s) {
        if (!s.is(Tags.Blocks.ORES) || s.is(ModBlocks.NEN_ORE.get())) return -1;
        if (s.is(Tags.Blocks.ORES_DIAMOND)) return 0x5DECF5;
        if (s.is(Tags.Blocks.ORES_EMERALD)) return 0x2BE66B;
        if (s.is(Tags.Blocks.ORES_GOLD)) return 0xFFD24A;
        if (s.is(Tags.Blocks.ORES_REDSTONE)) return 0xFF3030;
        if (s.is(Tags.Blocks.ORES_LAPIS)) return 0x3A62E0;
        if (s.is(Tags.Blocks.ORES_IRON)) return 0xE0B79A;
        if (s.is(Tags.Blocks.ORES_COPPER)) return 0xE07B4F;
        if (s.is(Tags.Blocks.ORES_NETHERITE_SCRAP)) return 0xA0705A;
        return s.is(Tags.Blocks.ORES_COAL) ? 0x808080 : 0xF2F2F2;
    }

    /** {@code color} dice de qué color se ve cada bloque, o -1 si no se ve. */
    private static void scan(Minecraft mc, int radius, ToIntFunction<BlockState> color) {
        if (mc.player == null || mc.level == null) return;
        BlockPos center = mc.player.blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    m.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    int tint = color.applyAsInt(mc.level.getBlockState(m));
                    if (tint >= 0) {
                        CACHE.add(new Seen(m.immutable(), tint));
                        if (CACHE.size() >= MAX_HIGHLIGHTS) return;
                    }
                }
            }
        }
    }
}
