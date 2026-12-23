package com.myhunterxh.client.pose;

import com.myhunterxh.MyHunterXH;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;

/** Pone al modelo del jugador la postura de {@link CastPoses}. Lo llama {@code PlayerModelMixin} al final de cada animación. */
public final class PlayerPoser {

    /** La foto de la animación viaja del jugador a su modelo dentro del estado de dibujo. */
    public static final ContextKey<CastPoses.Frame> FRAME = new ContextKey<>(MyHunterXH.id("cast_frame"));

    private PlayerPoser() {}

    public static void apply(PlayerModel model, PlayerRenderState state) {
        CastPoses.Frame f = state.getRenderData(FRAME);
        if (f == null || f.bodyPose() == null || f.weight() <= 0.0F) return;
        if (state.isFallFlying || state.swimAmount > 0.0F || state.pose == Pose.SLEEPING) return;

        boolean left = state.mainArm == HumanoidArm.LEFT;
        // Las piernas solo posan si está quieto: andando, siguen andando.
        float legs = state.isPassenger || state.isCrouching ? 0.0F
                : 1.0F - Mth.clamp(state.walkAnimationSpeed * 2.5F, 0.0F, 1.0F);
        float aim = switch (f.focus()) {
            case GROUND, BODY, SKY, MIND -> 0.0F;
            default -> f.phase() == com.myhunterxh.network.CastPosePacket.Phase.CHARGE
                    && (f.focus() == com.myhunterxh.hatsu.CastFocus.FIST || f.focus() == com.myhunterxh.hatsu.CastFocus.PALMS)
                    ? 0.0F : state.xRot;
        };

        ModelPart[] parts = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        float[][] v = new float[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            ModelPart p = parts[i];
            v[i] = new float[] {p.x, p.y, p.z, p.xRot, p.yRot, p.zRot};
        }
        PoseRig.solve(v, left ? f.bodyPose().mirrored() : f.bodyPose(), f.weight(), legs, aim);
        for (int i = 0; i < parts.length; i++) {
            ModelPart p = parts[i];
            p.x = v[i][0];
            p.y = v[i][1];
            p.z = v[i][2];
            p.xRot = v[i][3];
            p.yRot = v[i][4];
            p.zRot = v[i][5];
        }
    }
}
