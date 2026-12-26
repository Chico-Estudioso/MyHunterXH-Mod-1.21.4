package com.myhunterxh.client.pose;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.CastFocus;
import com.myhunterxh.network.CastPosePacket.Phase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Lo que ve el propio jugador en primera persona: sus dos brazos haciendo la técnica, con la energía en la mano. Mientras
 * dura no se ve el objeto que llevaba; al acabar, el juego lo vuelve a sacar.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class FirstPersonCast {

    /** True mientras los brazos los dibuja esta clase: para devolver el objeto con su animación al terminar. */
    private static boolean holding;

    private FirstPersonCast() {}

    @SubscribeEvent
    public static void onRenderHand(final RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        AbstractClientPlayer player = mc.player;
        if (player == null || player.isInvisible() || player.isScoping()) return;
        CastPoses.Frame f = CastPoses.frame(player, event.getPartialTick());
        // El gesto del Shu cortado a medias devuelve el arma al momento: hay un golpe esperando.
        if (f == null || f.handsPose() == null || f.focus() == CastFocus.EDGE && f.phase() == Phase.STOP) {
            if (holding) {
                holding = false;
                mc.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
                mc.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.OFF_HAND);
            }
            return;
        }
        holding = true;
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        Pose hands = left ? f.handsPose().mirrored() : f.handsPose();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        PlayerRenderer renderer = (PlayerRenderer) mc.getEntityRenderDispatcher().<AbstractClientPlayer>getRenderer(player);
        // Al desaparecer, los brazos bajan.
        float sink = (1.0F - f.weight()) * 0.7F;
        Vector3f right = arm(player, renderer, hands, HumanoidArm.RIGHT, pose, buffers, event.getPackedLight(), sink, f.focus());
        Vector3f other = arm(player, renderer, hands, HumanoidArm.LEFT, pose, buffers, event.getPackedLight(), sink, f.focus());
        if (!energyOn()) return;

        Vector3f main = left ? other : right, second = left ? right : other;
        Quaternionf camera = mc.getEntityRenderDispatcher().cameraOrientation();
        switch (f.focus()) {
            case PALMS, CLASP -> EnergyRenderer.draw(buffers, new Vector3f(main).add(second).mul(0.5F), camera, 0.62F, f);
            case BODY, LEAP, STRINGS, RAISE, GUARD -> {
                EnergyRenderer.draw(buffers, main, camera, 0.5F, f);
                EnergyRenderer.draw(buffers, second, camera, 0.5F, f);
            }
            case EDGE -> {
                EnergyRenderer.blade(buffers, hilt, new Vector3f(hilt).lerp(tip, CastPoses.edgeReach(f)), camera, 0.8F, f, CastPoses.edgeGlow(f));
                EnergyRenderer.draw(buffers, second, camera, 0.4F, f);
            }
            default -> EnergyRenderer.draw(buffers, main, camera, 0.55F, f);
        }
    }

    /** Los dos extremos de la hoja, cuando el gesto es el del Shu. Los deja {@link #arm}. */
    private static final Vector3f hilt = new Vector3f(), tip = new Vector3f();

    /** Dibuja un brazo y devuelve dónde ha quedado su mano. */
    private static Vector3f arm(AbstractClientPlayer player, PlayerRenderer renderer, Pose hands, HumanoidArm side,
                                PoseStack pose, MultiBufferSource buffers, int light, float sink, CastFocus focus) {
        boolean right = side == HumanoidArm.RIGHT;
        float[] v = hands.of(right ? PoseBone.RIGHT_ARM : PoseBone.LEFT_ARM);
        pose.pushPose();
        // Mismo convenio que en tercera persona: -x es la derecha del jugador y +y es arriba.
        pose.translate(-v[3] / 16.0F, v[4] / 16.0F - sink, v[5] / 16.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(v[2]));
        pose.mulPose(Axis.YP.rotationDegrees(-v[1]));
        pose.mulPose(Axis.XP.rotationDegrees(-v[0]));
        pose.scale(-1.0F, -1.0F, 1.0F);
        float down = focus == CastFocus.SKY ? 15.0F : focus == CastFocus.FINGER ? 12.0F : 10.5F;
        Vector3f hand = EnergyRenderer.point(pose, right ? -1.0F : 1.0F, down, 0.0F);
        if (focus == CastFocus.EDGE && side == player.getMainArm()) {
            float x = right ? -1.0F : 1.0F;
            hilt.set(EnergyRenderer.point(pose, x, 9.0F, -3.2F));
            tip.set(EnergyRenderer.point(pose, x, 11.0F, -15.0F));
            // El arma, como la lleva el modelo en tercera persona: la mano que pasa por ella tiene que encontrarla.
            pose.pushPose();
            pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            pose.translate((right ? 1.0F : -1.0F) / 16.0F, 0.125F, -0.625F);
            Minecraft.getInstance().gameRenderer.itemInHandRenderer.renderItem(player, player.getMainHandItem(),
                    right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND, !right, pose, buffers, light);
            pose.popPose();
        }
        // El modelo trae el hombro puesto en su sitio del cuerpo: se deshace para que gire desde aquí.
        pose.translate(right ? 5.0F / 16.0F : -5.0F / 16.0F, -2.0F / 16.0F, 0.0F);
        if (right) renderer.renderRightHand(pose, buffers, light, player);
        else renderer.renderLeftHand(pose, buffers, light, player);
        pose.popPose();
        return hand;
    }

    /** Ko armado: la mano es la de siempre, con la energía encima. */
    @SubscribeEvent
    public static void onRenderArm(final RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        if (event.getArm() != player.getMainArm() || !energyOn()) return;
        CastPoses.Frame f = CastPoses.frame(player, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        if (f == null || f.handsPose() != null || f.energy() <= 0.0F) return;
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        Vector3f fist = EnergyRenderer.point(event.getPoseStack(), right ? -6.0F : 6.0F, 12.0F, 0.0F);
        EnergyRenderer.draw(event.getMultiBufferSource(), fist,
                Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation(), 0.5F, f);
    }

    /** El campo de visión se cierra un poco al cargar y da un tirón al soltar. */
    @SubscribeEvent
    public static void onFov(final ComputeFovModifierEvent event) {
        if (!(event.getPlayer() instanceof AbstractClientPlayer player)) return;
        CastPoses.Frame f = CastPoses.frame(player, 0.0F);
        if (f == null || f.bodyPose() == null) return;
        float k = f.phase() == Phase.RELEASE ? 0.10F * f.flash() : -0.08F * f.energy() * f.energy();
        event.setNewFovModifier(event.getNewFovModifier() * (1.0F + k * Minecraft.getInstance().options.fovEffectScale().get().floatValue()));
    }

    private static boolean energyOn() {
        return NenConfig.COMMON.enable3dModels.get() && NenConfig.COMMON.enable3dChargeOrb.get();
    }
}
