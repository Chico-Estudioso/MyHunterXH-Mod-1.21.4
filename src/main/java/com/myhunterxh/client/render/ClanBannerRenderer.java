package com.myhunterxh.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.myhunterxh.block.ClanBannerBlock;
import com.myhunterxh.block.ClanBannerEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** La tela del Estandarte del Clan. El palo y el pie son su modelo de bloque. */
public class ClanBannerRenderer implements BlockEntityRenderer<ClanBannerEntity> {

    private static final float SIZE = 0.6F;

    public ClanBannerRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(ClanBannerEntity e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = e.getLevel();
        if (level == null) return;
        BlockPos at = e.getBlockPos();
        float wind = (Math.floorMod(at.getX() * 7L + at.getY() * 9L + at.getZ() * 13L + level.getGameTime(), 100L) + partial) / 100.0F;
        pose.pushPose();
        pose.translate(0.5F, 28 / 16.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-e.getBlockState().getValue(ClanBannerBlock.FACING).toYRot()));
        pose.translate(0.0F, 0.0F, -0.05F / 16.0F);
        pose.scale(SIZE, -SIZE, -SIZE);
        FlagCloth.hang(pose, buffers, light, overlay, e.flag(level.registryAccess()), wind);
        pose.popPose();
    }

    /** Mide dos bloques. */
    @Override
    public AABB getRenderBoundingBox(ClanBannerEntity e) { return new AABB(e.getBlockPos()).expandTowards(0, 1, 0); }
}
