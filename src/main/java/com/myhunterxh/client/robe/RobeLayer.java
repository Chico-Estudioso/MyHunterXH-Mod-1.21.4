package com.myhunterxh.client.robe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.robe.RobeDesign;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;

/** Dibuja la túnica sobre el jugador, en tercera persona, en las pantallas y en sus propios brazos. Lo que se esconde, en {@link Veil}. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class RobeLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final RobeModel MODEL = new RobeModel();

    public RobeLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, float walk, float walkSpeed, float partial, float age,
                       float headYaw, float headPitch) {
        RobeDesign design = RobeLooks.worn(p);
        if (design == null || p.isInvisible() || p.isSpectator()) return;
        MODEL.render(getParentModel(), design.cut(), design.collar(), pose, buffers.getBuffer(RenderType.entityCutoutNoCull(RobeLooks.texture(p, design))), light,
                LivingEntityRenderer.getOverlayCoords(p, 0.0F));
    }

    @SubscribeEvent
    public static void onLeave(final ClientPlayerNetworkEvent.LoggingOut event) { RobeLooks.clear(); }

    /** En primera persona, la manga sobre el brazo: el de siempre y los de lanzar una técnica pasan los dos por aquí. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderArm(final RenderArmEvent event) {
        AbstractClientPlayer p = event.getPlayer();
        RobeDesign design = RobeLooks.worn(p);
        if (design == null) return;
        PlayerRenderer renderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().<AbstractClientPlayer>getRenderer(p);
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        ModelPart arm = right ? renderer.getModel().rightArm : renderer.getModel().leftArm;
        arm.resetPose(); // como lo va a dibujar el juego justo después
        arm.visible = true;
        arm.zRot = right ? 0.1F : -0.1F;
        MODEL.renderSleeve(event.getArm(), arm, event.getPoseStack(),
                event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(RobeLooks.texture(p, design))), event.getPackedLight(), OverlayTexture.NO_OVERLAY);
    }
}
