package com.myhunterxh.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.network.HeraldPacket;
import com.myhunterxh.network.ReactionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.HashMap;
import java.util.Map;

/** Lo que se lee en grande sobre alguien: el nombre del Hatsu propio que acaba de lanzar, o los dos elementos que se le acaban de combinar. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class HeraldText {

    private static final float TIME = 44.0F;

    private record Shout(Component text, int color, long start) {}

    private static final Map<Integer, Shout> LIVE = new HashMap<>();

    private HeraldText() {}

    public static void receive(HeraldPacket said) {
        shout(said.entityId(), Component.literal(said.name()), said.color());
    }

    public static void receive(ReactionPacket what) { shout(what.entityId(), what.reaction().title(), what.reaction().color); }

    private static void shout(int who, Component text, int color) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) LIVE.put(who, new Shout(text, color, mc.level.getGameTime()));
    }

    @SubscribeEvent
    public static void onRenderLevelStage(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || LIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            LIVE.clear();
            return;
        }
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false), now = mc.level.getGameTime() + partial;
        LIVE.values().removeIf(s -> now - s.start > TIME || now < s.start - 20);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (Map.Entry<Integer, Shout> live : LIVE.entrySet()) {
            Shout s = live.getValue();
            Entity who = mc.level.getEntity(live.getKey());
            if (who == null || who == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) continue;
            float age = now - s.start, in = Math.min(1.0F, age / 5.0F), out = Math.min(1.0F, (TIME - age) / 12.0F);
            // Entra de golpe, un poco pasado de tamaño, y se va subiendo.
            float size = 0.035F * (in < 1.0F ? in * 1.25F : Math.max(1.0F, 1.25F - (age - 5.0F) * 0.05F));
            int alpha = Math.max(8, Math.round(255 * out));
            Vec3 at = who.getPosition(partial).add(0, who.getBbHeight() + 0.75 + 0.01 * age, 0).subtract(cam);
            Component text = s.text;
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(event.getCamera().rotation());
            pose.scale(size, -size, size);
            // El fondo aparte y por detrás: juntos, Minecraft los ordena por distancia y, visto de lado, tapa media palabra.
            float x = -mc.font.width(text) / 2.0F;
            int color = NenUI.lerp(0xFF000000 | s.color, 0xFFFFFFFF, 0.3F);
            mc.font.drawInBatch(text, x, 0.0F, NenUI.withAlpha(color, 8), false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, alpha / 3 << 24, LightTexture.FULL_BRIGHT);
            buffers.endBatch();
            pose.translate(0, 0, 0.05);
            mc.font.drawInBatch(text, x, 0.0F, NenUI.withAlpha(color, alpha), false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
