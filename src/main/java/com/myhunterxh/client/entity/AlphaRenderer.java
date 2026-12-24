package com.myhunterxh.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.hunt.alpha.AlphaEntity;
import com.myhunterxh.hunt.alpha.AlphaKind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Una alfa, mientras no tenga modelo propio: un animal de Minecraft agrandado y teñido, que se mueve como ella. */
public class AlphaRenderer extends EntityRenderer<AlphaEntity, AlphaRenderer.State> {

    public static final class State extends EntityRenderState {
        LivingEntity puppet;
        AlphaKind kind;
        float bodyRot, headRot, pitch, walk, walkSpeed, dying;
        boolean hurt;
    }

    private final int tint;

    public AlphaRenderer(EntityRendererProvider.Context context, AlphaKind kind) {
        super(context);
        this.shadowRadius = kind.width * 0.45F;
        this.tint = NenUI.lerp(0xFFFFFFFF, 0xFF000000 | kind.color, 0.45F);
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(AlphaEntity alpha, State state, float partial) {
        super.extractRenderState(alpha, state, partial);
        if (alpha.puppet == null) {
            CompoundTag look = new CompoundTag();
            if (!alpha.kind().fur.isEmpty()) look.putString("variant", alpha.kind().fur);
            look.putInt("AngerTime", 100000); // que al lobo se le vea enfadado
            alpha.puppet = Puppets.create(BuiltInRegistries.ENTITY_TYPE.getValue(ResourceLocation.withDefaultNamespace(alpha.kind().look)), look);
        }
        state.puppet = alpha.isBuried() ? null : alpha.puppet;
        state.kind = alpha.kind();
        state.bodyRot = Mth.rotLerp(partial, alpha.yBodyRotO, alpha.yBodyRot);
        state.headRot = Mth.wrapDegrees(Mth.rotLerp(partial, alpha.yHeadRotO, alpha.yHeadRot) - state.bodyRot);
        state.pitch = alpha.getXRot(partial);
        state.walk = alpha.walkAnimation.position(partial) / state.kind.scale * 1.6F;
        state.walkSpeed = alpha.walkAnimation.speed(partial);
        state.hurt = alpha.hurtTime > 0 || alpha.deathTime > 0;
        state.dying = alpha.deathTime > 0 ? alpha.deathTime + partial : 0;
        if (alpha.puppet != null) alpha.puppet.tickCount = alpha.tickCount;
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffer, int light) {
        if (state.puppet != null) {
            pose.pushPose();
            pose.scale(state.kind.scale, state.kind.scale, state.kind.scale);
            Puppets.draw(state.puppet, state.partialTick, pose, Puppets.tinted(buffer, tint), light, s -> {
                if (!(s instanceof LivingEntityRenderState l)) return;
                l.bodyRot = state.bodyRot;
                l.yRot = state.headRot;
                l.xRot = state.pitch;
                l.walkAnimationPos = state.walk;
                l.walkAnimationSpeed = state.walkSpeed;
                l.hasRedOverlay = state.hurt;
                l.deathTime = state.dying;
            });
            pose.popPose();
        }
        super.render(state, pose, buffer, light);
    }
}
