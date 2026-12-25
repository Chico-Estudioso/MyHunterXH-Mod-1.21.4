package com.myhunterxh.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.company.Building;
import com.myhunterxh.company.BuildingKind;
import com.myhunterxh.company.Clan;
import com.myhunterxh.company.Plots;
import com.myhunterxh.network.ClanActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Elegir dónde va un edificio: se ve en su sitio antes de pagarlo, en verde si cabe y en rojo si no. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class PlotPlacer {

    private static final double REACH = 48;

    private static Clan clan;
    private static BuildingKind kind;
    private static Rotation turn = Rotation.NONE;
    /** La esquina de la huella, o null si no se mira a ningún sitio. */
    private static BlockPos origin;
    private static Component problem;

    private PlotPlacer() {}

    public static void begin(Clan of, BuildingKind what) {
        clan = of;
        kind = what;
        origin = null;
        // De entrada, la puerta hacia quien lo coloca.
        turn = Rotation.values()[(Minecraft.getInstance().player.getDirection().get2DDataValue()) % 4];
    }

    public static boolean isActive() { return kind != null; }

    public static void end() {
        clan = null;
        kind = null;
        origin = null;
    }

    @SubscribeEvent
    public static void onTick(final ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (kind == null || mc.player == null || mc.level == null) return;
        BlockPos now = null;
        if (mc.player.pick(REACH, 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos.MutableBlockPos ground = hit.getBlockPos().mutable();
            while (ground.getY() > mc.level.getMinBuildHeight() && mc.level.getBlockState(ground).canBeReplaced()) ground.move(0, -1, 0);
            now = Plots.corner(kind, turn, ground.immutable());
        }
        if (now == null) problem = null;
        else if (!now.equals(origin) || mc.player.tickCount % 10 == 0) problem = Plots.problem(mc.level, clan, kind, turn, now);
        origin = now;
    }

    @SubscribeEvent
    public static void onWheel(final InputEvent.MouseScrollingEvent event) {
        if (kind == null) return;
        event.setCanceled(true);
        turn = turn.getRotated(event.getScrollDeltaY() > 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90);
        origin = null;
    }

    @SubscribeEvent
    public static void onClick(final InputEvent.InteractionKeyMappingTriggered event) {
        if (kind == null || !event.isUseItem() && !event.isAttack()) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.isUseItem()) {
            if (origin == null || problem != null) return;
            PacketDistributor.sendToServer(new ClanActionPacket("build|" + kind.name() + "|" + turn.name(), origin));
        }
        end();
    }

    @SubscribeEvent
    public static void onRender(final RenderLevelStageEvent event) {
        if (kind == null || origin == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Vec3 eye = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        int w = Building.sizeX(kind, turn), d = Building.sizeZ(kind, turn);
        float r = problem == null ? 0.45F : 1, g = problem == null ? 1 : 0.35F, b = problem == null ? 0.55F : 0.3F;
        pose.pushPose();
        pose.translate(origin.getX() - eye.x, origin.getY() - eye.y, origin.getZ() - eye.z);
        PlanView.ghost(pose, buffers, kind, turn);
        buffers.endBatch();
        LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), -0.02, 0.98, -0.02, w + 0.02, 1.08, d + 0.02, r, g, b, 1);
        // La puerta: una marca delante del centro de la fachada.
        Building at = new Building(0, kind, BlockPos.ZERO, turn);
        BlockPos door = at.at(kind.width / 2, 1, -1);
        LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), door.getX() + 0.1, 1, door.getZ() + 0.1, door.getX() + 0.9, 3, door.getZ() + 0.9, 1, 0.82F, 0.24F, 1);
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }

    @SubscribeEvent
    public static void onHud(final RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (kind == null || mc.options.hideGui || mc.screen != null) return;
        GuiGraphics g = event.getGuiGraphics();
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2 + 18;
        Component state = origin == null ? Clan.tr("place.look") : problem != null ? problem : Clan.tr("place.fits");
        Component how = Clan.tr("place.how");
        int half = Math.max(mc.font.width(how), mc.font.width(state)) / 2 + 6;
        g.fill(x - half, y - 3, x + half, y + 36, 0xC0100E18);
        g.fill(x - half, y - 3, x + half, y - 2, 0xFFB8860B);
        g.drawCenteredString(mc.font, kind.label(), x, y + 1, 0xFFFFD23C);
        g.drawCenteredString(mc.font, state, x, y + 13, origin != null && problem == null ? 0xFF8FE6A0 : 0xFFFF7A70);
        g.drawCenteredString(mc.font, how, x, y + 25, 0xFF9A9AAC);
    }

    @SubscribeEvent
    public static void onLeave(final ClientPlayerNetworkEvent.LoggingOut event) { end(); }
}
