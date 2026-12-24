package com.myhunterxh.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.myhunterxh.entity.CarcassEntity;
import com.myhunterxh.hunt.Prey;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/** El cuerpo de una presa: la misma criatura, tumbada de lado. Las anchas y bajas (arañas, tortugas) quedan panza arriba. */
public class CarcassRenderer extends EntityRenderer<CarcassEntity, CarcassRenderer.State> {

    /** Más ancha que esto no se dibuja: un dragón entero no cabe en el sitio de su cuerpo. */
    private static final float WIDEST = 5.0F;

    public static final class State extends EntityRenderState {
        LivingEntity puppet;
        float yaw;
    }

    public CarcassRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(CarcassEntity body, State state, float partial) {
        super.extractRenderState(body, state, partial);
        Prey prey = body.prey();
        if (body.puppet == null && prey != null) body.puppet = Puppets.create(prey.type(), body.look());
        state.puppet = body.isReady() ? body.puppet : null;
        state.yaw = body.getYRot();
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffer, int light) {
        LivingEntity p = state.puppet;
        if (p == null) return;
        float w = p.getBbWidth(), h = p.getBbHeight(), size = Math.min(1, WIDEST / w);
        pose.pushPose();
        pose.scale(size, size, size);
        pose.mulPose(Axis.YP.rotationDegrees(180 - state.yaw));
        if (h < 0.8F * w) {
            pose.translate(0, h * 0.95F, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
        } else {
            pose.translate(h / 2, w * 0.42F, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(90));
        }
        pose.mulPose(Axis.YP.rotationDegrees(-180)); // ella misma se gira media vuelta al dibujarse
        Puppets.draw(p, 1.0F, pose, buffer, light, s -> {});
        pose.popPose();
    }

    @Override
    protected AABB getBoundingBoxForCulling(CarcassEntity body) { return body.getBoundingBox().inflate(2.5); }
}
