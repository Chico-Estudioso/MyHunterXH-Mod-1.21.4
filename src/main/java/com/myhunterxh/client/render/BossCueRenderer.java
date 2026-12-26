package com.myhunterxh.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.fight.CueArea;
import com.myhunterxh.client.InSight;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.in.Prick;
import com.myhunterxh.network.BossCuePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Los avisos de los jefes en el suelo: la zona se va llenando y, cuando se llena, cae el golpe. Al caer da un destello
 * corto. Una zona fija (polen) se queda encendida y late.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class BossCueRenderer {

    private static final int FLASH = 6;
    private static final int STEPS = 48;
    private static final float EDGE = 0.13F;

    private static final class Live {
        final BossCuePacket cue;
        final long start;
        /** Escondido con In: solo cuenta desde que lo ve, y desde ahí no se le vuelve a esconder. */
        boolean seen;

        Live(BossCuePacket cue, long start) {
            this.cue = cue;
            this.start = start;
            seen = cue.color() != Prick.VEIL;
        }
    }

    private static final List<Live> LIVE = new ArrayList<>();

    private BossCueRenderer() {}

    public static void receive(BossCuePacket cue) {
        Minecraft mc = Minecraft.getInstance();
        if (cue.area() == null || mc.level == null) LIVE.clear();
        else LIVE.add(new Live(cue, mc.level.getGameTime()));
    }

    @SubscribeEvent
    public static void onRenderLevelStage(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || LIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            LIVE.clear();
            return;
        }
        float now = mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
        LIVE.removeIf(l -> now - l.start > l.cue.ticks() + FLASH || now < l.start - 20);
        if (LIVE.isEmpty() || !NenConfig.COMMON.bossCues.get()) return;

        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        boolean looks = InSight.looks();
        for (int i = 0; i < LIVE.size(); i++) {
            Live l = LIVE.get(i);
            l.seen |= looks;
            if (!l.seen) continue;
            draw(new Pen(vc, pose.last(), l.cue, 0.05F + 0.006F * (i % 16)), l.cue, now - l.start);
        }
        pose.popPose();
        buffers.endBatch(RenderType.debugQuads());
    }

    private static void draw(Pen pen, BossCuePacket cue, float age) {
        float after = age - cue.ticks();
        if (after > 0) {
            // Ya ha caído: destello que se apaga.
            float fade = 1.0F - Math.min(1.0F, after / FLASH);
            pen.white = cue.steady() ? 0.0F : 0.6F;
            pen.fill(0, 1, 0.5F * fade);
            return;
        }
        if (cue.steady()) {
            float pulse = 0.5F + 0.5F * (float) Math.sin(age * 0.22F);
            pen.fill(0, 1, 0.24F + 0.10F * pulse);
            pen.white = 0.25F;
            pen.border(0.75F);
            return;
        }
        float t = Math.max(0.0F, Math.min(1.0F, age / Math.max(1, cue.ticks())));
        pen.fill(0, 1, 0.20F);
        pen.fill(0, t, 0.34F);
        pen.white = 0.35F;
        pen.border(0.95F);
    }

    /** Dibuja una figura sobre el suelo, entera o la parte que lleva llena. */
    private static final class Pen {
        private final VertexConsumer vc;
        private final PoseStack.Pose pose;
        private final CueArea area;
        private final int color;
        private final double y;
        private final double sin, cos;
        private float white;

        Pen(VertexConsumer vc, PoseStack.Pose pose, BossCuePacket cue, float lift) {
            this.vc = vc;
            this.pose = pose;
            this.area = cue.area();
            this.color = cue.color();
            this.y = area.y() + lift;
            double rad = Math.toRadians(area.yaw());
            this.sin = Math.sin(rad);
            this.cos = Math.cos(rad);
        }

        void fill(float from, float to, float alpha) {
            switch (area.shape()) {
                case CIRCLE -> arc(area.a() * from, area.a() * to, 0, 360, alpha);
                case RING -> arc(area.a() + (area.b() - area.a()) * from, area.a() + (area.b() - area.a()) * to, 0, 360, alpha);
                case CONE -> arc(area.a() * from, area.a() * to, area.yaw() - area.b() / 2, area.yaw() + area.b() / 2, alpha);
                case LINE -> strip(area.a() * from, area.a() * to, -area.b() / 2, area.b() / 2, alpha);
                case SQUARE -> strip(-area.a() * to, area.a() * to, -area.a() * to, area.a() * to, alpha);
            }
        }

        void border(float alpha) {
            float a = area.a(), b = area.b();
            switch (area.shape()) {
                case CIRCLE -> arc(a - EDGE, a, 0, 360, alpha);
                case RING -> {
                    arc(a, a + EDGE, 0, 360, alpha);
                    arc(b - EDGE, b, 0, 360, alpha);
                }
                case CONE -> {
                    arc(a - EDGE, a, area.yaw() - b / 2, area.yaw() + b / 2, alpha);
                    if (b < 350) {
                        side(area.yaw() - b / 2, a, alpha);
                        side(area.yaw() + b / 2, a, alpha);
                    }
                }
                case LINE -> box(0, a, -b / 2, b / 2, alpha);
                case SQUARE -> box(-a, a, -a, a, alpha);
            }
        }

        private void box(float f0, float f1, float s0, float s1, float alpha) {
            strip(f0, f0 + EDGE, s0, s1, alpha);
            strip(f1 - EDGE, f1, s0, s1, alpha);
            strip(f0 + EDGE, f1 - EDGE, s0, s0 + EDGE, alpha);
            strip(f0 + EDGE, f1 - EDGE, s1 - EDGE, s1, alpha);
        }

        /** Canto recto de un cono, del centro al borde. */
        private void side(float yaw, float length, float alpha) {
            double rad = Math.toRadians(yaw), s = Math.sin(rad), c = Math.cos(rad), half = EDGE / 2;
            quad(c * half, s * half, -s * length + c * half, c * length + s * half,
                    -s * length - c * half, c * length - s * half, -c * half, -s * half, alpha);
        }

        /** Corona entre dos radios y dos ángulos (en grados de Minecraft: 0 = +Z). */
        private void arc(float r0, float r1, float from, float to, float alpha) {
            int n = Math.max(6, (int) (STEPS * (to - from) / 360));
            for (int i = 0; i < n; i++) {
                double t0 = Math.toRadians(from + (to - from) * i / n), t1 = Math.toRadians(from + (to - from) * (i + 1) / n);
                double s0 = -Math.sin(t0), c0 = Math.cos(t0), s1 = -Math.sin(t1), c1 = Math.cos(t1);
                quad(s0 * r0, c0 * r0, s0 * r1, c0 * r1, s1 * r1, c1 * r1, s1 * r0, c1 * r0, alpha);
            }
        }

        /** Rectángulo girado: {@code f} hacia delante, {@code s} hacia el lado. */
        private void strip(float f0, float f1, float s0, float s1, float alpha) {
            quad(-sin * f0 + cos * s0, cos * f0 + sin * s0, -sin * f1 + cos * s0, cos * f1 + sin * s0,
                    -sin * f1 + cos * s1, cos * f1 + sin * s1, -sin * f0 + cos * s1, cos * f0 + sin * s1, alpha);
        }

        private void quad(double x0, double z0, double x1, double z1, double x2, double z2, double x3, double z3, float alpha) {
            vertex(x0, z0, alpha);
            vertex(x1, z1, alpha);
            vertex(x2, z2, alpha);
            vertex(x3, z3, alpha);
        }

        private void vertex(double x, double z, float alpha) {
            vc.addVertex(pose, (float) (area.x() + x), (float) y, (float) (area.z() + z))
                    .setColor(tone(16), tone(8), tone(0), alpha);
        }

        private float tone(int shift) {
            float v = ((color >> shift) & 0xFF) / 255.0F;
            return v + (1.0F - v) * white;
        }
    }
}
