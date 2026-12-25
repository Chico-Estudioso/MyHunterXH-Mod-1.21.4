package com.myhunterxh.client.robe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.robe.RobeCut;
import com.myhunterxh.robe.RobeDesign;
import com.myhunterxh.robe.RobeExtra;
import com.myhunterxh.robe.RobeState;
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
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;

/** Dibuja la túnica sobre el jugador, en tercera persona, en las pantallas y en sus propios brazos; y esconde lo que se haya pedido. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class RobeLayer extends RenderLayer<PlayerRenderState, PlayerModel> {

    private record Look(ResourceLocation texture, RobeCut cut, boolean collar) {}

    private static final ContextKey<Look> LOOK = new ContextKey<>(MyHunterXH.id("robe"));
    private static final RobeModel MODEL = new RobeModel();

    public RobeLayer(RenderLayerParent<PlayerRenderState, PlayerModel> parent) { super(parent); }

    /** Al preparar los datos de dibujo de un jugador: qué túnica lleva y qué no se enseña. */
    public static void prepare(AbstractClientPlayer p, PlayerRenderState state) {
        RobeState robe = NenCapabilityProvider.get(p).robe();
        if (robe.hides(RobeExtra.HELMET)) {
            state.headEquipment = ItemStack.EMPTY;
            state.headItem.clear();
            state.wornHeadType = null;
        }
        boolean wings = state.chestEquipment.has(DataComponents.GLIDER);
        // Planeando, los élitros se ven siempre: si no, quien lo mira no sabe qué está pasando.
        if (wings ? robe.hides(RobeExtra.CAPE) && !state.isFallFlying : robe.hides(RobeExtra.CHEST)) state.chestEquipment = ItemStack.EMPTY;
        if (robe.hides(RobeExtra.LEGS)) state.legsEquipment = ItemStack.EMPTY;
        if (robe.hides(RobeExtra.BOOTS)) state.feetEquipment = ItemStack.EMPTY;
        if (robe.hides(RobeExtra.CAPE)) state.showCape = false;

        RobeDesign design = RobeLooks.worn(p);
        if (design == null) return;
        state.setRenderData(LOOK, new Look(RobeLooks.texture(p, design), design.cut(), design.collar()));
        // La segunda capa de la skin asomaría por debajo de la tela. El pelo se queda, salvo con la capucha cerrada.
        state.showJacket = state.showLeftSleeve = state.showRightSleeve = state.showLeftPants = state.showRightPants = false;
        if (design.cut() == RobeCut.EYES) state.showHat = false;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, PlayerRenderState state, float yRot, float xRot) {
        Look look = state.getRenderData(LOOK);
        if (look == null || state.isInvisible || state.isSpectator) return;
        MODEL.render(getParentModel(), look.cut(), look.collar(), pose, buffers.getBuffer(RenderType.entityCutoutNoCull(look.texture())), light,
                LivingEntityRenderer.getOverlayCoords(state, 0.0F));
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
        arm.resetPose(); // lo mismo que hace el juego justo después, al dibujar el brazo
        arm.visible = true;
        arm.zRot = right ? 0.1F : -0.1F;
        MODEL.renderSleeve(event.getArm(), arm, event.getPoseStack(),
                event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(RobeLooks.texture(p, design))), event.getPackedLight(), OverlayTexture.NO_OVERLAY);
    }
}
