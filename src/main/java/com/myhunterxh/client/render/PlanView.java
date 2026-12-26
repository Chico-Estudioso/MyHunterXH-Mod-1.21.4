package com.myhunterxh.client.render;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.myhunterxh.company.BuildingKind;
import com.myhunterxh.company.Flag;
import com.myhunterxh.company.Plan;
import com.myhunterxh.company.Plans;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Un plano del clan en 3D: girando dentro de una pantalla, o como un fantasma en el sitio donde se va a levantar. */
public final class PlanView {

    private record Cell(int x, int y, int z, BlockState state) {}

    private static final Map<Plan, List<Cell>> CELLS = new HashMap<>();

    private PlanView() {}

    /** Lo que se ve de él: lo que está tapado por los seis lados no se dibuja. */
    private static List<Cell> cells(Plan plan) {
        return CELLS.computeIfAbsent(plan, p -> {
            List<Cell> out = new ArrayList<>();
            for (int y = 0; y < p.height; y++) for (int z = 0; z < p.depth; z++) for (int x = 0; x < p.width; x++) {
                BlockState s = p.get(x, y, z);
                if (s == null && y == 0) s = Blocks.GRASS_BLOCK.defaultBlockState();
                if (s == null || s.isAir() || s.getBlock() instanceof BedBlock) continue;
                if (s.is(Blocks.WATER)) s = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
                if (!(solid(p, x - 1, y, z) && solid(p, x + 1, y, z) && solid(p, x, y, z - 1) && solid(p, x, y, z + 1) && solid(p, x, y + 1, z)
                        && (y == 0 || solid(p, x, y - 1, z)))) out.add(new Cell(x, y, z, s));
            }
            return out;
        });
    }

    private static boolean solid(Plan p, int x, int y, int z) {
        BlockState s = p.get(x, y, z);
        return s != null && s.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    /** Girando despacio dentro de esa caja. */
    public static void inScreen(GuiGraphics g, BuildingKind kind, int level, Flag flag, int x, int y, int w, int h) {
        Plan plan = Plans.of(kind, level);
        int top = 1;
        for (Cell c : cells(plan)) top = Math.max(top, c.y() + 1);
        double wide = Math.hypot(plan.width, plan.depth);
        float size = (float) Math.min(w / wide, h / (top * 0.87 + wide * 0.5));
        g.flush();
        g.enableScissor(x, y, x + w, y + h);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x + w / 2.0F, y + h / 2.0F, 300);
        pose.scale(size, -size, size);
        pose.mulPose(Axis.XP.rotationDegrees(30));
        pose.mulPose(Axis.YP.rotationDegrees(Util.getMillis() % 24_000 / 24_000.0F * 360));
        pose.translate(-plan.width / 2.0F, -top / 2.0F, -plan.depth / 2.0F);
        Lighting.setupFor3DItems();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        draw(pose, buffers, plan);
        for (Plan.Spot s : plan.flags) {
            pose.pushPose();
            pose.translate(s.x(), s.y(), s.z());
            FlagCloth.wall(pose, buffers, s.face(), flag);
            pose.popPose();
        }
        buffers.endBatch();
        pose.popPose();
        g.disableScissor();
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, Plan plan) {
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        for (Cell c : cells(plan)) {
            pose.pushPose();
            pose.translate(c.x(), c.y(), c.z());
            blocks.renderSingleBlock(c.state(), pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    /** Medio transparente, con la esquina de la huella en el origen de {@code pose}. */
    static void ghost(PoseStack pose, MultiBufferSource buffers, BuildingKind kind, Rotation turn) {
        Plan plan = Plans.of(kind, 1);
        pose.pushPose();
        // Lo mismo que Building.at, pero girando el dibujo entero.
        switch (turn) {
            case NONE -> { }
            case CLOCKWISE_90 -> pose.translate(plan.depth, 0, 0);
            case CLOCKWISE_180 -> pose.translate(plan.width, 0, plan.depth);
            case COUNTERCLOCKWISE_90 -> pose.translate(0, 0, plan.width);
        }
        pose.mulPose(Axis.YP.rotationDegrees(-90 * turn.ordinal()));
        VertexConsumer faded = new Faded(buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS)));
        draw(pose, type -> faded, plan);
        pose.popPose();
    }

    /** Baja la opacidad de todo lo que pasa por aquí. */
    private record Faded(VertexConsumer to) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }
        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            to.setColor(r, g, b, a * 5 / 9);
            return this;
        }
        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u, v);
            return this;
        }
        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }
        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }
        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(x, y, z);
            return this;
        }
    }
}
