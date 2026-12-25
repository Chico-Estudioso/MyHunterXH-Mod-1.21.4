package com.myhunterxh.client.robe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.robe.RobeCut;
import com.myhunterxh.robe.RobePattern;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.HumanoidArm;

/**
 * La túnica sobre el cuerpo del jugador. Cada caja copia el hueso que tapa después de que se haya movido, así que sigue cualquier
 * animación: andar, nadar, cargar una técnica o las posturas de reposo. La falda son dos mitades, una por pierna.
 */
final class RobeModel {

    enum Bone { HEAD, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG }

    /** El dibujo va al doble de resolución que el mapa de las cajas. */
    private static final int HALF = RobePattern.SIZE / 2;

    private final ModelPart hood, torso, collar, skirtRight, skirtLeft, sleeveRight, sleeveLeft;

    RobeModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        add(root, "hood", RobePattern.HOOD_X, RobePattern.HOOD_Y, -4, -8, -4, 8, 8, 8, new CubeDeformation(0.85F));
        add(root, "torso", RobePattern.TORSO_X, RobePattern.TORSO_Y, -4, 0, -2, 8, 12, 4, new CubeDeformation(0.55F));
        add(root, "collar", RobePattern.COLLAR_X, RobePattern.COLLAR_Y, -5, -3, -5, 10, 3, 10, CubeDeformation.NONE);
        // Las dos mitades se tocan justo en el centro del cuerpo: si se montaran, parpadearían.
        add(root, "skirt_right", RobePattern.SKIRT_R_X, RobePattern.SKIRT_R_Y, -2.4F, 0, -2, 4, 11, 4, new CubeDeformation(0.3F, 0.0F, 0.62F));
        add(root, "skirt_left", RobePattern.SKIRT_L_X, RobePattern.SKIRT_L_Y, -1.6F, 0, -2, 4, 11, 4, new CubeDeformation(0.3F, 0.0F, 0.62F));
        add(root, "sleeve_right", RobePattern.SLEEVE_R_X, RobePattern.SLEEVE_R_Y, -3, -2, -2, 4, 11, 4, new CubeDeformation(0.5F));
        add(root, "sleeve_left", RobePattern.SLEEVE_L_X, RobePattern.SLEEVE_L_Y, -1, -2, -2, 4, 11, 4, new CubeDeformation(0.5F));
        ModelPart baked = LayerDefinition.create(mesh, HALF, HALF).bakeRoot();
        hood = baked.getChild("hood");
        torso = baked.getChild("torso");
        collar = baked.getChild("collar");
        skirtRight = baked.getChild("skirt_right");
        skirtLeft = baked.getChild("skirt_left");
        sleeveRight = baked.getChild("sleeve_right");
        sleeveLeft = baked.getChild("sleeve_left");
    }

    private static void add(PartDefinition root, String name, int u, int v, float x, float y, float z, int w, int h, int d, CubeDeformation grow) {
        root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u / 2, v / 2).addBox(x, y, z, w, h, d, grow), PartPose.ZERO);
    }

    void render(PlayerModel<?> body, RobeCut cut, boolean withCollar, PoseStack pose, VertexConsumer out, int light, int overlay) {
        if (cut != RobeCut.HAIR) follow(hood, body.head, pose, out, light, overlay);
        follow(torso, body.body, pose, out, light, overlay);
        if (withCollar) follow(collar, body.body, pose, out, light, overlay);
        follow(skirtRight, body.rightLeg, pose, out, light, overlay);
        follow(skirtLeft, body.leftLeg, pose, out, light, overlay);
        follow(sleeveRight, body.rightArm, pose, out, light, overlay);
        follow(sleeveLeft, body.leftArm, pose, out, light, overlay);
    }

    /** Lo que tapa un hueso de un cuerpo que no es el de Minecraft. {@code pose} ya está en ese hueso, con su giro. */
    void renderOn(Bone bone, RobeCut cut, boolean withCollar, PoseStack pose, VertexConsumer out, int light, int overlay) {
        switch (bone) {
            case HEAD -> { if (cut != RobeCut.HAIR) alone(hood, pose, out, light, overlay); }
            case BODY -> {
                alone(torso, pose, out, light, overlay);
                if (withCollar) alone(collar, pose, out, light, overlay);
            }
            case RIGHT_ARM -> alone(sleeveRight, pose, out, light, overlay);
            case LEFT_ARM -> alone(sleeveLeft, pose, out, light, overlay);
            case RIGHT_LEG -> alone(skirtRight, pose, out, light, overlay);
            case LEFT_LEG -> alone(skirtLeft, pose, out, light, overlay);
        }
    }

    private static void alone(ModelPart cloth, PoseStack pose, VertexConsumer out, int light, int overlay) {
        cloth.resetPose();
        cloth.render(pose, out, light, overlay);
    }

    /** La manga en primera persona, sobre el brazo que se acaba de dibujar. */
    void renderSleeve(HumanoidArm side, ModelPart arm, PoseStack pose, VertexConsumer out, int light, int overlay) {
        follow(side == HumanoidArm.RIGHT ? sleeveRight : sleeveLeft, arm, pose, out, light, overlay);
    }

    private static void follow(ModelPart cloth, ModelPart bone, PoseStack pose, VertexConsumer out, int light, int overlay) {
        if (!bone.visible) return;
        cloth.copyFrom(bone);
        cloth.render(pose, out, light, overlay);
    }
}
