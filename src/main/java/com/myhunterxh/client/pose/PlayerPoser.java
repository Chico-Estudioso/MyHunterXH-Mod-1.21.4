package com.myhunterxh.client.pose;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;

/** Pone al modelo del jugador la postura de {@link CastPoses}. Lo llama {@code PlayerModelMixin} al final de cada animación. */
public final class PlayerPoser {

    private PlayerPoser() {}

    /** Las seis piezas, en su sitio y sin girar. */
    public static void reset(PlayerModel<?> model) {
        for (ModelPart part : parts(model)) part.resetPose();
    }

    private static ModelPart[] parts(PlayerModel<?> model) {
        return new ModelPart[] {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
    }

    /** {@code age}: los ticks que lleva vivo, con decimales. El brazo de primera persona llega con cero, y ese no se posa aquí. */
    public static void apply(PlayerModel<?> model, AbstractClientPlayer p, float walkSpeed, float age, float headPitch) {
        float partial = age - p.tickCount;
        if (partial < -0.1F || partial > 1.1F) return;
        CastPoses.Frame f = CastPoses.frame(p, partial);
        if (f == null || f.bodyPose() == null || f.weight() <= 0.0F) return;
        if (p.isFallFlying() || p.getSwimAmount(partial) > 0.0F || p.hasPose(Pose.SLEEPING)) return;
        boolean left = p.getMainArm() == HumanoidArm.LEFT;
        // Las piernas solo posan si está quieto: andando, siguen andando.
        float legs = p.isPassenger() || p.isCrouching() ? 0.0F
                : 1.0F - Mth.clamp(walkSpeed * 2.5F, 0.0F, 1.0F);
        float aim = switch (f.focus()) {
            case GROUND, BODY, SKY, MIND, LEAP, STRINGS, RAISE, GUARD, EDGE -> 0.0F;
            default -> f.phase() == com.myhunterxh.network.CastPosePacket.Phase.CHARGE
                    && (f.focus() == com.myhunterxh.hatsu.CastFocus.FIST || f.focus() == com.myhunterxh.hatsu.CastFocus.PALMS)
                    ? 0.0F : headPitch;
        };

        ModelPart[] parts = parts(model);
        float[][] v = new float[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            ModelPart part = parts[i];
            v[i] = new float[] {part.x, part.y, part.z, part.xRot, part.yRot, part.zRot};
        }
        PoseRig.solve(v, left ? f.bodyPose().mirrored() : f.bodyPose(), f.weight(), legs, aim);
        for (int i = 0; i < parts.length; i++) {
            ModelPart part = parts[i];
            part.x = v[i][0];
            part.y = v[i][1];
            part.z = v[i][2];
            part.xRot = v[i][3];
            part.yRot = v[i][4];
            part.zRot = v[i][5];
        }
        // La segunda capa de la skin va suelta: sigue a la pieza que cubre.
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
    }
}
