package com.myhunterxh.client.pose;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.CastFocus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** La energía sobre el cuerpo del jugador: sale de la mano de verdad, esté donde esté la postura. */
public final class CastEnergyLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public CastEnergyLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float walk, float walkSpeed, float partial, float age,
                       float headYaw, float headPitch) {
        CastPoses.Frame f = CastPoses.frame(player, partial);
        if (f == null || f.energy() <= 0.0F && f.flash() <= 0.0F || player.isInvisible() || !NenConfig.COMMON.enable3dModels.get()
                || !NenConfig.COMMON.enable3dChargeOrb.get()) return;
        Quaternionf camera = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        HumanoidArm main = player.getMainArm();
        float unit = scaleOf(pose);

        CastFocus focus = f.focus();
        switch (focus) {
            case PALMS, CLASP -> {
                Vector3f a = hand(pose, main, 9.5F), b = hand(pose, main.getOpposite(), 9.5F);
                EnergyRenderer.draw(buffers, a.add(b).mul(0.5F), camera, unit, f);
            }
            case BODY -> {
                pose.pushPose();
                getParentModel().body.translateAndRotate(pose);
                Vector3f chest = EnergyRenderer.point(pose, 0.0F, 5.0F, -2.5F);
                pose.popPose();
                EnergyRenderer.draw(buffers, chest, camera, unit * 1.5F, f);
                EnergyRenderer.draw(buffers, hand(pose, main, 10.0F), camera, unit * 0.55F, f);
                EnergyRenderer.draw(buffers, hand(pose, main.getOpposite(), 10.0F), camera, unit * 0.55F, f);
            }
            case LEAP, STRINGS, RAISE, GUARD -> {
                EnergyRenderer.draw(buffers, hand(pose, main, 10.0F), camera, unit * 0.75F, f);
                EnergyRenderer.draw(buffers, hand(pose, main.getOpposite(), 10.0F), camera, unit * 0.75F, f);
            }
            case EDGE -> {
                pose.pushPose();
                getParentModel().translateToHand(main, pose);
                float side = main == HumanoidArm.RIGHT ? -1.0F : 1.0F;
                Vector3f hilt = EnergyRenderer.point(pose, side, 9.0F, -3.2F), tip = EnergyRenderer.point(pose, side, 11.0F, -15.0F);
                pose.popPose();
                EnergyRenderer.blade(buffers, hilt, new Vector3f(hilt).lerp(tip, CastPoses.edgeReach(f)), camera, unit, f, CastPoses.edgeGlow(f));
                EnergyRenderer.draw(buffers, hand(pose, main.getOpposite(), 10.0F), camera, unit * 0.6F, f);
            }
            case MIND -> EnergyRenderer.draw(buffers, hand(pose, main, 11.0F), camera, unit * 0.7F, f);
            case SKY -> EnergyRenderer.draw(buffers, hand(pose, main, 17.0F), camera, unit * 1.3F, f);
            case FINGER -> EnergyRenderer.draw(buffers, hand(pose, main, 12.5F), camera, unit * 0.75F, f);
            default -> EnergyRenderer.draw(buffers, hand(pose, main, 10.0F), camera, unit, f);
        }

        if (f.bodyPose() != null && !player.isPassenger()) {
            // A los pies: aquí la pila está en el espacio del modelo, con el suelo en y = 1,501.
            pose.pushPose();
            pose.translate(0.0F, 1.501F, 0.0F);
            pose.scale(1.0F, -1.0F, 1.0F);
            EnergyRenderer.ground(buffers, pose, f);
            pose.popPose();
        }
    }

    /** A {@code down} píxeles del hombro por el eje del brazo (la mano acaba en 10). */
    private Vector3f hand(PoseStack pose, HumanoidArm arm, float down) {
        pose.pushPose();
        getParentModel().translateToHand(arm, pose);
        Vector3f p = EnergyRenderer.point(pose, arm == HumanoidArm.RIGHT ? -1.0F : 1.0F, down, 0.0F);
        pose.popPose();
        return p;
    }

    /** El jugador del inventario se dibuja a otra escala: la energía tiene que ir con él. */
    private static float scaleOf(PoseStack pose) {
        return pose.last().pose().getColumn(1, new org.joml.Vector4f()).length();
    }
}
